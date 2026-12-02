package com.fixloop.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fixloop.dto.DiagnoseRequest;
import com.fixloop.dto.InvoiceExtractionResponse;
import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.entity.Product;
import com.fixloop.entity.RepairRequest;
import com.fixloop.entity.RepairStatus;
import com.fixloop.entity.Role;
import com.fixloop.entity.User;
import com.fixloop.repository.ProductRepository;
import com.fixloop.repository.RepairRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiAiServiceTest {

    @TempDir Path uploadDir;

    @Mock GeminiGateway gemini;
    @Mock ProductRepository products;
    @Mock RepairRequestRepository repairs;

    private GeminiAiService service;

    @BeforeEach
    void setUp() {
        FileStorageService storage = new FileStorageService(uploadDir.toString());
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        service = new GeminiAiService(gemini, storage, products, repairs, mapper);
    }

    @Test
    void extractInvoiceFromPdfNormalizesFields() {
        byte[] pdfBytes = "%PDF-1.4 sample invoice".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdfBytes);

        when(gemini.generateStructuredJsonWithMedia(anyString(), anyString(), eq(pdfBytes), eq("application/pdf"), any()))
                .thenReturn("""
                        {
                          "name": "Dell XPS 13",
                          "category": "laptop",
                          "price": 89990,
                          "purchaseDate": "2026-01-15",
                          "warrantyEndDate": "2027-01-15",
                          "expectedLifespanMonths": 48,
                          "notes": "Read directly from invoice."
                        }
                        """);

        InvoiceExtractionResponse res = service.extractInvoice(file);

        assertEquals("Dell XPS 13", res.name());
        assertEquals("Laptop", res.category());
        assertEquals(0, res.price().compareTo(BigDecimal.valueOf(89990)));
        assertEquals(LocalDate.of(2026, 1, 15), res.purchaseDate());
        assertEquals(LocalDate.of(2027, 1, 15), res.warrantyEndDate());
        assertEquals(48, res.expectedLifespanMonths());
    }

    @Test
    void extractInvoiceFromPngUsesImageMimeTypeAndDefaultsUnknownCategory() {
        byte[] pngBytes = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "receipt.png", "image/png", pngBytes);

        when(gemini.generateStructuredJsonWithMedia(anyString(), anyString(), eq(pngBytes), eq("image/png"), any()))
                .thenReturn("""
                        {
                          "name": "Smart Air Purifier",
                          "category": "HomeGadget",
                          "price": 12500,
                          "purchaseDate": "2026-05-01",
                          "warrantyEndDate": "2027-05-01",
                          "expectedLifespanMonths": 36,
                          "notes": "Estimated lifespan."
                        }
                        """);

        InvoiceExtractionResponse res = service.extractInvoice(file);

        assertEquals("Other", res.category());
        assertEquals("Smart Air Purifier", res.name());
    }

    @Test
    void diagnoseProductRejectsNonOwnerCustomer() {
        Product p = product(1L, user(5L, Role.CUSTOMER));
        when(products.findById(1L)).thenReturn(Optional.of(p));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.diagnoseRepair(9L, Role.CUSTOMER, new DiagnoseRequest(1L, null, "Won't boot")));
        assertEquals(HttpStatus.FORBIDDEN, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void diagnoseRepairAllowsAssignedTechnician() {
        User owner = user(5L, Role.CUSTOMER);
        User tech = user(7L, Role.TECHNICIAN);
        Product p = product(1L, owner);
        RepairRequest r = new RepairRequest();
        r.setId(10L);
        r.setProduct(p);
        r.setTechnician(tech);
        r.setIssue("Battery swells and drains fast");
        r.setStatus(RepairStatus.ASSIGNED);

        when(repairs.findById(10L)).thenReturn(Optional.of(r));
        when(repairs.countByProductIdAndStatus(1L, RepairStatus.COMPLETED)).thenReturn(1L);
        when(gemini.generateStructuredJson(anyString(), anyString(), any())).thenReturn("""
                {
                  "likelyCause": "Degraded lithium-ion battery cells",
                  "severity": "high",
                  "diyChecks": ["Stop charging immediately", "Back up important data"],
                  "estimatedCostMin": 3000,
                  "estimatedCostMax": 5500,
                  "recommendedSkill": "Laptop",
                  "warrantyAdvice": "Warranty expired; paid battery replacement recommended."
                }
                """);

        RepairDiagnosisResponse res = service.diagnoseRepair(7L, Role.TECHNICIAN,
                new DiagnoseRequest(null, 10L, null));

        assertEquals("HIGH", res.severity());
        assertEquals(2, res.diyChecks().size());
        assertEquals("Laptop", res.recommendedSkill());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(gemini).generateStructuredJson(anyString(), promptCaptor.capture(), any());
        assertTrue(promptCaptor.getValue().contains("Battery swells and drains fast"));
    }

    @Test
    void diagnoseRepairRejectsUnassignedTechnician() {
        User owner = user(5L, Role.CUSTOMER);
        User tech = user(7L, Role.TECHNICIAN);
        RepairRequest r = new RepairRequest();
        r.setId(10L);
        r.setProduct(product(1L, owner));
        r.setTechnician(tech);
        r.setIssue("No display");

        when(repairs.findById(10L)).thenReturn(Optional.of(r));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.diagnoseRepair(99L, Role.TECHNICIAN, new DiagnoseRequest(null, 10L, null)));
        assertEquals(HttpStatus.FORBIDDEN, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void extractInvoiceHandlesFormattedPriceAndFallbackDates() {
        byte[] jpgBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile file = new MockMultipartFile("file", "bill.JPG", "image/jpeg", jpgBytes);

        when(gemini.generateStructuredJsonWithMedia(anyString(), anyString(), eq(jpgBytes), eq("image/jpeg"), any()))
                .thenReturn("""
                        ```json
                        {
                          "name": "LG Split AC 1.5T",
                          "category": "AC",
                          "price": "₹42,999.50",
                          "purchaseDate": "15/01/2026",
                          "warrantyEndDate": "N/A",
                          "expectedLifespanMonths": "96 months",
                          "notes": "Warranty not listed; defaulted to 1 year."
                        }
                        ```
                        """);

        InvoiceExtractionResponse res = service.extractInvoice(file);

        assertEquals("LG Split AC 1.5T", res.name());
        assertEquals("AC", res.category());
        assertEquals(0, res.price().compareTo(new BigDecimal("42999.50")));
        assertEquals(LocalDate.of(2026, 1, 15), res.purchaseDate());
        assertEquals(LocalDate.of(2027, 1, 15), res.warrantyEndDate());
        assertEquals(96, res.expectedLifespanMonths());
    }

    @Test
    void extractInvoiceRejectsSpoofedPdfFile() {
        MockMultipartFile spoofed = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not actually a pdf".getBytes(StandardCharsets.UTF_8));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.extractInvoice(spoofed));
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void extractInvoiceThrowsBadGatewayOnMalformedAiJson() {
        byte[] pdfBytes = "%PDF-1.4 sample".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "invoice.pdf", "application/pdf", pdfBytes);

        when(gemini.generateStructuredJsonWithMedia(anyString(), anyString(), eq(pdfBytes), eq("application/pdf"), any()))
                .thenReturn("not valid json");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.extractInvoice(file));
        assertEquals(HttpStatus.BAD_GATEWAY, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void gatewayThrowsServiceUnavailableWhenApiKeyIsBlank() {
        GoogleGenAiGateway gateway = new GoogleGenAiGateway("", "gemini-4-hydrogen");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> gateway.generateStructuredJson("sys", "prompt", Map.of("type", "object")));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    private static User user(long id, Role role) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        u.setName("User " + id);
        return u;
    }

    private static Product product(long id, User owner) {
        Product p = new Product();
        p.setId(id);
        p.setOwner(owner);
        p.setName("Dell Inspiron");
        p.setCategory("Laptop");
        p.setPrice(BigDecimal.valueOf(55000));
        p.setPurchaseDate(LocalDate.now().minusMonths(24));
        p.setWarrantyEndDate(LocalDate.now().minusMonths(12));
        p.setExpectedLifespanMonths(48);
        return p;
    }
}
