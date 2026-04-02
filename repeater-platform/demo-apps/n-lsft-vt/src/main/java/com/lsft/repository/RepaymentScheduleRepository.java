package com.lsft.repository;

import com.lsft.entity.RepaymentSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RepaymentScheduleRepository extends JpaRepository<RepaymentSchedule, Long> {

    List<RepaymentSchedule> findByAccountIdOrderByPeriodNumber(Long accountId);

    void deleteByAccountId(Long accountId);
}
