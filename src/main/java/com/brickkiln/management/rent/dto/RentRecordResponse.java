package com.brickkiln.management.rent.dto;

import com.brickkiln.management.rent.entity.RentDocument;
import com.brickkiln.management.rent.entity.RentRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentRecordResponse {
    private Long id;
    private String rentNumber;
    private RentRecord.RentType rentType;
    private String ownerName;
    private String ownerMobile;
    private String ownerAddress;
    private String khasra;
    private String kata;
    private String plotNumber;
    private String surveyNumber;
    private String village;
    private String taluka;
    private String district;
    private String state;
    private BigDecimal landArea;
    private String landAreaUnit;
    private String landType;
    private BigDecimal rentAmount;
    private BigDecimal totalPaid;
    private BigDecimal outstandingBalance;
    private String rentPeriod;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private RentRecord.PaymentMode paymentMode;
    private String referenceNumber;
    private String remarks;
    private List<RentDocumentResponse> documents;
    private RentRecord.RentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RentDocumentResponse {
        private Long id;
        private String documentName;
        private String documentType;
        private String fileName;
        private Long fileSizeBytes;
        private String mimeType;
        private String description;
        private RentDocument.DocumentStatus status;
        private LocalDateTime createdAt;
    }
}
