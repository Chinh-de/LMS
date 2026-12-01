package com.lms.shared.infrastructure.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.text.Normalizer;

/** Chữ tiếng Việt trong PDF, dùng chung cho chứng chỉ và báo cáo. */
public final class PdfText {

    // Font đi kèm PDFBox, có đủ dấu tiếng Việt
    private static final String FONT = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";

    private PdfText() {
    }

    public static PDFont vietnameseFont(PDDocument document) throws IOException {
        try (var file = PDDocument.class.getResourceAsStream(FONT)) {
            return PDType0Font.load(document, file);
        }
    }

    /** Thay ký tự font không vẽ được bằng "?" để một cái tên lạ không làm hỏng cả file. */
    public static String printable(PDFont font, String text) throws IOException {
        var result = new StringBuilder();
        for (int codePoint : Normalizer.normalize(text, Normalizer.Form.NFC).codePoints().toArray()) {
            var character = Character.toString(codePoint);
            if (Character.isWhitespace(codePoint)) {
                result.append(' ');
                continue;
            }
            try {
                font.encode(character);
                result.append(character);
            } catch (IllegalArgumentException unsupported) {
                result.append('?');
            }
        }
        return result.toString();
    }
}
