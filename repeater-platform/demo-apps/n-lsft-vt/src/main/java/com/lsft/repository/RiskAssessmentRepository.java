package com.lsft.repository;

import com.lsft.entity.RiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, Long> {

    Optional<RiskAssessment> findByApplicationId(Long applicationId);

    @Query("SELECT r.riskGrade, COUNT(r) FROM RiskAssessment r GROUP BY r.riskGrade")
    List<Object[]> countByGrade();

    @Query("SELECT AVG(r.riskScore) FROM RiskAssessment r")
    Double avgRiskScore();

    @Query("SELECT COUNT(r) FROM RiskAssessment r WHERE r.fraudFlag = true")
    Long countFraudFlagged();
}
