package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.extraction.InvoiceLineItemResult;
import com.smartdocs.backend.dtos.validation.InvoiceValidationResult;
import com.smartdocs.backend.enums.ValidationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


public class InvoiceValidationServiceTest {
    private InvoiceValidationService service;

    @BeforeEach
    public void setUp() {
        service = new InvoiceValidationService();
    }

    private InvoiceExtractionResult createValidInvoice() {
        return new InvoiceExtractionResult(
                "ABC Technologies",
                "INV-001",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                "INR",
                new BigDecimal("1000.00"),
                new BigDecimal("180.00"),
                new BigDecimal("1180.00"),
                List.of(
                        new InvoiceLineItemResult(
                                "Software Development",
                                new BigDecimal("2"),
                                new BigDecimal("500.00"),
                                new BigDecimal("1000.00")
                        )
                )
        );
    }

    //valid test case
    @Test
    void shouldReturnValidForCorrectInvoice() {
        //Arrange
        InvoiceExtractionResult invoice = createValidInvoice();

        //Act
        InvoiceValidationResult result = service.validate(invoice);

        //Assert
        assertEquals(ValidationStatus.VALID, result.status());
        assertNotNull(result.invoiceExtractionResult());
        assertTrue(result.errors().isEmpty());
    }

    //vendorName missing test case
    @Test
    void shouldReturnInvalidWhenVendorNameIsMissing() {

        //Arrange
        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                null,
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                invoice.lineItems()
        );

        //Act

        InvoiceValidationResult result = service.validate(invalidInvoice);

