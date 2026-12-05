package com.brickkiln.management.capital.repository;

import com.brickkiln.management.capital.entity.CapitalInvestment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CapitalInvestmentRepository extends JpaRepository<CapitalInvestment, Long> {

    boolean existsByInvestmentNumber(String investmentNumber);

    Optional<CapitalInvestment> findByInvestmentNumber(String investmentNumber);

    Page<CapitalInvestment> findByYear(Integer year, Pageable pageable);

    List<CapitalInvestment> findByYearOrderByInvestmentDateDesc(Integer year);

    Page<CapitalInvestment> findByInvestorNameContainingIgnoreCase(String name, Pageable pageable);

    @Query("SELECT SUM(ci.investedAmount) FROM CapitalInvestment ci WHERE ci.year = :year AND ci.status != 'CANCELLED'")
    BigDecimal sumInvestedAmountByYear(@Param("year") Integer year);

    @Query("SELECT SUM(ci.remainingAmount) FROM CapitalInvestment ci WHERE ci.year = :year AND ci.status = 'ACTIVE'")
    BigDecimal sumRemainingAmountByYear(@Param("year") Integer year);

    @Query("SELECT SUM(ci.totalAmount) FROM CapitalInvestment ci WHERE ci.year = :year AND ci.status != 'CANCELLED'")
    BigDecimal sumTotalAmountByYear(@Param("year") Integer year);

    @Query("SELECT DISTINCT ci.year FROM CapitalInvestment ci ORDER BY ci.year DESC")
    List<Integer> findDistinctYears();
}
