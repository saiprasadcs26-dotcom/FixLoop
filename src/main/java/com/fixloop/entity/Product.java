package com.fixloop.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User owner;

    @Column(nullable = false, length = 100)
    private String name;

    private String category;

    private BigDecimal price;

    private LocalDate purchaseDate;

    private LocalDate warrantyEndDate;

    private Integer expectedLifespanMonths;

    /** File name of the uploaded invoice inside the upload folder, or null. */
    private String invoicePath;
}
