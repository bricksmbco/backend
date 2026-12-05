package com.brickkiln.management.capital.repository;

import com.brickkiln.management.capital.entity.CapitalPaymentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CapitalPaymentHistoryRepository extends JpaRepository<CapitalPaymentHistory, Long> {
    List<CapitalPaymentHistory> findByInvestmentIdOrderByCreatedAtDesc(Long investmentId);
    
    boolean existsByInvestmentId(Long investmentId);
}
