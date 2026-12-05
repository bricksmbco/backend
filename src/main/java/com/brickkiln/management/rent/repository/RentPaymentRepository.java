package com.brickkiln.management.rent.repository;

import com.brickkiln.management.rent.entity.RentPayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface RentPaymentRepository extends JpaRepository<RentPayment, Long> {

    @Query("SELECT p FROM RentPayment p WHERE p.rentRecord.id = :rentRecordId")
    List<RentPayment> findByRentRecordId(@Param("rentRecordId") Long rentRecordId);

    @Query("SELECT p FROM RentPayment p WHERE p.rentRecord.id = :rentRecordId")
    Page<RentPayment> findByRentRecordId(@Param("rentRecordId") Long rentRecordId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM RentPayment p WHERE p.rentRecord.id = :rentRecordId AND p.status = 'COMPLETED'")
    BigDecimal getTotalPaidForRentRecord(@Param("rentRecordId") Long rentRecordId);

    @Query("SELECT p FROM RentPayment p WHERE p.paymentDate BETWEEN :startDate AND :endDate")
    List<RentPayment> findByPaymentDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT p FROM RentPayment p WHERE p.status = :status")
    List<RentPayment> findByStatus(@Param("status") RentPayment.PaymentStatus status);

    @Query("SELECT p FROM RentPayment p WHERE p.rentRecord.id = :rentRecordId AND p.status = :status")
    List<RentPayment> findByRentRecordIdAndStatus(@Param("rentRecordId") Long rentRecordId, @Param("status") RentPayment.PaymentStatus status);

    @Query("SELECT p FROM RentPayment p WHERE p.paymentNumber = :paymentNumber")
    RentPayment findByPaymentNumber(@Param("paymentNumber") String paymentNumber);
}
