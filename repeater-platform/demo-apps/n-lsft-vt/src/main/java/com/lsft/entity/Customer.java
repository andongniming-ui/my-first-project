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
@Table(name = "customers")
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String phone;

    @Column(unique = true)
    private String email;

    private String idCard;
    private String address;

    @Column(nullable = false)
    private Integer creditScore;  // 300-950

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyIncome;

    @Column(precision = 15, scale = 2)
    private BigDecimal existingMonthlyDebt;  // existing monthly debt payments

    @Enumerated(EnumType.STRING)
    private CustomerStatus status;  // ACTIVE, BLACKLISTED, FROZEN

    @Enumerated(EnumType.STRING)
    private EmploymentType employmentType;  // EMPLOYED, SELF_EMPLOYED, FREELANCE, UNEMPLOYED

    private String riskGrade;  // A, B, C, D, E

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

    public enum CustomerStatus { ACTIVE, BLACKLISTED, FROZEN }
    public enum EmploymentType { EMPLOYED, SELF_EMPLOYED, FREELANCE, UNEMPLOYED }
}
