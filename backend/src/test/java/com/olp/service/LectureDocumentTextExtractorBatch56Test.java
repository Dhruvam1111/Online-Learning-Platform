package com.olp.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LectureDocumentTextExtractorBatch56Test {
    private final LectureDocumentTextExtractor extractor = new LectureDocumentTextExtractor();
    @TempDir Path temp;

    private byte[] pdf() throws Exception {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(40, 700);
                content.showText("Lecture notes");
                content.endText();
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }
    @Test void extractsPdfFromMultipartBytes() throws Exception {
        var file = new MockMultipartFile("file", "lecture.pdf", "application/pdf", pdf());
        var result = extractor.extract(file, null);
        assertEquals("COMPLETED", result.status());
        assertEquals(1, result.pageCount());
        assertEquals("Lecture notes", result.text());
    }
    @Test void extractsPdfFromSavedFileByExtension() throws Exception {
        Path path = temp.resolve("lecture.pdf");
        Files.write(path, pdf());
        var result = extractor.extract(null, path.toFile());
        assertEquals("COMPLETED", result.status());
        assertEquals(1, result.pageCount());
        assertEquals("Lecture notes", result.text());
    }
    @Test void missingSavedFileWithoutMultipartFails() {
        var result = extractor.extract(null, temp.resolve("missing.txt").toFile());
        assertEquals("FAILED", result.status());
        assertEquals(0, result.pageCount());
        assertTrue(result.text().contains("Saved file does not exist"));
    }
    @Test void fallsBackToMultipartWhenSavedFileIsMissing() {
        var file = new MockMultipartFile("file", "notes.markdown", null,
                "  Markdown notes  ".getBytes(StandardCharsets.UTF_8));
        var result = extractor.extract(file, temp.resolve("missing.markdown").toFile());
        assertEquals("COMPLETED", result.status());
        assertEquals("Markdown notes", result.text());
    }
    @Test void extractsTexAndTextContentType() {
        for (String name : new String[]{"notes.tex", "notes.unknown"}) {
            var file = new MockMultipartFile("file", name, "text/plain",
                    "  Notes  ".getBytes(StandardCharsets.UTF_8));
            assertEquals("Notes", extractor.extract(file, null).text());
        }
    }
    @Test void missingMultipartFilenameUsesSavedFileName() throws Exception {
        Path path = temp.resolve("notes.txt");
        Files.writeString(path, "Saved notes");
        MultipartFile file = mock(MultipartFile.class);
        var result = extractor.extract(file, path.toFile());
        assertEquals("COMPLETED", result.status());
        assertEquals("Saved notes", result.text());
        verify(file, never()).getBytes();
    }
}
