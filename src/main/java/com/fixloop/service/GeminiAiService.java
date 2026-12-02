package com.fixloop.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixloop.dto.DiagnoseRequest;
import com.fixloop.dto.InvoiceExtractionResponse;
import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.entity.Product;
import com.fixloop.entity.RepairRequest;
import com.fixloop.entity.RepairStatus;
import com.fixloop.entity.Role;
import com.fixloop.repository.ProductRepository;
import com.fixloop.repository.RepairRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gemini-powered invoice extraction and repair triage built on the Interactions API. */
@Service
@RequiredArgsConstructor
public class GeminiAiService {

    private static final List<String> PRODUCT_CATEGORIES = List.of(
            "Laptop", "Mobile", "AC", "Appliance", "TV", "Other");
    private static final List<String> SEVERITIES = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private final GeminiGateway gemini;
    private final FileStorageService storage;
    private final ProductRepository products;
    private final RepairRequestRepository repairs;
    private final ObjectMapper objectMapper;

    public InvoiceExtractionResponse extractInvoice(MultipartFile file) {
        FileStorageService.ValidatedUpload upload = storage.readAndValidate(file);
        String systemInstruction = "You extract structured product and warranty metadata from purchase invoices for FixLoop. "
                + "Return accurate values from the invoice; when warranty length or lifespan is not explicitly printed, "
                + "provide a reasonable estimate and mention that in notes.";
        String prompt = "Extract the primary purchased product from this invoice. "
                + "Today's date is " + LocalDate.now() + ". "
                + "Map category to one of: Laptop, Mobile, AC, Appliance, TV, Other. "
                + "Use YYYY-MM-DD for purchaseDate and warrantyEndDate. "
                + "Return price as a numeric value without currency symbols.";

        String json = gemini.generateStructuredJsonWithMedia(
                systemInstruction, prompt, upload.bytes(), upload.contentType(), invoiceSchema());
        InvoiceExtractionResponse parsed = parseInvoice(json);
        return normalizeInvoice(parsed);
    }

