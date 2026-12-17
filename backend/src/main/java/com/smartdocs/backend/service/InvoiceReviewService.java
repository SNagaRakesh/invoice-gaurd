package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.dtos.extraction.InvoiceLineItemResult;
import com.smartdocs.backend.dtos.processing.InvoiceProcessingResult;
import com.smartdocs.backend.dtos.review.InvoiceApprovalRequest;
import com.smartdocs.backend.dtos.review.InvoiceReviewResponse;
import com.smartdocs.backend.entities.Invoice;
import com.smartdocs.backend.entities.InvoiceLineItems;
import com.smartdocs.backend.repositories.InvoiceLineItemRepository;
import com.smartdocs.backend.repositories.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;


import java.util.concurrent.ConcurrentHashMap;

@Service
public class InvoiceReviewService {

    private final ConcurrentHashMap<String, InvoiceProcessingResult> pendingInvoices =
            new ConcurrentHashMap<>();

    private final InvoiceRepository invoiceRepository;
    private final InvoiceLineItemRepository invoiceLineItemRepository;
    private final DuplicateDetectionService duplicateDetectionService;

    public InvoiceReviewService(InvoiceRepository invoiceRepository,
                                InvoiceLineItemRepository invoiceLineItemRepository,
                                DuplicateDetectionService duplicateDetectionService) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceLineItemRepository = invoiceLineItemRepository;
        this.duplicateDetectionService = duplicateDetectionService;
    }

    public String store(InvoiceProcessingResult processingResult) {

        String invoiceId = java.util.UUID.randomUUID().toString();

        pendingInvoices.put(invoiceId, processingResult);

        return invoiceId;
    }

    public InvoiceReviewResponse get(String invoiceId) {

        InvoiceProcessingResult result =
                pendingInvoices.get(invoiceId);

        if (result == null) {
            throw new IllegalArgumentException(
                    "Invoice review data not found"
            );
        }

        return new InvoiceReviewResponse(
                invoiceId,
                result.extractedInvoice(),
                result.duplicate(),
                result.validationStatus(),
                result.validationErrors()
        );
    }

    @Transactional
    public Long approve(String invoiceId,
                        InvoiceApprovalRequest request) {

        InvoiceProcessingResult processingResult =
                pendingInvoices.get(invoiceId);

        if (processingResult == null) {
            throw new IllegalArgumentException(
                    "Invoice review data not found"
            );
        }
        InvoiceExtractionResult extractedInvoice = request.invoice();

        if(duplicateDetectionService.isDuplicate(extractedInvoice)) {
            throw new IllegalArgumentException(
                    "Duplicate invoice"
            );
        }

        Invoice invoice = new Invoice();

        invoice.setVendorName(extractedInvoice.vendorName());
        invoice.setInvoiceNumber(extractedInvoice.invoiceNumber());

        invoice.setInvoiceDate(
                extractedInvoice.invoiceDate() == null ? null :
                        extractedInvoice.invoiceDate().atStartOfDay()
        );

        invoice.setDueDate(
                extractedInvoice.dueDate() == null ? null :
                        extractedInvoice.dueDate().atStartOfDay()
        );

        invoice.setSubtotal(extractedInvoice.subtotal());
        invoice.setTaxAmount(extractedInvoice.taxAmount());
        invoice.setTotalAmount(extractedInvoice.totalAmount());
        invoice.setCurrency(extractedInvoice.currency());

        invoice.setExtractionSource("GEMINI");

        Invoice savedInvoice = invoiceRepository.save(invoice);

        if (extractedInvoice.lineItems() != null) {
            for (InvoiceLineItemResult item : extractedInvoice.lineItems()) {

                InvoiceLineItems lineItem = new InvoiceLineItems();

                lineItem.setInvoice(savedInvoice);
                lineItem.setDescription(item.description());
                lineItem.setQuantity(item.quantity());
                lineItem.setUnitPrice(item.unitPrice());
                lineItem.setLineTotal(item.amount());

                invoiceLineItemRepository.save(lineItem);
            }
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        pendingInvoices.remove(invoiceId, processingResult);
                    }
                }
        );

        return savedInvoice.getId();
    }

    public void remove(String invoiceId) {

        InvoiceProcessingResult removed =
                pendingInvoices.remove(invoiceId);

        if (removed == null) {
            throw new IllegalArgumentException(
                    "Invoice review data not found"
            );
        }
    }

    public void reject(String invoiceId) {
        remove(invoiceId);
    }
}
