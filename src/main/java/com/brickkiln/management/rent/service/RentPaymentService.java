package com.brickkiln.management.rent.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.rent.dto.CreateRentPaymentRequest;
import com.brickkiln.management.rent.dto.RentPaymentResponse;
import com.brickkiln.management.rent.entity.RentPayment;
import com.brickkiln.management.rent.entity.RentRecord;
import com.brickkiln.management.rent.repository.RentPaymentRepository;
import com.brickkiln.management.rent.repository.RentRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RentPaymentService {

    private final RentPaymentRepository paymentRepository;
    private final RentRecordRepository rentRepository;

    @Transactional
    public RentPaymentResponse createPayment(CreateRentPaymentRequest request) {
        RentRecord rentRecord = rentRepository.findById(request.getRentRecordId())
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", request.getRentRecordId()));

        // Auto-generate payment number if not provided
        String paymentNumber = request.getPaymentNumber();
        if (paymentNumber == null || paymentNumber.isBlank()) {
            paymentNumber = generatePaymentNumber();
        }

        if (paymentRepository.findByPaymentNumber(paymentNumber) != null) {
            throw new DuplicateResourceException("RentPayment", "paymentNumber", paymentNumber);
        }

        // Validate amount doesn't exceed outstanding balance significantly
        if (request.getAmount().compareTo(rentRecord.getOutstandingBalance().add(rentRecord.getRentAmount())) > 0) {
            log.warn("Payment amount {} exceeds rent amount {} for record {}",
                    request.getAmount(), rentRecord.getRentAmount(), rentRecord.getId());
        }

        RentPayment payment = RentPayment.builder()
                .rentRecord(rentRecord)
                .paymentNumber(paymentNumber)
                .paymentDate(request.getPaymentDate())
                .amount(request.getAmount())
                .paymentMode(request.getPaymentMode())
                .referenceNumber(request.getReferenceNumber())
                .remarks(request.getRemarks())
                .status(request.getStatus() != null ? request.getStatus() : RentPayment.PaymentStatus.COMPLETED)
                .build();

        payment = paymentRepository.save(payment);
        log.info("Rent payment created: {} for rent record {}", paymentNumber, rentRecord.getId());

        // Update rent record balance
        updateRentBalance(rentRecord);

        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RentPaymentResponse> getPaymentsByRentRecord(Long rentRecordId, int page, int size) {
        rentRepository.findById(rentRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", rentRecordId));

        Page<RentPayment> payments = paymentRepository.findByRentRecordId(rentRecordId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        return mapToPagedResponse(payments);
    }

    @Transactional(readOnly = true)
    public List<RentPaymentResponse> getPaymentsByRentRecord(Long rentRecordId) {
        rentRepository.findById(rentRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", rentRecordId));

        return paymentRepository.findByRentRecordId(rentRecordId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RentPaymentResponse getPaymentById(Long id) {
        RentPayment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentPayment", "id", id));
        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public RentPaymentResponse getPaymentByNumber(String paymentNumber) {
        RentPayment payment = paymentRepository.findByPaymentNumber(paymentNumber);
        if (payment == null) {
            throw new ResourceNotFoundException("RentPayment", "paymentNumber", paymentNumber);
        }
        return mapToResponse(payment);
    }

    @Transactional
    public RentPaymentResponse cancelPayment(Long id) {
        RentPayment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentPayment", "id", id));

        if (payment.getStatus() == RentPayment.PaymentStatus.CANCELLED) {
            throw new IllegalStateException("Payment is already cancelled");
        }

        payment.setStatus(RentPayment.PaymentStatus.CANCELLED);
        payment = paymentRepository.save(payment);
        log.info("Payment {} cancelled", payment.getPaymentNumber());

        // Update rent record balance
        updateRentBalance(payment.getRentRecord());

        return mapToResponse(payment);
    }

    @Transactional
    public RentPaymentResponse reversePayment(Long id) {
        RentPayment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentPayment", "id", id));

        if (payment.getStatus() != RentPayment.PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be reversed");
        }

        payment.setStatus(RentPayment.PaymentStatus.REVERSED);
        payment = paymentRepository.save(payment);
        log.info("Payment {} reversed", payment.getPaymentNumber());

        // Update rent record balance
        updateRentBalance(payment.getRentRecord());

        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public PagedResponse<RentPaymentResponse> searchPayments(
            String search, LocalDate startDate, LocalDate endDate, int page, int size) {
        Page<RentPayment> payments;

        if (search != null && !search.isBlank()) {
            // Search by payment number or reference
            payments = paymentRepository.findAll(PageRequest.of(page, size));
            // In-memory filter for simplicity (or add custom query)
            List<RentPayment> filtered = payments.getContent().stream()
                    .filter(p -> p.getPaymentNumber().toLowerCase().contains(search.toLowerCase())
                            || (p.getReferenceNumber() != null && p.getReferenceNumber().toLowerCase().contains(search.toLowerCase())))
                    .collect(Collectors.toList());
            payments = new PageImpl<>(filtered, PageRequest.of(page, size), filtered.size());
        } else if (startDate != null && endDate != null) {
            List<RentPayment> list = paymentRepository.findByPaymentDateRange(startDate, endDate);
            int start = page * size;
            int end = Math.min(start + size, list.size());
            payments = new PageImpl<>(list.subList(start, end), PageRequest.of(page, size), list.size());
        } else {
            payments = paymentRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        }

        return mapToPagedResponse(payments);
    }

    @Transactional(readOnly = true)
    public List<RentPaymentResponse> getRecentPayments(int limit) {
        return paymentRepository.findAll(PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
                .getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Recalculates totalPaid and outstandingBalance for a rent record
     */
    private void updateRentBalance(RentRecord rentRecord) {
        BigDecimal totalPaid = paymentRepository.getTotalPaidForRentRecord(rentRecord.getId());
        BigDecimal rentAmount = rentRecord.getRentAmount();
        BigDecimal outstandingBalance = rentAmount.subtract(totalPaid).min(BigDecimal.ZERO);

        rentRecord.setTotalPaid(totalPaid);
        rentRecord.setOutstandingBalance(outstandingBalance);
        rentRepository.save(rentRecord);
        log.info("Updated balance for rent {}: paid={}, balance={}",
                rentRecord.getRentNumber(), totalPaid, outstandingBalance);
    }

    private String generatePaymentNumber() {
        String prefix = "RP";
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = paymentRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    private RentPaymentResponse mapToResponse(RentPayment payment) {
        return RentPaymentResponse.builder()
                .id(payment.getId())
                .rentRecordId(payment.getRentRecord().getId())
                .paymentNumber(payment.getPaymentNumber())
                .paymentDate(payment.getPaymentDate())
                .amount(payment.getAmount())
                .paymentMode(payment.getPaymentMode())
                .referenceNumber(payment.getReferenceNumber())
                .remarks(payment.getRemarks())
                .status(payment.getStatus())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .createdBy(payment.getCreatedBy())
                .updatedBy(payment.getUpdatedBy())
                .build();
    }

    private PagedResponse<RentPaymentResponse> mapToPagedResponse(Page<RentPayment> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                page.isFirst()
        );
    }
}