    @Transactional(readOnly = true)
    public RepairDiagnosisResponse diagnoseRepair(Long userId, Role role, DiagnoseRequest req) {
        Product product;
        String issue;

        if (req.repairId() != null) {
            RepairRequest repair = repairs.findById(req.repairId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair not found."));
            authorizeRepair(repair, userId, role);
            product = repair.getProduct();
            issue = hasText(req.issue()) ? req.issue().trim() : repair.getIssue();
        } else if (req.productId() != null) {
            if (!hasText(req.issue())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Describe the issue to diagnose.");
            }
            product = products.findById(req.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
            if (role != Role.ADMIN && !product.getOwner().getId().equals(userId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This product belongs to another user.");
            }
            issue = req.issue().trim();
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Provide either repairId or productId and issue.");
        }

        long ageMonths = product.getPurchaseDate() == null ? 0
                : Math.max(0, ChronoUnit.MONTHS.between(product.getPurchaseDate(), LocalDate.now()));
        long warrantyDaysLeft = product.getWarrantyEndDate() == null ? -1
                : ChronoUnit.DAYS.between(LocalDate.now(), product.getWarrantyEndDate());
        long completedRepairs = repairs.countByProductIdAndStatus(product.getId(), RepairStatus.COMPLETED);

        String systemInstruction = "You are FixLoop's senior repair triage assistant. "
                + "Give concise, practical diagnostics, safe non-destructive checks, realistic INR (₹) repair cost bounds, "
                + "and warranty-aware guidance. Never instruct users to open high-voltage or sealed components.";
        String prompt = String.format(
                "Product: %s%nCategory: %s%nPurchase Price (INR): %s%nAge (months): %d%nExpected Lifespan (months): %s%n"
                        + "Warranty Days Left: %d%nCompleted Past Repairs: %d%nReported Issue: %s",
                product.getName(),
                product.getCategory(),
                product.getPrice(),
                ageMonths,
                product.getExpectedLifespanMonths(),
                warrantyDaysLeft,
                completedRepairs,
                issue);

        String json = gemini.generateStructuredJson(systemInstruction, prompt, diagnosisSchema());
        RepairDiagnosisResponse parsed = parse(json, RepairDiagnosisResponse.class);
        return normalizeDiagnosis(parsed);
    }

    private static void authorizeRepair(RepairRequest repair, Long userId, Role role) {
        if (role == Role.ADMIN) return;
        if (role == Role.CUSTOMER && repair.getProduct().getOwner().getId().equals(userId)) return;
        if (role == Role.TECHNICIAN && repair.getTechnician() != null
                && repair.getTechnician().getId().equals(userId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to this repair.");
    }

    private InvoiceExtractionResponse parseInvoice(String json) {
        JsonNode root = parseTree(json);
        return new InvoiceExtractionResponse(
                textOrNull(root.get("name")),
                textOrNull(root.get("category")),
                decimalOrNull(root.get("price")),
                dateOrNull(root.get("purchaseDate")),
                dateOrNull(root.get("warrantyEndDate")),
                intOrNull(root.get("expectedLifespanMonths")),
                textOrNull(root.get("notes")));
    }

    private JsonNode parseTree(String json) {
        try {
            JsonNode root = objectMapper.readTree(stripCodeFence(json));
            if (root == null || !root.isObject()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Gemini AI returned an unexpected response format.");
            }
            return root;
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Gemini AI returned an unexpected response format.");
        }
    }

    private <T> T parse(String json, Class<T> type) {
        try {
            return objectMapper.readValue(stripCodeFence(json), type);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Gemini AI returned an unexpected response format.");
        }
    }

    private static String stripCodeFence(String json) {
        String clean = json == null ? "" : json.trim();
        if (clean.startsWith("```")) {
            clean = clean.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "").trim();
        }
        return clean;
    }

    private static String textOrNull(JsonNode node) {
        return node == null || node.isNull() ? null : node.asText();
    }

    private static BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isNumber()) return node.decimalValue();
        String raw = node.asText("").replaceAll("[^0-9.\\-]", "");
        if (raw.isEmpty() || "-".equals(raw) || ".".equals(raw)) return null;
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer intOrNull(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isNumber()) return node.intValue();
        String raw = node.asText("").replaceAll("[^0-9\\-]", "");
        if (raw.isEmpty() || "-".equals(raw)) return null;
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate dateOrNull(JsonNode node) {
        if (node == null || node.isNull()) return null;
        String raw = node.asText("").trim();
        if (raw.isEmpty()) return null;
        for (DateTimeFormatter fmt : List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                DateTimeFormatter.ofPattern("dd-MM-yyyy"))) {
            try {
                return LocalDate.parse(raw, fmt);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    private static InvoiceExtractionResponse normalizeInvoice(InvoiceExtractionResponse r) {
        String category = PRODUCT_CATEGORIES.stream()
                .filter(c -> c.equalsIgnoreCase(r.category() == null ? "" : r.category().trim()))
                .findFirst()
                .orElse("Other");
        LocalDate purchaseDate = r.purchaseDate() != null ? r.purchaseDate() : LocalDate.now();
        LocalDate warrantyEnd = r.warrantyEndDate() != null && !r.warrantyEndDate().isBefore(purchaseDate)
                ? r.warrantyEndDate()
                : purchaseDate.plusYears(1);
        BigDecimal price = r.price() != null && r.price().signum() >= 0 ? r.price() : BigDecimal.ZERO;
        Integer lifespan = r.expectedLifespanMonths() != null && r.expectedLifespanMonths() > 0
                ? r.expectedLifespanMonths()
                : 48;
        String name = hasText(r.name()) ? truncate(r.name().trim(), 100) : "Scanned Product";
        return new InvoiceExtractionResponse(name, category, price, purchaseDate, warrantyEnd, lifespan, r.notes());
    }

    private static RepairDiagnosisResponse normalizeDiagnosis(RepairDiagnosisResponse r) {
        String severity = SEVERITIES.stream()
                .filter(s -> s.equalsIgnoreCase(r.severity() == null ? "" : r.severity().trim()))
                .findFirst()
                .orElse("MEDIUM");
        List<String> checks = r.diyChecks() == null ? List.of() : r.diyChecks();
        BigDecimal min = r.estimatedCostMin() != null && r.estimatedCostMin().signum() >= 0
                ? r.estimatedCostMin() : BigDecimal.ZERO;
        BigDecimal max = r.estimatedCostMax() != null && r.estimatedCostMax().compareTo(min) >= 0
                ? r.estimatedCostMax() : min;
        return new RepairDiagnosisResponse(r.likelyCause(), severity, checks, min, max,
                r.recommendedSkill(), r.warrantyAdvice());
    }

    private static Map<String, Object> invoiceSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("name", prop("string", "Concise product name and model."));
        props.put("category", enumProp("Product category.", PRODUCT_CATEGORIES));
        props.put("price", prop("number", "Total product purchase price as a plain number."));
        props.put("purchaseDate", prop("string", "Purchase date in YYYY-MM-DD format."));
        props.put("warrantyEndDate", prop("string", "Warranty end date in YYYY-MM-DD format."));
        props.put("expectedLifespanMonths", prop("integer", "Typical useful lifespan in months."));
        props.put("notes", prop("string", "Short note explaining what was read vs estimated."));

        return objectSchema(props, List.of(
                "name", "category", "price", "purchaseDate", "warrantyEndDate", "expectedLifespanMonths", "notes"));
    }

    private static Map<String, Object> diagnosisSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("likelyCause", prop("string", "Short explanation of the most likely root cause."));
        props.put("severity", enumProp("Urgency level.", SEVERITIES));
        props.put("diyChecks", Map.of(
                "type", "array",
                "description", "2 to 3 safe troubleshooting checks before booking a technician.",
                "items", Map.of("type", "string")));
        props.put("estimatedCostMin", prop("number", "Minimum estimated repair cost in INR."));
        props.put("estimatedCostMax", prop("number", "Maximum estimated repair cost in INR."));
        props.put("recommendedSkill", prop("string", "Best technician skill match (e.g. Laptop, Mobile, AC, Appliances)."));
        props.put("warrantyAdvice", prop("string", "Advice based on remaining warranty and repair history."));

        return objectSchema(props, List.of(
                "likelyCause", "severity", "diyChecks", "estimatedCostMin", "estimatedCostMax",
                "recommendedSkill", "warrantyAdvice"));
    }

    private static Map<String, Object> objectSchema(Map<String, Object> properties, List<String> required) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);
        return schema;
    }

    private static Map<String, Object> prop(String type, String description) {
        return Map.of("type", type, "description", description);
    }

    private static Map<String, Object> enumProp(String description, List<String> values) {
        return Map.of("type", "string", "description", description, "enum", values);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
