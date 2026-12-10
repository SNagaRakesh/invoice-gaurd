package com.smartdocs.backend.dtos.review;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationError;
import com.smartdocs.backend.enums.ValidationStatus;

import java.util.List;

public record InvoiceReviewResponse(
        String id,
        InvoiceExtractionResult invoice,
        boolean duplicate,
        ValidationStatus validationStatus,
        List<InvoiceValidationError> validationErrors
) {
}
