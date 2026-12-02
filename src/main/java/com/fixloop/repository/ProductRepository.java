package com.fixloop.repository;

import com.fixloop.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByOwnerIdOrderByIdAsc(Long ownerId);
    List<Product> findByWarrantyEndDateBetween(LocalDate from, LocalDate to);
}
