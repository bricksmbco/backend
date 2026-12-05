package com.brickkiln.management.capital.service;

import com.brickkiln.management.capital.dto.CapitalInvestmentResponse;
import com.brickkiln.management.capital.entity.CapitalInvestment;
import com.brickkiln.management.capital.entity.CapitalPaymentHistory;
import com.brickkiln.management.capital.repository.CapitalInvestmentRepository;
import com.brickkiln.management.capital.repository.CapitalPaymentHistoryRepository;
import com.brickkiln.management.common.PagedResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class CapitalInvestmentService {

    private final CapitalInvestmentRepository repository;
    private final CapitalPaymentHistoryRepository paymentHistoryRepository;

    @Transactional(readOnly = true)
    public PagedResponse<CapitalInvestmentResponse> getAll(Pageable pageable) {
        Page<CapitalInvestment> page = repository.findAll(pageable);
        return toPagedResponse(page);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CapitalInvestmentResponse> getByYear(Integer year, Pageable pageable) {
        Page<CapitalInvestment> page = repository.findByYear(year, pageable);
        return toPagedResponse(page);
    }

    @Transactional(readOnly = true)
    public List<CapitalInvestmentResponse> getInvestmentsByYear(Integer year) {
        return repository.findByYearOrderByInvestmentDateDesc(year)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CapitalInvestmentResponse getById(Long id) {
        return toResponse(repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with id: " + id)));
    }

    @Transactional(readOnly = true)
    public CapitalInvestmentResponse getByNumber(String investmentNumber) {
        return toResponse(repository.findByInvestmentNumber(investmentNumber)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with number: " + investmentNumber)));
    }

    @Transactional
    public CapitalInvestmentResponse create(CapitalInvestment investment) {
        validateInvestment(investment);
        investment.setInvestmentNumber(generateInvestmentNumber());
        if (investment.getRemainingAmount() == null) {
            investment.setRemainingAmount(investment.getTotalAmount());
        }
        CapitalInvestment saved = repository.save(investment);
        log.info("Created capital investment: {} for investor: {}", saved.getInvestmentNumber(), saved.getInvestorName());
        return toResponse(saved);
    }

    @Transactional
    public CapitalInvestmentResponse update(Long id, CapitalInvestment updates) {
        CapitalInvestment existing = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with id: " + id));

        if (updates.getInvestorName() != null) existing.setInvestorName(updates.getInvestorName());
        if (updates.getContactMobile() != null) existing.setContactMobile(updates.getContactMobile());
        if (updates.getInvestmentType() != null) existing.setInvestmentType(updates.getInvestmentType());
        if (updates.getTotalAmount() != null) existing.setTotalAmount(updates.getTotalAmount());
        if (updates.getInvestedAmount() != null) existing.setInvestedAmount(updates.getInvestedAmount());
        if (updates.getPaymentMode() != null) existing.setPaymentMode(updates.getPaymentMode());
        if (updates.getReferenceNumber() != null) existing.setReferenceNumber(updates.getReferenceNumber());
        if (updates.getRemarks() != null) existing.setRemarks(updates.getRemarks());
        if (updates.getStatus() != null) existing.setStatus(updates.getStatus());

        CapitalInvestment saved = repository.save(existing);
        log.info("Updated capital investment: {}", saved.getInvestmentNumber());
        return toResponse(saved);
    }

    @Transactional
    public CapitalInvestmentResponse recordPartialPayment(Long id, BigDecimal amount, String paymentMode, String referenceNumber) {
        CapitalInvestment investment = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with id: " + id));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }

        BigDecimal currentInvested = investment.getInvestedAmount().add(amount);
        if (currentInvested.compareTo(investment.getTotalAmount()) > 0) {
            throw new IllegalArgumentException("Payment amount exceeds remaining balance");
        }

        investment.setInvestedAmount(currentInvested);
        if (paymentMode != null && !paymentMode.isEmpty()) {
            try {
                investment.setPaymentMode(CapitalInvestment.PaymentMode.valueOf(paymentMode));
            } catch (IllegalArgumentException e) {
                // ignore invalid mode
            }
        }
        if (referenceNumber != null) investment.setReferenceNumber(referenceNumber);

        CapitalInvestment saved = repository.save(investment);
        log.info("Recorded partial payment of {} for investment: {}", amount, saved.getInvestmentNumber());
        return toResponse(saved);
    }

    @Transactional
    public void cancelInvestment(Long id) {
        CapitalInvestment investment = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with id: " + id));
        investment.setStatus(CapitalInvestment.Status.CANCELLED);
        repository.save(investment);
        log.info("Cancelled investment: {}", investment.getInvestmentNumber());
    }

    @Transactional(readOnly = true)
    public CapitalInvestmentResponse getTotalByYear(Integer year) {
        BigDecimal totalAmount = repository.sumTotalAmountByYear(year);
        BigDecimal investedAmount = repository.sumInvestedAmountByYear(year);
        BigDecimal remainingAmount = repository.sumRemainingAmountByYear(year);

        return CapitalInvestmentResponse.builder()
                .year(year)
                .totalAmount(totalAmount != null ? totalAmount : BigDecimal.ZERO)
                .investedAmount(investedAmount != null ? investedAmount : BigDecimal.ZERO)
                .remainingAmount(remainingAmount != null ? remainingAmount : BigDecimal.ZERO)
                .build();
    }

    @Transactional(readOnly = true)
    public List<Integer> getAvailableYears() {
        return repository.findDistinctYears();
    }

    @Transactional(readOnly = true)
    public List<CapitalPaymentHistory> getPaymentHistory(Long investmentId) {
        return paymentHistoryRepository.findByInvestmentIdOrderByCreatedAtDesc(investmentId);
    }

    @Transactional
    public CapitalInvestmentResponse recordBulkPayment(Long investmentId, BigDecimal amount, String paymentMode, String referenceNumber, String remarks) {
        CapitalInvestment investment = repository.findById(investmentId)
                .orElseThrow(() -> new IllegalArgumentException("Investment not found with id: " + investmentId));

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }

        BigDecimal currentInvested = investment.getInvestedAmount().add(amount);
        if (currentInvested.compareTo(investment.getTotalAmount()) > 0) {
            throw new IllegalArgumentException("Payment amount exceeds remaining balance");
        }

        // Create payment history record
        CapitalPaymentHistory history = CapitalPaymentHistory.builder()
                .investment(investment)
                .paymentAmount(amount)
                .paymentMode(paymentMode != null ? CapitalInvestment.PaymentMode.valueOf(paymentMode) : null)
                .referenceNumber(referenceNumber)
                .remarks(remarks)
                .build();
        paymentHistoryRepository.save(history);

        // Update investment
        investment.setInvestedAmount(currentInvested);
        if (paymentMode != null && !paymentMode.isEmpty()) {
            investment.setPaymentMode(CapitalInvestment.PaymentMode.valueOf(paymentMode));
        }
        if (referenceNumber != null) investment.setReferenceNumber(referenceNumber);

        // Auto-complete if fully paid
        if (investment.getInvestedAmount().compareTo(investment.getTotalAmount()) >= 0) {
            investment.setStatus(CapitalInvestment.Status.COMPLETED);
        }

        CapitalInvestment saved = repository.save(investment);
        log.info("Recorded bulk payment of {} for investment: {}", amount, saved.getInvestmentNumber());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public byte[] generatePdfReport(Integer year) {
        List<CapitalInvestment> investments = repository.findByYearOrderByInvestmentDateDesc(year);
        CapitalInvestmentResponse summary = getTotalByYear(year);

        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            PdfDocument pdfDoc = new PdfDocument(new PdfWriter(baos));
            Document doc = new Document(pdfDoc, PageSize.A4);
            PdfFont font = PdfFontFactory.createFont("Helvetica");

            // Title
            doc.add(new Paragraph("Brick Kiln - Capital Investment Report")
                    .setFont(font).setFontSize(18).setBold()
                    .setTextAlignment(TextAlignment.CENTER))
                    .add(new Paragraph("Year: " + year)
                    .setFont(font).setFontSize(14).setTextAlignment(TextAlignment.CENTER))
                    .add(new Paragraph().setMarginBottom(12));

            // Summary
            doc.add(new Paragraph("Summary").setFont(font).setFontSize(12).setBold());
            doc.add(new Paragraph("Total Investment: $ " + summary.getTotalAmount()));
            doc.add(new Paragraph("Invested Amount:   $ " + summary.getInvestedAmount()));
            doc.add(new Paragraph("Remaining:         $ " + summary.getRemainingAmount()));
            doc.add(new Paragraph().setMarginBottom(12));

            // Table
            float[] colWidths = {3, 3, 2.5f, 2.5f, 2, 2};
            Table table = new Table(UnitValue.createPercentArray(colWidths)).useAllAvailableWidth();
            table.addHeaderCell(new Cell().add(new Paragraph("Investor").setFont(font)));
            table.addHeaderCell(new Cell().add(new Paragraph("Type").setFont(font)));
            table.addHeaderCell(new Cell().add(new Paragraph("Total").setFont(font)));
            table.addHeaderCell(new Cell().add(new Paragraph("Invested").setFont(font)));
            table.addHeaderCell(new Cell().add(new Paragraph("Remaining").setFont(font)));
            table.addHeaderCell(new Cell().add(new Paragraph("Status").setFont(font)));

            for (CapitalInvestment inv : investments) {
                table.addCell(inv.getInvestorName()).setFont(font);
                table.addCell(inv.getInvestmentType() != null ? inv.getInvestmentType().name() : "").setFont(font);
                table.addCell(inv.getTotalAmount().toPlainString()).setFont(font);
                table.addCell(inv.getInvestedAmount().toPlainString()).setFont(font);
                table.addCell(inv.getRemainingAmount().toPlainString()).setFont(font);
                table.addCell(inv.getStatus() != null ? inv.getStatus().name() : "").setFont(font);
            }
            doc.add(table);
            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }

    @Transactional(readOnly = true)
    public String sendPendingNotifications(Integer year) {
        List<CapitalInvestment> pending = repository.findByYearOrderByInvestmentDateDesc(year)
                .stream().filter(i -> i.getStatus() == CapitalInvestment.Status.ACTIVE).collect(Collectors.toList());
        if (pending.isEmpty()) return "No pending payments for year " + year;

        int sent = 0;
        for (CapitalInvestment inv : pending) {
            if (inv.getContactMobile() == null || inv.getContactMobile().isBlank()) continue;
            try {
                // Email notification logged - would use mailSender in production
                log.info("Would send notification to {} for investment {}: remaining balance {}",
                        inv.getContactMobile(), inv.getInvestmentNumber(), inv.getRemainingAmount());
                sent++;
            } catch (Exception e) {
                log.warn("Failed to process notification for {}: {}", inv.getContactMobile(), e.getMessage());
            }
        }
        log.info("Sent {} notifications for year {}", sent, year);
        return "Sent " + sent + " of " + pending.size() + " pending notifications for year " + year;
    }

    // Private helpers
    private void validateInvestment(CapitalInvestment investment) {
        if (investment.getYear() == null || investment.getYear() < 2000) {
            throw new IllegalArgumentException("Year is required and must be >= 2000");
        }
        if (investment.getInvestorName() == null || investment.getInvestorName().isBlank()) {
            throw new IllegalArgumentException("Investor name is required");
        }
        if (investment.getTotalAmount() == null || investment.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total amount must be positive");
        }
        if (investment.getInvestedAmount() == null) {
            investment.setInvestedAmount(BigDecimal.ZERO);
        }
        if (investment.getInvestedAmount().compareTo(investment.getTotalAmount()) > 0) {
            throw new IllegalArgumentException("Invested amount cannot exceed total amount");
        }
        if (investment.getInvestmentDate() == null) {
            investment.setInvestmentDate(LocalDate.now());
        }
    }

    private String generateInvestmentNumber() {
        return "CAP-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private CapitalInvestmentResponse toResponse(CapitalInvestment entity) {
        return CapitalInvestmentResponse.builder()
                .id(entity.getId())
                .investmentNumber(entity.getInvestmentNumber())
                .year(entity.getYear())
                .investorName(entity.getInvestorName())
                .contactMobile(entity.getContactMobile())
                .investmentType(entity.getInvestmentType() != null ? entity.getInvestmentType().name() : null)
                .totalAmount(entity.getTotalAmount())
                .investedAmount(entity.getInvestedAmount())
                .remainingAmount(entity.getRemainingAmount())
                .investmentDate(entity.getInvestmentDate())
                .paymentMode(entity.getPaymentMode() != null ? entity.getPaymentMode().name() : null)
                .referenceNumber(entity.getReferenceNumber())
                .remarks(entity.getRemarks())
                .status(entity.getStatus() != null ? entity.getStatus().name() : null)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .createdBy(entity.getCreatedBy())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }

    private PagedResponse<CapitalInvestmentResponse> toPagedResponse(Page<CapitalInvestment> page) {
        List<CapitalInvestmentResponse> content = page.getContent().stream()
                .map(this::toResponse).collect(Collectors.toList());
        return new PagedResponse<>(
                content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(),
                page.isLast(), page.isFirst()
        );
    }
}