        //Assert
        assertEquals(ValidationStatus.INVALID, result.status());
        assertFalse(result.errors().isEmpty());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("MISSING_VENDOR_NAME")));
    }

    //-ve invoice total test case
    @Test
    void shouldReturnInvalidWhenTotalAmountIsNegative() {
        InvoiceExtractionResult invoice =  createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                new BigDecimal("-1180.00"),
                invoice.lineItems()
        );

        //Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        //Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("NEGATIVE_AMOUNT")));
    }

    //Test for invalid currency
    @Test
    void shouldReturnInvalidWhenCurrencyIsInvalid() {

        //Arrange
        InvoiceExtractionResult invoice =  createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                "XYZ",
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                invoice.lineItems()
        );

        //Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        //Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_CURRENCY")));
    }

    //test for due date -> REQUIRES_REVIEW
    @Test
    void shouldReturnRequiresReviewWhenDueDatePrecedesInvoiceDate() {

        //Arrange
        InvoiceExtractionResult invoice =  createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 10),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                invoice.lineItems()
        );

        //Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        //Assert
        assertEquals(ValidationStatus.REQUIRES_REVIEW, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_DATE_RANGE")));
    }

    //TEST FOR SUBTOTAL + TAX MISMATCH -> REQUIRES_REVIEW
    @Test
    void shouldReturnRequiresReviewWhenSubtotalAndTaxMismatch() {

        //Arrange
        InvoiceExtractionResult invoice =  createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                new BigDecimal("1200.00"),
                invoice.lineItems()
        );

        //Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        //Assert
        assertEquals(ValidationStatus.REQUIRES_REVIEW, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("TOTAL_MISMATCH")));
    }

    //Invalid line-item quantity -> INVALID
    @Test
    void shouldReturnInvalidWhenLineItemQuantityIsInvalid() {

        // Arrange
        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceLineItemResult invalidItem = new InvoiceLineItemResult(
                "Software Development",
                BigDecimal.ZERO,
                new BigDecimal("500.00"),
                new BigDecimal("1000.00")
        );

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                List.of(invalidItem)
        );

        // Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_QUANTITY")));
    }

    //Incorrect line-item amount -> REQUIRES_REVIEW
    @Test
    void shouldReturnRequiresReviewWhenLineItemAmountIsIncorrect() {

        // Arrange
        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceLineItemResult incorrectItem = new InvoiceLineItemResult(
                "Software Development",
                new BigDecimal("2"),
                new BigDecimal("500.00"),
                new BigDecimal("900.00")
        );

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                List.of(incorrectItem)
        );

        // Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.REQUIRES_REVIEW, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("LINE_AMOUNT_MISMATCH")));
    }

    //VENDOR WHITESPACE NORMALIZATION
    @Test
    void shouldNormalizeVendorNameWhitespace() {

        // Arrange
        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceExtractionResult unnormalizedInvoice =
                new InvoiceExtractionResult(
                        "   ABC     Technologies   ",
                        invoice.invoiceNumber(),
                        invoice.invoiceDate(),
                        invoice.dueDate(),
                        invoice.currency(),
                        invoice.subtotal(),
                        invoice.taxAmount(),
                        invoice.totalAmount(),
                        invoice.lineItems()
                );

        // Act
        InvoiceValidationResult result =
                service.validate(unnormalizedInvoice);

        // Assert
        assertEquals(ValidationStatus.VALID, result.status());

        assertEquals(
                "ABC Technologies",
                result.invoiceExtractionResult().vendorName()
        );
    }

    //Null extraction result -> Invalid
    @Test
    void shouldReturnInvalidWhenExtractionResultIsNull() {

        // Arrange
        InvoiceExtractionResult invoice = null;

        // Act
        InvoiceValidationResult result = service.validate(invoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertNull(result.invoiceExtractionResult());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("NULL_INVOICE")));
    }

    //null quantity in invoice line item
    @Test
    void shouldReturnInvalidWhenLineItemQuantityIsNull() {

        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceLineItemResult incorrectItem = new InvoiceLineItemResult(
                "Software Development",
                null,
                new BigDecimal("500.00"),
                new BigDecimal("900.00")
        );

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                List.of(incorrectItem)
        );

        // Act
        InvoiceValidationResult result =
                service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_QUANTITY")));

    }

    //Negative quantity
    @Test
    void shouldReturnInvalidWhenLineItemQuantityIsNegative() {

        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceLineItemResult incorrectItem = new InvoiceLineItemResult(
                "Software Development",
                new BigDecimal("-2"),
                new BigDecimal("500.00"),
                new BigDecimal("900.00")
        );

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                List.of(incorrectItem)
        );

        // Act
        InvoiceValidationResult result =
                service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_QUANTITY")));

    }

    //Missing total amount(null)
    @Test
    void shouldReturnInvalidWhenTotalAmountIsNull() {

        InvoiceExtractionResult invoice = createValidInvoice();


        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                null,
                invoice.lineItems()
        );

        // Act
        InvoiceValidationResult result =
                service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("MISSING_TOTAL_AMOUNT")));

    }

    //null line item list
    @Test
    void shouldReturnInvalidWhenLineItemsAreNull() {

        InvoiceExtractionResult invoice = createValidInvoice();


        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                null
        );

        // Act
        InvoiceValidationResult result =
                service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.REQUIRES_REVIEW, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("MISSING_LINE_ITEMS")));

    }

    //Null individual line item
    @Test
    void shouldReturnInvalidWhenIndividualLineItemIsNull() {

        InvoiceExtractionResult invoice = createValidInvoice();


        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                Collections.singletonList(null)
        );

        // Act
        InvoiceValidationResult result =
                service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("NULL_LINE_ITEM")));

    }

    //-ve unit price
    @Test
    void shouldReturnInvalidWhenUnitPriceIsNegative() {

        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceLineItemResult invalidItem = new InvoiceLineItemResult(
                "Software Development",
                new BigDecimal("2"),
                new BigDecimal("-500.00"),
                new BigDecimal("1000.00")
        );

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                List.of(invalidItem)
        );

        // Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("INVALID_UNIT_PRICE")));
    }

    //whitespace only vendor name
    @Test
    void shouldReturnInvalidWhenVendorNameContainsOnlyWhitespace() {

        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceExtractionResult invalidInvoice = new InvoiceExtractionResult(
                "       ",
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                invoice.currency(),
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                invoice.lineItems()
        );

        // Act
        InvoiceValidationResult result = service.validate(invalidInvoice);

        // Assert
        assertEquals(ValidationStatus.INVALID, result.status());

        assertTrue(result.errors().stream()
                .anyMatch(error -> error.code().equals("MISSING_VENDOR_NAME")));
    }

    //currency normalization
    @Test
    void shouldNormalizeCurrencyToUppercase() {

        InvoiceExtractionResult invoice = createValidInvoice();

        InvoiceExtractionResult unnormalizedInvoice = new InvoiceExtractionResult(
                invoice.vendorName(),
                invoice.invoiceNumber(),
                invoice.invoiceDate(),
                invoice.dueDate(),
                "inr",
                invoice.subtotal(),
                invoice.taxAmount(),
                invoice.totalAmount(),
                invoice.lineItems()
        );

        // Act
        InvoiceValidationResult result = service.validate(unnormalizedInvoice);

        // Assert
        assertEquals(ValidationStatus.VALID, result.status());

        assertEquals(
                "INR",
                result.invoiceExtractionResult().currency()
        );

        assertTrue(result.errors().isEmpty());
    }
}
