package com.lsft.repository;

import com.lsft.entity.LoanProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface LoanProductRepository extends JpaRepository<LoanProduct, Long> {

    List<LoanProduct> findByType(LoanProduct.ProductType type);

    List<LoanProduct> findByStatus(LoanProduct.ProductStatus status);

    List<LoanProduct> findByTypeAndStatus(LoanProduct.ProductType type, LoanProduct.ProductStatus status);

    @Query("SELECT p.type, COUNT(p) FROM LoanProduct p GROUP BY p.type")
    List<Object[]> countByType();

    @Query("SELECT p.status, COUNT(p) FROM LoanProduct p GROUP BY p.status")
    List<Object[]> countByStatus();
}
