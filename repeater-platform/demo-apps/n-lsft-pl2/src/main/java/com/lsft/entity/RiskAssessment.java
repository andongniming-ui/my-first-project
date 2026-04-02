package com.lsft.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import javax.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private LoanApplication application;

    @Column(precision = 6, scale = 2)
    private BigDecimal riskScore;  // 0-100

    private String riskGrade;  // A, B, C, D, E

    @Column(precision = 6, scale = 4)
    private BigDecimal recommendedRate;

    @Column(precision = 15, scale = 2)
    private BigDecimal recommendedAmount;

    @Column(precision = 6, scale = 4)
    private BigDecimal dtiRatio;  // debt-to-income ratio

    private Boolean fraudFlag;

    private String assessmentNotes;

    private LocalDateTime assessedAt;
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        assessedAt = LocalDateTime.now();
    }
}
