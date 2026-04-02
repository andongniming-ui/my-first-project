package com.lsft.repository;

import com.lsft.entity.RepaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface RepaymentRecordRepository extends JpaRepository<RepaymentRecord, Long> {

    List<RepaymentRecord> findByAccountIdOrderByPaymentDateDesc(Long accountId);

    List<RepaymentRecord> findByStatus(RepaymentRecord.RepaymentStatus status);

    @Query("SELECT SUM(r.amount) FROM RepaymentRecord r")
    Double sumTotalRepaid();

    @Query("SELECT COUNT(r) FROM RepaymentRecord r WHERE r.status = 'ON_TIME'")
    Long countOnTime();

    @Query("SELECT AVG(r.amount) FROM RepaymentRecord r")
    Double avgRepaymentAmount();
}
