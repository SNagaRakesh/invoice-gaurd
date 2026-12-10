package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class InvoiceProcessingService {

    private final PdfExtractionService pdfExtractionService;
    private final GeminiInvoiceExtractionService geminiInvoiceExtractionService;

    public InvoiceProcessingService(
            PdfExtractionService pdfExtractionService,
            GeminiInvoiceExtractionService geminiInvoiceExtractionService) {
        this.pdfExtractionService = pdfExtractionService;
        this.geminiInvoiceExtractionService = geminiInvoiceExtractionService;
    }

    public InvoiceExtractionResult processInvoice(byte[] pdfContent) throws IOException {
        String extractedText = pdfExtractionService.extractText(pdfContent);

        return geminiInvoiceExtractionService.extractInvoiceData(extractedText);
    }
}
