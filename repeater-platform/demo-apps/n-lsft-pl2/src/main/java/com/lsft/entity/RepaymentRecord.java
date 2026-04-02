package com.lsft.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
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
@Table(name = "repayment_records")
public class RepaymentRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private LoanAccount account;

    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(precision = 15, scale = 2)
    private BigDecimal principalPaid;

    @Column(precision = 15, scale = 2)
    private BigDecimal interestPaid;

    private LocalDate paymentDate;

    private Integer periodNumber;  // which period this covers

    @Enumerated(EnumType.STRING)
    private RepaymentStatus status;  // ON_TIME, LATE, PARTIAL

    private String paymentMethod;  // BANK_TRANSFER, CASH, etc.

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }

    public enum RepaymentStatus { ON_TIME, LATE, PARTIAL }
}
