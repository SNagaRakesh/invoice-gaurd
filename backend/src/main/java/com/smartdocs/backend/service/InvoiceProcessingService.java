package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.processing.InvoiceProcessingResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationResult;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class InvoiceProcessingService {

    private final PdfExtractionService pdfExtractionService;
    private final GeminiInvoiceExtractionService geminiInvoiceExtractionService;
    private final DuplicateDetectionService duplicateDetectionService;
    private final InvoiceValidationService invoiceValidationService;

    public InvoiceProcessingService(
            PdfExtractionService pdfExtractionService,
            GeminiInvoiceExtractionService geminiInvoiceExtractionService,
            DuplicateDetectionService duplicateDetectionService,
            InvoiceValidationService invoiceValidationService) {

        this.pdfExtractionService = pdfExtractionService;
        this.geminiInvoiceExtractionService = geminiInvoiceExtractionService;
        this.duplicateDetectionService = duplicateDetectionService;
        this.invoiceValidationService = invoiceValidationService;
    }

    public InvoiceProcessingResult processInvoice(byte[] pdfContent)
            throws IOException {

        String extractedText = pdfExtractionService.extractText(pdfContent);

        InvoiceExtractionResult extractionResult =
                geminiInvoiceExtractionService.extractInvoiceData(extractedText);

        boolean duplicate = duplicateDetectionService.isDuplicate(extractionResult);

        if(duplicate) {
            return new InvoiceProcessingResult(
                    true,
                    extractionResult,
                    null,
                    List.of()
            );
        }

        InvoiceValidationResult validationResult =
                invoiceValidationService.validate(extractionResult);

        return new InvoiceProcessingResult(
                false,
                validationResult.invoiceExtractionResult(),
                validationResult.status(),
                validationResult.errors()
        );
    }
}
