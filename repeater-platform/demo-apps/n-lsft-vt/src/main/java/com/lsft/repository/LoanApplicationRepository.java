package com.lsft.repository;

import com.lsft.entity.LoanApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    Page<LoanApplication> findByStatus(LoanApplication.ApplicationStatus status, Pageable pageable);

    Page<LoanApplication> findByCustomerId(Long customerId, Pageable pageable);

    Page<LoanApplication> findByStatusAndCustomerId(LoanApplication.ApplicationStatus status, Long customerId, Pageable pageable);

    List<LoanApplication> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @Query("SELECT COUNT(a) FROM LoanApplication a WHERE a.status = :status")
    Long countByStatus(@Param("status") LoanApplication.ApplicationStatus status);

    @Query("SELECT AVG(a.approvedAmount) FROM LoanApplication a WHERE a.status IN ('APPROVED', 'DISBURSED')")
    Double avgApprovedAmount();
}
