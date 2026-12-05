package com.brickkiln.management.rent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadRentDocumentRequest {
    private String documentName;
    private String documentType;
    private String description;
}
