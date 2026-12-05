package com.brickkiln.management.rent.repository;

import com.brickkiln.management.rent.entity.RentRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RentRecordRepository extends JpaRepository<RentRecord, Long> {
    Optional<RentRecord> findByRentNumber(String rentNumber);

    @Query("SELECT r FROM RentRecord r WHERE r.rentType = :rentType")
    Page<RentRecord> findByRentType(@Param("rentType") RentRecord.RentType rentType, Pageable pageable);

    @Query("SELECT r FROM RentRecord r WHERE r.validFrom BETWEEN :startDate AND :endDate")
    Page<RentRecord> findByValidDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT r FROM RentRecord r WHERE r.status = 'ACTIVE' AND r.validFrom <= :today AND (r.validUntil IS NULL OR r.validUntil >= :today)")
    List<RentRecord> findActiveRentRecords(@Param("today") LocalDate today);

    @Query(value = "SELECT * FROM rent_records ORDER BY created_at DESC LIMIT :limit", nativeQuery = true)
    List<RentRecord> findRecent(@Param("limit") int limit);

    @Query(value = "SELECT * FROM rent_records WHERE rent_number LIKE CONCAT('%', :search, '%') OR owner_name LIKE CONCAT('%', :search, '%')", nativeQuery = true)
    Page<RentRecord> searchByRentNumberOrOwnerName(@Param("search") String search, Pageable pageable);

    @Query("SELECT COALESCE(SUM(r.rentAmount), 0) FROM RentRecord r WHERE r.rentType = :rentType AND r.status = 'ACTIVE'")
    BigDecimal getTotalRentByType(@Param("rentType") RentRecord.RentType rentType);

    @Query(value = "SELECT rent_type, SUM(rent_amount) AS total, COUNT(*) AS count FROM rent_records WHERE status = 'ACTIVE' GROUP BY rent_type", nativeQuery = true)
    List<Object[]> getSummaryByTypeNative();

    @Query(value = "SELECT owner_name, SUM(rent_amount) AS total, COUNT(*) AS count FROM rent_records WHERE status = 'ACTIVE' GROUP BY owner_name", nativeQuery = true)
    List<Object[]> getSummaryByOwnerNative();
}
