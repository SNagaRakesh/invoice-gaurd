package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.ai.chat.client.ChatClient;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiInvoiceExtractionServiceTest {

    @Mock
    private ChatClient chatClient;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    @InjectMocks
    private GeminiInvoiceExtractionService service;

    @Test
    void shouldExtractStructuredInvoiceData() {

        // Arrange

        String invoiceText = """
                TAX INVOICE
                Vendor Name: ABC Technologies Pvt Ltd
                Invoice Number: INV-2026-001
                Invoice Date: 2026-12-01
                Due Date: 2026-12-15
                Currency: INR
                Subtotal: 102000
                Tax Amount: 18360
                Total Amount: 120360
                """;

        InvoiceExtractionResult expectedResult =
                new InvoiceExtractionResult(
                        "ABC Technologies Pvt Ltd",
                        "INV-2026-001",
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 15),
                        "INR",
                        new BigDecimal("102000"),
                        new BigDecimal("18360"),
                        new BigDecimal("120360"),
                        List.of()
                );

        when(chatClient.prompt()).thenReturn(requestSpec);

        when(requestSpec.system(anyString()))
                .thenReturn(requestSpec);

        when(requestSpec.user(invoiceText))
                .thenReturn(requestSpec);

        when(requestSpec.call())
                .thenReturn(responseSpec);

        when(responseSpec.entity(InvoiceExtractionResult.class))
                .thenReturn(expectedResult);

        // Act

        InvoiceExtractionResult result =
                service.extractInvoiceData(invoiceText);

        // Assert

        assertNotNull(result);

        assertEquals(
                "ABC Technologies Pvt Ltd",
                result.vendorName()
        );

        assertEquals(
                "INV-2026-001",
                result.invoiceNumber()
        );

        assertEquals(
                new BigDecimal("120360"),
                result.totalAmount()
        );

        verify(chatClient).prompt();
        verify(requestSpec).user(invoiceText);
        verify(responseSpec).entity(InvoiceExtractionResult.class);
    }
}