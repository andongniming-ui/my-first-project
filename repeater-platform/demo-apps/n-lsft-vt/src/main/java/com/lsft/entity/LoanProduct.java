package com.lsft.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "loan_products")
public class LoanProduct {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    private ProductType type;  // CONSUMER, MORTGAGE, BUSINESS, AUTO, EMERGENCY

    @Column(precision = 6, scale = 4, nullable = false)
    private BigDecimal annualInterestRate;  // e.g. 0.0688 = 6.88%

    @Column(precision = 15, scale = 2)
    private BigDecimal minAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal maxAmount;

    private Integer minTermMonths;
    private Integer maxTermMonths;

    @Enumerated(EnumType.STRING)
    private ProductStatus status;  // ACTIVE, INACTIVE

    private String description;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum ProductType { CONSUMER, MORTGAGE, BUSINESS, AUTO, EMERGENCY }
    public enum ProductStatus { ACTIVE, INACTIVE }
}
