package com.smartdocs.backend.dtos.review;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;

public record InvoiceApprovalRequest(
        InvoiceExtractionResult invoice
) {
}
