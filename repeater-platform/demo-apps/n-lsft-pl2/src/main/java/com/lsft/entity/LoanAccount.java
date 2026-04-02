package com.lsft.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "loan_accounts")
public class LoanAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", nullable = false)
    private LoanApplication application;

    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal principalAmount;  // original loan amount

    @Column(precision = 6, scale = 4, nullable = false)
    private BigDecimal annualInterestRate;

    private Integer termMonths;

    @Column(precision = 15, scale = 2)
    private BigDecimal monthlyPayment;  // EMI

    @Column(precision = 15, scale = 2)
    private BigDecimal outstandingPrincipal;

    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDate nextPaymentDate;

    @Enumerated(EnumType.STRING)
    private AccountStatus status;  // ACTIVE, OVERDUE, CLOSED, WRITTEN_OFF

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

    public enum AccountStatus { ACTIVE, OVERDUE, CLOSED, WRITTEN_OFF }
}
