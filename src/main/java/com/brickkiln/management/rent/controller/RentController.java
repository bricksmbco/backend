package com.brickkiln.management.rent.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.rent.dto.CreateRentRecordRequest;
import com.brickkiln.management.rent.dto.RentRecordResponse;
import com.brickkiln.management.rent.dto.RentReportResponse;
import com.brickkiln.management.rent.dto.UpdateRentRecordRequest;
import com.brickkiln.management.rent.dto.UploadRentDocumentRequest;
import com.brickkiln.management.rent.entity.RentRecord;
import com.brickkiln.management.rent.service.RentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/rent")
@RequiredArgsConstructor
@Tag(name = "Rent Management", description = "Endpoints for managing land and chimney rent")
public class RentController {

    private final RentService rentService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "List and search rent records with pagination")
    public ResponseEntity<ApiResponse<Page<RentRecordResponse>>> getRentRecords(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String rentType,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(page, size);
        RentRecord.RentType parsedRentType = (rentType != null && !rentType.isBlank())
                ? RentRecord.RentType.valueOf(rentType) : null;
        Page<RentRecordResponse> records = rentService.searchRentRecords(search, parsedRentType, startDate, endDate, pageRequest);
        return ResponseEntity.ok(ApiResponse.success("Rent records retrieved successfully", records));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Create a new rent record")
    public ResponseEntity<ApiResponse<RentRecordResponse>> createRentRecord(
            @Valid @RequestBody CreateRentRecordRequest request) {
        RentRecordResponse record = rentService.createRentRecord(request);
        return new ResponseEntity<>(ApiResponse.success("Rent record created successfully", record), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "Get rent record details by ID")
    public ResponseEntity<ApiResponse<RentRecordResponse>> getRentRecordById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Rent record retrieved successfully", rentService.getRentRecordById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Update a rent record")
    public ResponseEntity<ApiResponse<RentRecordResponse>> updateRentRecord(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRentRecordRequest request) {
        RentRecordResponse record = rentService.updateRentRecord(id, request);
        return ResponseEntity.ok(ApiResponse.success("Rent record updated successfully", record));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Cancel a rent record")
    public ResponseEntity<ApiResponse<RentRecordResponse>> cancelRentRecord(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Rent record cancelled successfully", rentService.cancelRentRecord(id)));
    }

    @PatchMapping("/{id}/expire")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Expire a rent record")
    public ResponseEntity<ApiResponse<RentRecordResponse>> expireRentRecord(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Rent record expired successfully", rentService.expireRentRecord(id)));
    }

    @GetMapping("/report")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.REPORT_VIEW + "')")
    @Operation(summary = "Get rent report")
    public ResponseEntity<ApiResponse<RentReportResponse>> getRentReport() {
        return ResponseEntity.ok(ApiResponse.success("Rent report retrieved successfully", rentService.getRentReport()));
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "Get all active rent records")
    public ResponseEntity<ApiResponse<List<RentRecordResponse>>> getActiveRentRecords() {
        return ResponseEntity.ok(ApiResponse.success("Active rent records retrieved successfully", rentService.getActiveRentRecords()));
    }

    // Document endpoints
    @GetMapping("/{rentId}/documents")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "Get all documents for a rent record")
    public ResponseEntity<ApiResponse<List<RentRecordResponse.RentDocumentResponse>>> getDocuments(@PathVariable Long rentId) {
        return ResponseEntity.ok(ApiResponse.success("Documents retrieved successfully", rentService.getDocumentsForRent(rentId)));
    }

    @PostMapping("/{rentId}/documents")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Upload a document for a rent record")
    public ResponseEntity<ApiResponse<RentRecordResponse.RentDocumentResponse>> uploadDocument(
            @PathVariable Long rentId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentName") String documentName,
            @RequestParam("documentType") String documentType,
            @RequestParam(required = false) String description) {
        UploadRentDocumentRequest req = UploadRentDocumentRequest.builder()
                .documentName(documentName)
                .documentType(documentType)
                .description(description)
                .build();
        RentRecordResponse.RentDocumentResponse doc = rentService.uploadDocument(rentId, req, file);
        return new ResponseEntity<>(ApiResponse.success("Document uploaded successfully", doc), HttpStatus.CREATED);
    }

    @DeleteMapping("/{rentId}/documents/{docId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Delete a document from a rent record")
    public ResponseEntity<ApiResponse<String>> deleteDocument(@PathVariable Long rentId, @PathVariable Long docId) {
        rentService.deleteDocument(rentId, docId);
        return ResponseEntity.ok(ApiResponse.success("Document deleted successfully", "Document deleted successfully"));
    }

    @GetMapping("/{rentId}/documents/{docId}/download")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "Download a document")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable Long rentId, @PathVariable Long docId) {
        byte[] content = rentService.downloadDocument(rentId, docId);
        RentRecordResponse.RentDocumentResponse doc = rentService.getDocumentById(rentId, docId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                .contentType(MediaType.parseMediaType(doc.getMimeType() != null ? doc.getMimeType() : "application/octet-stream"))
                .contentLength(doc.getFileSizeBytes() != null ? doc.getFileSizeBytes() : 0)
                .body(content);
    }
}
