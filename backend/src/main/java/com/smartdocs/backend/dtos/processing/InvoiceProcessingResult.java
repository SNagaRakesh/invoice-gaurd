package com.smartdocs.backend.dtos.processing;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationError;
import com.smartdocs.backend.enums.ValidationStatus;

import java.util.List;

public record InvoiceProcessingResult(
        boolean duplicate,
        InvoiceExtractionResult extractedInvoice,
        ValidationStatus validationStatus,
        List<InvoiceValidationError> validationErrors
) {
}