package com.smartdocs.backend.dtos.validation;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.enums.ValidationStatus;

import java.util.List;

public record InvoiceValidationResult(
        ValidationStatus status,
        InvoiceExtractionResult invoiceExtractionResult,
        List<InvoiceValidationError> errors
) {
    public boolean isValid() {
        return status == ValidationStatus.VALID;
    }

    public boolean requiresReview() {
        return status == ValidationStatus.REQUIRES_REVIEW;
    }
}
