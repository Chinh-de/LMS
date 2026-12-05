package com.lms.infrastructure.document.media;

import com.lms.application.port.media.DocumentTextExtractor;
import com.lms.kernel.DomainException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.nio.file.Path;

public class PdfBoxTextExtractor implements DocumentTextExtractor {

    @Override
    public String extractText(Path file) {
        try (var document = Loader.loadPDF(file.toFile())) {
            return new PDFTextStripper().getText(document);
        } catch (IOException broken) {
            throw new DomainException("document_unreadable", "Không đọc được file tài liệu");
        }
    }
}
