package com.fixloop.controller;

import com.fixloop.dto.ProductRequest;
import com.fixloop.dto.ProductResponse;
import com.fixloop.dto.RecommendationResponse;
import com.fixloop.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    @GetMapping
    public List<ProductResponse> list(@AuthenticationPrincipal Long userId) {
        return service.list(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse add(@AuthenticationPrincipal Long userId, @Valid @RequestBody ProductRequest r) {
        return service.add(userId, r);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                  @Valid @RequestBody ProductRequest r) {
        return service.update(userId, id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        service.delete(userId, id);
    }

    @GetMapping("/{id}/recommendation")
    public RecommendationResponse recommendation(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                                 @RequestParam(required = false) BigDecimal cost) {
        return service.recommend(userId, id, cost);
    }

    @PostMapping(path = "/{id}/invoice", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductResponse uploadInvoice(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                         @RequestParam("file") MultipartFile file) {
        return service.uploadInvoice(userId, id, file);
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<Resource> invoice(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        ProductService.Invoice inv = service.invoice(userId, id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(inv.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"invoice\"")
                .body(inv.resource());
    }
}
