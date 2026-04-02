package com.lsft.repository;

import com.lsft.entity.LoanAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LoanAccountRepository extends JpaRepository<LoanAccount, Long> {

    Page<LoanAccount> findByStatus(LoanAccount.AccountStatus status, Pageable pageable);

    @Query("SELECT a FROM LoanAccount a WHERE a.application.customer.id = :customerId")
    Page<LoanAccount> findByCustomerId(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT a FROM LoanAccount a WHERE a.application.customer.id = :customerId")
    List<LoanAccount> findAllByCustomerId(@Param("customerId") Long customerId);

    @Query("SELECT a FROM LoanAccount a WHERE a.status = :status AND a.application.customer.id = :customerId")
    Page<LoanAccount> findByStatusAndCustomerId(@Param("status") LoanAccount.AccountStatus status, @Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT SUM(a.outstandingPrincipal) FROM LoanAccount a")
    Double sumOutstandingPrincipal();

    @Query("SELECT COUNT(a) FROM LoanAccount a WHERE a.status = 'OVERDUE'")
    Long countOverdue();

    @Query("SELECT COUNT(a) FROM LoanAccount a WHERE a.status = :status")
    Long countByStatus(@Param("status") LoanAccount.AccountStatus status);

    Optional<LoanAccount> findByApplicationId(Long applicationId);
}
