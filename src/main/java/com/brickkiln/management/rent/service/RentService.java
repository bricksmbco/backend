package com.brickkiln.management.rent.service;

import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.rent.dto.CreateRentRecordRequest;
import com.brickkiln.management.rent.dto.RentRecordResponse;
import com.brickkiln.management.rent.dto.RentReportResponse;
import com.brickkiln.management.rent.dto.UpdateRentRecordRequest;
import com.brickkiln.management.rent.dto.UploadRentDocumentRequest;
import com.brickkiln.management.rent.entity.RentDocument;
import com.brickkiln.management.rent.entity.RentRecord;
import com.brickkiln.management.rent.repository.RentDocumentRepository;
import com.brickkiln.management.rent.repository.RentRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RentService {

    private final RentRecordRepository rentRepository;
    private final RentDocumentRepository documentRepository;

    @Value("${app.rent.document-storage-path:./uploads/rent-documents}")
    private String documentStoragePath;

    @Transactional(readOnly = true)
    public Page<RentRecordResponse> searchRentRecords(String search, RentRecord.RentType rentType,
                                                      LocalDate startDate, LocalDate endDate,
                                                      PageRequest pageable) {
        Page<RentRecord> records;
        if (search != null && !search.isBlank()) {
            records = rentRepository.searchByRentNumberOrOwnerName(search, pageable);
        } else if (rentType != null) {
            records = rentRepository.findByRentType(rentType, pageable);
        } else if (startDate != null && endDate != null) {
            records = rentRepository.findByValidDateRange(startDate, endDate, pageable);
        } else {
            records = rentRepository.findAll(pageable);
        }
        return records.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public RentRecordResponse getRentRecordById(Long id) {
        RentRecord record = rentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", id));
        return mapToResponse(record);
    }

    @Transactional
    public RentRecordResponse createRentRecord(CreateRentRecordRequest request) {
        String rentNumber = request.getRentNumber();
        if (rentNumber == null || rentNumber.isBlank()) {
            rentNumber = generateRentNumber(request.getRentType());
        }
        log.info("Creating rent record with number: {}", rentNumber);
        RentRecord record = RentRecord.builder()
                .rentNumber(rentNumber)
                .rentType(request.getRentType())
                .ownerName(request.getOwnerName())
                .ownerMobile(request.getOwnerMobile())
                .ownerAddress(request.getOwnerAddress())
                .khasra(request.getKhasra())
                .kata(request.getKata())
                .plotNumber(request.getPlotNumber())
                .surveyNumber(request.getSurveyNumber())
                .village(request.getVillage())
                .taluka(request.getTaluka())
                .district(request.getDistrict())
                .state(request.getState())
                .landArea(request.getLandArea())
                .landAreaUnit(request.getLandAreaUnit())
                .landType(request.getLandType())
                .rentAmount(request.getRentAmount())
                .totalPaid(BigDecimal.ZERO)
                .outstandingBalance(request.getRentAmount())
                .rentPeriod(request.getRentPeriod())
                .validFrom(request.getValidFrom())
                .validUntil(request.getValidUntil())
                .paymentMode(request.getPaymentMode())
                .referenceNumber(request.getReferenceNumber())
                .remarks(request.getRemarks())
                .status(RentRecord.RentStatus.ACTIVE)
                .build();
        record = rentRepository.save(record);
        log.info("Rent record created successfully with ID: {}", record.getId());
        return mapToResponse(record);
    }

    @Transactional
    public RentRecordResponse updateRentRecord(Long id, UpdateRentRecordRequest request) {
        RentRecord record = rentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", id));

        if (request.getRentNumber() != null) record.setRentNumber(request.getRentNumber());
        if (request.getRentType() != null) record.setRentType(request.getRentType());
        if (request.getOwnerName() != null) record.setOwnerName(request.getOwnerName());
        if (request.getOwnerMobile() != null) record.setOwnerMobile(request.getOwnerMobile());
        if (request.getOwnerAddress() != null) record.setOwnerAddress(request.getOwnerAddress());
        if (request.getKhasra() != null) record.setKhasra(request.getKhasra());
        if (request.getKata() != null) record.setKata(request.getKata());
        if (request.getPlotNumber() != null) record.setPlotNumber(request.getPlotNumber());
        if (request.getSurveyNumber() != null) record.setSurveyNumber(request.getSurveyNumber());
        if (request.getVillage() != null) record.setVillage(request.getVillage());
        if (request.getTaluka() != null) record.setTaluka(request.getTaluka());
        if (request.getDistrict() != null) record.setDistrict(request.getDistrict());
        if (request.getState() != null) record.setState(request.getState());
        if (request.getLandArea() != null) record.setLandArea(request.getLandArea());
        if (request.getLandAreaUnit() != null) record.setLandAreaUnit(request.getLandAreaUnit());
        if (request.getLandType() != null) record.setLandType(request.getLandType());
        if (request.getRentAmount() != null) record.setRentAmount(request.getRentAmount());
        if (request.getRentPeriod() != null) record.setRentPeriod(request.getRentPeriod());
        if (request.getValidFrom() != null) record.setValidFrom(request.getValidFrom());
        if (request.getValidUntil() != null) record.setValidUntil(request.getValidUntil());
        if (request.getPaymentMode() != null) record.setPaymentMode(request.getPaymentMode());
        if (request.getReferenceNumber() != null) record.setReferenceNumber(request.getReferenceNumber());
        if (request.getRemarks() != null) record.setRemarks(request.getRemarks());

        record = rentRepository.save(record);
        log.info("Rent record updated successfully with ID: {}", record.getId());
        return mapToResponse(record);
    }

    @Transactional
    public RentRecordResponse cancelRentRecord(Long id) {
        RentRecord record = rentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", id));
        if (record.getStatus() == RentRecord.RentStatus.CANCELLED) {
            throw new IllegalStateException("Rent record is already cancelled");
        }
        record.setStatus(RentRecord.RentStatus.CANCELLED);
        record = rentRepository.save(record);
        return mapToResponse(record);
    }

    @Transactional
    public RentRecordResponse expireRentRecord(Long id) {
        RentRecord record = rentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", id));
        if (record.getStatus() != RentRecord.RentStatus.ACTIVE) {
            throw new IllegalStateException("Rent record is not active");
        }
        record.setStatus(RentRecord.RentStatus.EXPIRED);
        record = rentRepository.save(record);
        return mapToResponse(record);
    }

    @Transactional(readOnly = true)
    public RentReportResponse getRentReport() {
        BigDecimal totalRentAmount = BigDecimal.ZERO;
        List<Object[]> typeData = rentRepository.getSummaryByTypeNative();
        List<Object[]> ownerData = rentRepository.getSummaryByOwnerNative();
        List<RentReportResponse.RentSummary> summaryByType = typeData.stream()
                .map(row -> RentReportResponse.RentSummary.builder()
                        .rentType((String) row[0]).totalAmount((BigDecimal) row[1])
                        .count(((Number) row[2]).intValue()).build())
                .collect(Collectors.toList());
        List<RentReportResponse.RentSummary> summaryByOwner = ownerData.stream()
                .map(row -> RentReportResponse.RentSummary.builder()
                        .rentType((String) row[0]).totalAmount((BigDecimal) row[1])
                        .count(((Number) row[2]).intValue()).build())
                .collect(Collectors.toList());
        for (RentRecord.RentType type : RentRecord.RentType.values()) {
            BigDecimal typeTotal = rentRepository.getTotalRentByType(type);
            totalRentAmount = totalRentAmount.add(typeTotal);
        }
        return RentReportResponse.builder()
                .totalRentAmount(totalRentAmount).summaryByType(summaryByType)
                .summaryByOwner(summaryByOwner).build();
    }

    @Transactional(readOnly = true)
    public List<RentRecordResponse> getActiveRentRecords() {
        return rentRepository.findActiveRentRecords(LocalDate.now()).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RentRecordResponse> getRecentRentRecords(int limit) {
        return rentRepository.findRecent(limit).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    // Document management methods
    @Transactional(readOnly = true)
    public List<RentRecordResponse.RentDocumentResponse> getDocumentsForRent(Long rentId) {
        return documentRepository.findByRentRecordIdOrderByCreatedAtDesc(rentId).stream()
                .map(this::mapDocumentToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RentRecordResponse.RentDocumentResponse getDocumentById(Long rentId, Long docId) {
        RentDocument doc = documentRepository.findById(docId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", docId));
        if (!doc.getRentRecord().getId().equals(rentId)) {
            throw new IllegalArgumentException("Document does not belong to the specified rent record");
        }
        return mapDocumentToResponse(doc);
    }

    @Transactional
    public RentRecordResponse.RentDocumentResponse uploadDocument(Long rentId, UploadRentDocumentRequest req, MultipartFile file) {
        RentRecord rentRecord = rentRepository.findById(rentId)
                .orElseThrow(() -> new ResourceNotFoundException("RentRecord", "id", rentId));
        String originalFileName = file.getOriginalFilename();
        String fileExtension = originalFileName != null && originalFileName.contains(".")
                ? originalFileName.substring(originalFileName.lastIndexOf(".")) : ".bin";
        String savedFileName = UUID.randomUUID().toString() + fileExtension;
        Path storagePath = Paths.get(documentStoragePath);
        try {
            Files.createDirectories(storagePath);
            Path targetLocation = storagePath.resolve(savedFileName);
            Files.copy(file.getInputStream(), targetLocation);
            RentDocument doc = RentDocument.builder()
                    .rentRecord(rentRecord)
                    .documentName(req.getDocumentName() != null ? req.getDocumentName() : originalFileName)
                    .documentType(req.getDocumentType() != null ? req.getDocumentType() : "OTHER")
                    .fileName(originalFileName)
                    .filePath(targetLocation.toAbsolutePath().toString())
                    .fileSizeBytes(file.getSize())
                    .mimeType(file.getContentType())
                    .description(req.getDescription())
                    .status(RentDocument.DocumentStatus.UPLOADED)
                    .build();
            doc = documentRepository.save(doc);
            log.info("Document uploaded for rent {}: {}", rentId, doc.getId());
            return mapDocumentToResponse(doc);
        } catch (IOException e) {
            log.error("Failed to upload document for rent {}: {}", rentId, e.getMessage());
            throw new RuntimeException("Failed to upload document: " + e.getMessage(), e);
        }
    }

    @Transactional
    public void deleteDocument(Long rentId, Long docId) {
        RentDocument doc = documentRepository.findById(docId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", docId));
        if (!doc.getRentRecord().getId().equals(rentId)) {
            throw new IllegalArgumentException("Document does not belong to the specified rent record");
        }
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.warn("Failed to delete physical file: {}", doc.getFilePath(), e);
        }
        documentRepository.delete(doc);
        log.info("Document {} deleted from rent {}", docId, rentId);
    }

    @Transactional(readOnly = true)
    public byte[] downloadDocument(Long rentId, Long docId) {
        RentDocument doc = documentRepository.findById(docId)
                .orElseThrow(() -> new ResourceNotFoundException("Document", "id", docId));
        if (!doc.getRentRecord().getId().equals(rentId)) {
            throw new IllegalArgumentException("Document does not belong to the specified rent record");
        }
        try {
            return Files.readAllBytes(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.error("Failed to read document file: {}", doc.getFilePath(), e);
            throw new RuntimeException("Failed to read document: " + e.getMessage(), e);
        }
    }

    private String generateRentNumber(RentRecord.RentType rentType) {
        String prefix = rentType == RentRecord.RentType.LAND_RENT ? "LR" : "CR";
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = rentRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    private RentRecordResponse mapToResponse(RentRecord record) {
        return RentRecordResponse.builder()
                .id(record.getId())
                .rentNumber(record.getRentNumber())
                .rentType(record.getRentType())
                .ownerName(record.getOwnerName())
                .ownerMobile(record.getOwnerMobile())
                .ownerAddress(record.getOwnerAddress())
                .khasra(record.getKhasra())
                .kata(record.getKata())
                .plotNumber(record.getPlotNumber())
                .surveyNumber(record.getSurveyNumber())
                .village(record.getVillage())
                .taluka(record.getTaluka())
                .district(record.getDistrict())
                .state(record.getState())
                .landArea(record.getLandArea())
                .landAreaUnit(record.getLandAreaUnit())
                .landType(record.getLandType())
                .rentAmount(record.getRentAmount())
                .totalPaid(record.getTotalPaid())
                .outstandingBalance(record.getOutstandingBalance())
                .rentPeriod(record.getRentPeriod())
                .validFrom(record.getValidFrom())
                .validUntil(record.getValidUntil())
                .paymentMode(record.getPaymentMode())
                .referenceNumber(record.getReferenceNumber())
                .remarks(record.getRemarks())
                .documents(record.getDocuments().stream()
                        .map(this::mapDocumentToResponse).collect(Collectors.toList()))
                .status(record.getStatus())
                .createdAt(record.getCreatedAt())
                .updatedAt(record.getUpdatedAt())
                .createdBy(record.getCreatedBy())
                .updatedBy(record.getUpdatedBy())
                .build();
    }

    private RentRecordResponse.RentDocumentResponse mapDocumentToResponse(RentDocument doc) {
        return RentRecordResponse.RentDocumentResponse.builder()
                .id(doc.getId())
                .documentName(doc.getDocumentName())
                .documentType(doc.getDocumentType())
                .fileName(doc.getFileName())
                .fileSizeBytes(doc.getFileSizeBytes())
                .mimeType(doc.getMimeType())
                .description(doc.getDescription())
                .status(doc.getStatus())
                .createdAt(doc.getCreatedAt())
                .build();
    }
}
