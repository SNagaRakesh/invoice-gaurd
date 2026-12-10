package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.repositories.InvoiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class DuplicateDetectionServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @InjectMocks
    private DuplicateDetectionService duplicateDetectionService;

    @Test
    void shouldReturnTrueWhenInvoiceAlreadyExists() {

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

        when(invoiceRepository.existsByVendorNameAndInvoiceNumber(
                extractionResult.vendorName(),
                extractionResult.invoiceNumber()
        )).thenReturn(true);

        boolean result = duplicateDetectionService.isDuplicate(extractionResult);

        assertTrue(result);
    }

    //New invoice returns false
    @Test
    void shouldReturnFalseWhenInvoiceDoesNotExist() {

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

        when(invoiceRepository.existsByVendorNameAndInvoiceNumber(
                extractionResult.vendorName(),
                extractionResult.invoiceNumber()
        )).thenReturn(false);

        boolean result = duplicateDetectionService.isDuplicate(extractionResult);

        assertFalse(result);
    }

    //verify repository interaction
    @Test
    void shouldCheckRepositoryUsingVendorNameAndInvoiceNumber() {

        InvoiceExtractionResult extractionResult = new InvoiceExtractionResult(
                "ABC Technologies",
                "INV-003",
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 30),
                "INR",
                new BigDecimal("2000.00"),
                new BigDecimal("360.00"),
                new BigDecimal("2360.00"),
                List.of()
        );

        when(invoiceRepository.existsByVendorNameAndInvoiceNumber(
                "ABC Technologies",
                "INV-003"
        )).thenReturn(false);

        duplicateDetectionService.isDuplicate(extractionResult);

        verify(invoiceRepository).existsByVendorNameAndInvoiceNumber(
                "ABC Technologies",
                "INV-003"
        );
    }

    //missing vendor name
    @Test
    void shouldThrowExceptionWhenVendorNameIsMissing() {

        InvoiceExtractionResult result = new InvoiceExtractionResult(
                null, "INV-001", null, null, "INR",
                null, null, null, List.of()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> duplicateDetectionService.isDuplicate(result)
        );

        verifyNoInteractions(invoiceRepository);
    }

    //missing invoice number
    @Test
    void shouldThrowExceptionWhenInvoiceNumberIsMissing() {

        InvoiceExtractionResult result = new InvoiceExtractionResult(
                "ABC Technologies", " ", null, null, "INR",
                null, null, null, List.of()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> duplicateDetectionService.isDuplicate(result)
        );

        verifyNoInteractions(invoiceRepository);
    }
}
