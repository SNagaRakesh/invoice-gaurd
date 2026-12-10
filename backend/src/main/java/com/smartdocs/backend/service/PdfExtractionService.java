package com.smartdocs.backend.service;

import com.smartdocs.backend.exception.InvalidPdfException;
import com.smartdocs.backend.exception.PdfExtractionException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;

@Service
public class PdfExtractionService {
    public String extractText(byte[] pdfContent) throws IOException {

        PDDocument document;

        try {
            document = Loader.loadPDF(pdfContent);
        } catch (InvalidPasswordException e) {
            throw new InvalidPdfException("Password-Protected PDFs are not supported");
        } catch (Exception e) {
            throw new InvalidPdfException("The uploaded PDFs are not a valid or readable PDF");
        }
        try (document) {
            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(document);
        } catch (Exception e) {
            throw new PdfExtractionException("Failed to extract text from the PDF");
        }
    }
}
