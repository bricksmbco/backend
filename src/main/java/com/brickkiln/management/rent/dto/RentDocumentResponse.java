package com.brickkiln.management.rent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RentDocumentResponse {
    private Long id;
    private String documentName;
    private String documentType;
    private String fileName;
    private Long fileSizeBytes;
    private String mimeType;
    private String description;
    private com.brickkiln.management.rent.entity.RentDocument.DocumentStatus status;
    private LocalDateTime uploadedAt;
    private LocalDateTime updatedAt;
}
