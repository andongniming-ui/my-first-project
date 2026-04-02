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
@Table(name = "repayment_schedules")
public class RepaymentSchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private LoanAccount account;

    private Integer periodNumber;  // 1, 2, 3, ...

    @Column(precision = 15, scale = 2)
    private BigDecimal totalDue;     // EMI for this period

    @Column(precision = 15, scale = 2)
    private BigDecimal principalDue; // principal portion

    @Column(precision = 15, scale = 2)
    private BigDecimal interestDue;  // interest portion

    @Column(precision = 15, scale = 2)
    private BigDecimal balance;      // outstanding principal after this payment

    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    private ScheduleStatus status;  // PENDING, PAID, OVERDUE, PARTIAL

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }

    public enum ScheduleStatus { PENDING, PAID, OVERDUE, PARTIAL }
}
