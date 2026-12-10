package com.smartdocs.backend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.mockito.Mockito.*;

class InvoiceProcessingServiceTest {

    private PdfExtractionService pdfExtractionService;
    private GeminiInvoiceExtractionService geminiInvoiceExtractionService;

    private InvoiceProcessingService invoiceProcessingService;

    @BeforeEach
    void setUp() {
        pdfExtractionService = mock(PdfExtractionService.class);
        geminiInvoiceExtractionService = mock(GeminiInvoiceExtractionService.class);

        invoiceProcessingService = new InvoiceProcessingService(
                pdfExtractionService,
                geminiInvoiceExtractionService
        );
    }

    @Test
    void shouldExtractPdfTextAndPassItToGemini() throws IOException {
        byte[] pdfContent = new byte[]{1, 2, 3};

        String extractedText = """
                TAX INVOICE
                Vendor: Acme Office Supplies
                Invoice Number: INV-2026-001
                Subtotal: 1000.00
                Tax: 180.00
                Total: 1180.00
                """;
        when(pdfExtractionService.extractText(pdfContent)).thenReturn(extractedText);

        invoiceProcessingService.processInvoice(pdfContent);

        verify(pdfExtractionService, times(1))
                .extractText(pdfContent);

        verify(geminiInvoiceExtractionService, times(1))
                .extractInvoiceData(extractedText);
    }
}
