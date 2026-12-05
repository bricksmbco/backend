package com.brickkiln.management.backup.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.backup.service.BackupService;
import com.brickkiln.management.common.constants.EntitlementConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/backup")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Database Backup", description = "Admin-only database backup and restore operations")
public class BackupController {

    private final BackupService backupService;

    @PostMapping("/backup")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DB_BACKUP + "')")
    @Operation(summary = "Create a full database backup as SQL file")
    public ResponseEntity<ApiResponse<Map<String, String>>> createBackup() {
        try {
            Map<String, String> result = backupService.createBackup();
            return new ResponseEntity<>(ApiResponse.success("Database backup created successfully", result), HttpStatus.OK);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to create backup: " + e.getMessage()));
        }
    }

    @PostMapping(value = "/restore", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DB_BACKUP + "')")
    @Operation(summary = "Restore database from an uploaded SQL file")
    public ResponseEntity<ApiResponse<Map<String, String>>> restoreBackup(
            @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Please select a SQL file to restore"));
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".sql")) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Only .sql files are allowed for restoration"));
        }

        try {
            Map<String, String> result = backupService.restoreBackup(file.getInputStream(), fileName);
            return ResponseEntity.ok(ApiResponse.success("Database restored successfully from " + fileName, result));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to restore database: " + e.getMessage()));
        }
    }

    @GetMapping("/download/{filename}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DB_BACKUP + "')")
    @Operation(summary = "Download a backup SQL file")
    public ResponseEntity<byte[]> downloadBackup(@PathVariable String filename) {
        try {
            byte[] content = backupService.downloadBackup(filename);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(content);
        } catch (IOException e) {
            log.error("Failed to download backup '{}': {}", filename, e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DB_BACKUP + "')")
    @Operation(summary = "List all available backup files")
    public ResponseEntity<ApiResponse<Object>> listBackups() {
        try {
            return ResponseEntity.ok(ApiResponse.success("Backups retrieved successfully", backupService.listBackups()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to list backups: " + e.getMessage()));
        }
    }
}
