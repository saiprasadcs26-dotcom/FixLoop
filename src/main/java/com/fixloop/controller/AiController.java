package com.fixloop.controller;

import com.fixloop.dto.DiagnoseRequest;
import com.fixloop.dto.InvoiceExtractionResponse;
import com.fixloop.dto.RepairDiagnosisResponse;
import com.fixloop.entity.Role;
import com.fixloop.service.GeminiAiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Gemini AI endpoints for invoice extraction and repair triage. */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final GeminiAiService service;

    @PostMapping(path = "/extract-invoice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public InvoiceExtractionResponse extractInvoice(@RequestParam("file") MultipartFile file) {
        return service.extractInvoice(file);
    }

    @PostMapping("/diagnose")
    public RepairDiagnosisResponse diagnose(@AuthenticationPrincipal Long userId, Authentication auth,
                                            @Valid @RequestBody DiagnoseRequest request) {
        return service.diagnoseRepair(userId, roleOf(auth), request);
    }

    private static Role roleOf(Authentication auth) {
        String authority = auth.getAuthorities().iterator().next().getAuthority();
        return Role.valueOf(authority.substring("ROLE_".length()));
    }
}
