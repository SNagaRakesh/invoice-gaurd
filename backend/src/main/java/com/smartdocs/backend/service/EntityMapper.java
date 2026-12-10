package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.InvoiceLineItemRequest;
import com.smartdocs.backend.dtos.InvoiceLineItemResponse;
import com.smartdocs.backend.dtos.InvoiceRequest;
import com.smartdocs.backend.dtos.InvoiceResponse;
import com.smartdocs.backend.entities.Invoice;
import com.smartdocs.backend.entities.InvoiceLineItems;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EntityMapper {

    public Invoice toEntity(InvoiceRequest request) {

        if (request == null) {
            return null;
        }

        Invoice invoice = new Invoice();

        invoice.setVendorName(request.vendorName());
        invoice.setInvoiceNumber(request.invoiceNumber());
        invoice.setInvoiceDate(request.invoiceDate());
        invoice.setDueDate(request.dueDate());
        invoice.setSubTotal(request.subtotal());
        invoice.setTaxAmount(request.taxAmount());
        invoice.setTotalAmount(request.totalAmount());
        invoice.setCurrency(request.currency());

        // Convert and associate line items
        if (request.lineItems() != null) {

            List<InvoiceLineItems> lineItems =
                    request.lineItems()
                            .stream()
                            .map(item -> toEntity(item, invoice))
                            .toList();

        }

        return invoice;
    }

    public InvoiceLineItems toEntity(
            InvoiceLineItemRequest request,
            Invoice invoice) {

        if (request == null) {
            return null;
        }

        InvoiceLineItems item = new InvoiceLineItems();

        item.setDescription(request.description());
        item.setQuantity(request.quantity());
        item.setUnitPrice(request.unitPrice());
        item.setLineTotal(request.lineTotal());

        // Set the parent Invoice reference
        item.setInvoiceId(invoice);

        return item;
    }

    // Convert Invoice Entity to InvoiceResponse DTO
    public InvoiceResponse toResponse(Invoice invoice) {

        if (invoice == null) {
            return null;
        }


        return new InvoiceResponse(
                invoice.getInvoiceNumber(),
                invoice.getVendorName(),
                invoice.getInvoiceNumber(),
                invoice.getInvoiceDate(),
                invoice.getDueDate(),
                invoice.getSubTotal(),
                invoice.getTaxAmount(),
                invoice.getTotalAmount(),
                invoice.getCurrency(),
                invoice.getExtractionSource(),
                invoice.getVerificationStatus(),
                invoice.getOriginalFileName(),
                invoice.getCreatedAt()
        );
    }

    // Convert InvoiceLineItem Entity to Response DTO
    public InvoiceLineItemResponse toResponse(
            InvoiceLineItems item) {

        if (item == null) {
            return null;
        }

        return new InvoiceLineItemResponse(
                item.getId(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal()
        );
    }
}
