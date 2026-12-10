package com.smartdocs.backend.service;

import com.smartdocs.backend.dtos.extraction.InvoiceExtractionResult;
import com.smartdocs.backend.repositories.InvoiceRepository;
import org.springframework.stereotype.Service;


@Service
public class DuplicateDetectionService {

    private final InvoiceRepository invoiceRepository;

    public DuplicateDetectionService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    public boolean isDuplicate(InvoiceExtractionResult extractionResult) {
        if (extractionResult == null) {
            throw new IllegalArgumentException("Extraction result cannot be null");
        }

        String vendorName = extractionResult.vendorName();
        String invoiceNumber = extractionResult.invoiceNumber();

        if (vendorName == null || vendorName.isBlank()
        ||invoiceNumber == null || invoiceNumber.isBlank()) {
            throw new IllegalArgumentException("Vendor name and invoice number are required for duplicate detection.");
        }

        return invoiceRepository.existsByVendorNameAndInvoiceNumber(
                vendorName.trim(), invoiceNumber.trim()
        );
    }
}
