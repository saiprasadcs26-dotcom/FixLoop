package com.fixloop.service;

import com.fixloop.dto.ProductRequest;
import com.fixloop.dto.ProductResponse;
import com.fixloop.dto.RecommendationResponse;
import com.fixloop.entity.Product;
import com.fixloop.repository.ProductRepository;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository products;
    private final UserRepository users;
    private final FileStorageService storage;
    private final RecommendationService recommendations;

    public record Invoice(Resource resource, String contentType) {
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list(Long userId) {
        return products.findByOwnerIdOrderByIdAsc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ProductResponse add(Long userId, ProductRequest r) {
        Product p = new Product();
        p.setOwner(users.getReferenceById(userId));
        apply(p, r);
        return toResponse(products.save(p));
    }

    @Transactional
    public ProductResponse update(Long userId, Long id, ProductRequest r) {
        Product p = owned(userId, id);
        apply(p, r);
        return toResponse(p);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Product p = owned(userId, id);
        String file = p.getInvoicePath();
        products.delete(p);
        storage.delete(file);
    }

    @Transactional(readOnly = true)
    public RecommendationResponse recommend(Long userId, Long id, BigDecimal cost) {
        return recommendations.forProduct(owned(userId, id), cost);
    }

    @Transactional
    public ProductResponse uploadInvoice(Long userId, Long id, MultipartFile file) {
        Product p = owned(userId, id);
        String oldName = p.getInvoicePath();
        String newName = storage.store(file);
        p.setInvoicePath(newName);
        products.saveAndFlush(p);
        storage.delete(oldName);
        return toResponse(p);
    }

    @Transactional(readOnly = true)
    public Invoice invoice(Long userId, Long id) {
        Product p = owned(userId, id);
        if (p.getInvoicePath() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No invoice uploaded for this product.");
        }
        return new Invoice(storage.load(p.getInvoicePath()), storage.contentType(p.getInvoicePath()));
    }

    /** A customer may only touch their own products. */
    private Product owned(Long userId, Long id) {
        Product p = products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        if (!p.getOwner().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This product belongs to another user.");
        }
        return p;
    }

    private void apply(Product p, ProductRequest r) {
        if (r.warrantyEndDate().isBefore(r.purchaseDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The warranty cannot end before the purchase date.");
        }
        p.setName(r.name().trim());
        p.setCategory(r.category());
        p.setPrice(r.price());
        p.setPurchaseDate(r.purchaseDate());
        p.setWarrantyEndDate(r.warrantyEndDate());
        p.setExpectedLifespanMonths(r.expectedLifespanMonths());
    }

    private ProductResponse toResponse(Product p) {
        long days = ChronoUnit.DAYS.between(LocalDate.now(), p.getWarrantyEndDate());
        String status = days < 0 ? "EXPIRED" : days <= 30 ? "EXPIRING_SOON" : "ACTIVE";
        return new ProductResponse(p.getId(), p.getName(), p.getCategory(), p.getPrice(), p.getPurchaseDate(),
                p.getWarrantyEndDate(), p.getExpectedLifespanMonths(), status, days, p.getInvoicePath() != null);
    }
}
