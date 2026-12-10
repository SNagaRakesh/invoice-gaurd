package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.processing.InvoiceProcessingResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationResult;
import com.smartdocs.backend.enums.ValidationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoiceProcessingServiceTest {

    private PdfExtractionService pdfExtractionService;
    private GeminiInvoiceExtractionService geminiInvoiceExtractionService;
    private DuplicateDetectionService duplicateDetectionService;
    private InvoiceProcessingService invoiceProcessingService;
    private InvoiceValidationService invoiceValidationService;

    @BeforeEach
    void setUp() {
        pdfExtractionService = mock(PdfExtractionService.class);
        geminiInvoiceExtractionService = mock(GeminiInvoiceExtractionService.class);
        duplicateDetectionService = mock(DuplicateDetectionService.class);
        invoiceValidationService = mock(InvoiceValidationService.class);

        invoiceProcessingService = new InvoiceProcessingService(
                pdfExtractionService,
                geminiInvoiceExtractionService,
                duplicateDetectionService,
                invoiceValidationService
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

        InvoiceExtractionResult extractionResult =
                mock(InvoiceExtractionResult.class);

        when(pdfExtractionService.extractText(pdfContent))
                .thenReturn(extractedText);

        when(geminiInvoiceExtractionService.extractInvoiceData(extractedText))
                .thenReturn(extractionResult);

        when(duplicateDetectionService.isDuplicate(extractionResult))
                .thenReturn(true);

        invoiceProcessingService.processInvoice(pdfContent);

        verify(pdfExtractionService, times(1))
                .extractText(pdfContent);

        verify(geminiInvoiceExtractionService, times(1))
                .extractInvoiceData(extractedText);
    }

    //duplicate invoice processing test
    @Test
    void shouldStopProcessingWhenInvoiceIsDuplicate() throws IOException {

        byte[] pdfContent = "sample pdf".getBytes();

        String extractedText = "Sample invoice text";

        InvoiceExtractionResult extractionResult = new InvoiceExtractionResult(
                "ABC Technologies",
                "INV-001",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                "INR",
                new BigDecimal("10000.00"),
                new BigDecimal("1800.00"),
                new BigDecimal("11800.00"),
                List.of()
        );

        when(pdfExtractionService.extractText(pdfContent))
                .thenReturn(extractedText);

        when(geminiInvoiceExtractionService.extractInvoiceData(extractedText))
                .thenReturn(extractionResult);

        when(duplicateDetectionService.isDuplicate(extractionResult))
                .thenReturn(true);

        InvoiceProcessingResult result =
                invoiceProcessingService.processInvoice(pdfContent);

        assertTrue(result.duplicate());
        assertNull(result.validationStatus());

        verify(duplicateDetectionService).isDuplicate(extractionResult);

        // Validation must never execute for duplicate invoices
        verifyNoInteractions(invoiceValidationService);
        verify(duplicateDetectionService).isDuplicate(extractionResult);
    }

    //new invoice continues processing
    @Test
    void shouldReturnProcessingResultWhenInvoiceIsNotDuplicate() throws IOException {

        byte[] pdfContent = "sample pdf".getBytes();

        String extractedText = "Sample invoice text";

        InvoiceExtractionResult extractionResult = new InvoiceExtractionResult(
                "XYZ Technologies",
                "INV-002",
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 30),
                "INR",
                new BigDecimal("5000.00"),
                new BigDecimal("900.00"),
                new BigDecimal("5900.00"),
                List.of()
        );

        InvoiceValidationResult validationResult = new InvoiceValidationResult(
                ValidationStatus.VALID,
                extractionResult,
                List.of()
        );

        when(pdfExtractionService.extractText(pdfContent))
                .thenReturn(extractedText);

        when(geminiInvoiceExtractionService.extractInvoiceData(extractedText))
                .thenReturn(extractionResult);

        when(duplicateDetectionService.isDuplicate(extractionResult))
                .thenReturn(false);

        when(invoiceValidationService.validate(extractionResult))
                .thenReturn(validationResult);

        InvoiceProcessingResult result =
                invoiceProcessingService.processInvoice(pdfContent);

        assertFalse(result.duplicate());
        assertEquals(extractionResult, result.extractedInvoice());
        assertEquals(ValidationStatus.VALID, result.validationStatus());
        assertTrue(result.validationErrors().isEmpty());
    }

    //PDF Extraction failure
    @Test
    void shouldNotProceedWhenPdfTextExtractionFails() throws IOException {

        byte[] pdfContent = "invalid pdf".getBytes();

        when(pdfExtractionService.extractText(pdfContent))
                .thenThrow(new IOException("PDF extraction failed"));

        assertThrows(
                IOException.class,
                () -> invoiceProcessingService.processInvoice(pdfContent)
        );

        verifyNoInteractions(geminiInvoiceExtractionService);
        verifyNoInteractions(duplicateDetectionService);
        verifyNoInteractions(invoiceValidationService);
    }
}
