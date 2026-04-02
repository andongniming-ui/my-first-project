package com.lsft.repository;

import com.lsft.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Page<Customer> findByStatus(Customer.CustomerStatus status, Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) OR c.phone LIKE CONCAT('%', :q, '%')")
    List<Customer> searchByNameOrPhone(@Param("q") String q);

    @Query("SELECT COUNT(c) FROM Customer c WHERE c.status = :status")
    Long countByStatus(@Param("status") Customer.CustomerStatus status);

    @Query("SELECT AVG(c.creditScore) FROM Customer c")
    Double avgCreditScore();

    @Query("SELECT AVG(c.monthlyIncome) FROM Customer c")
    Double avgMonthlyIncome();
}
