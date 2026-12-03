package com.olp.service;
import com.olp.dto.PayoutStatementResponse;
import com.olp.dto.StatementCourseLineItemDto;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class PayoutStatementPdfRendererTest {
    private final PayoutStatementPdfRenderer renderer = new PayoutStatementPdfRenderer();
    @Test void rendersMissingOptionalFields() throws Exception {
        try (PDDocument doc = Loader.loadPDF(renderer.renderPdf(new PayoutStatementResponse()))) {
            String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("Original Issue")); assertTrue(text.contains("Not configured")); assertTrue(text.contains("No confirmed sales"));
        }
    }
    @Test void rendersCorrectionAndMultiplePages() throws Exception {
        PayoutStatementResponse s = new PayoutStatementResponse();
        s.setStatementNumber("STMT-1"); s.setVersionNumber(2); s.setStatus("ISSUED"); s.setCurrency("INR"); s.setSupersedesStatementId(1);
        s.setCorrectionReason("Correction with long text " .repeat(12) + "x".repeat(100));
        s.setInstructorName("Test\nUser\tName\r • ₹ 中文"); s.setInstructorEmail("test@example.com");
        s.setMaskedPan("ABCDE****X"); s.setMaskedPayoutAccount("Bank ****1234");
        s.setIssuedAt(LocalDateTime.of(2026,11,2,12,0)); s.setPeriodStart(s.getIssuedAt()); s.setPeriodEnd(s.getIssuedAt().plusDays(1));
        s.setAdjustmentAmount(new BigDecimal("12.50")); s.setNetPayableAmount(new BigDecimal("120.50")); s.setTdsRate(new BigDecimal("0.10"));
        List<StatementCourseLineItemDto> items = new ArrayList<>(); BigDecimal zero = BigDecimal.ZERO;
        for(int i=0;i<80;i++) items.add(new StatementCourseLineItemDto(i,"Course " + i + " with a very long title for the table",1,zero,zero,zero,zero,zero,zero,zero));
        s.setCourseLineItems(items);
        try(PDDocument doc = Loader.loadPDF(renderer.renderPdf(s))) {
            assertTrue(doc.getNumberOfPages()>1); String text = new PDFTextStripper().getText(doc);
            assertTrue(text.contains("STMT-1")); assertTrue(text.contains("Correction Adjustment")); assertTrue(text.contains("120.50")); assertTrue(text.contains("Course 79"));
        }
    }
    @Test void rendersNegativeAndZeroAdjustments() throws Exception {
        PayoutStatementResponse s = new PayoutStatementResponse(); s.setCurrency("INR"); s.setCorrectionReason(" "); s.setCourseLineItems(List.of());
        s.setAdjustmentAmount(new BigDecimal("-5.00"));
        try(PDDocument doc = Loader.loadPDF(renderer.renderPdf(s))) { assertTrue(new PDFTextStripper().getText(doc).contains("Correction Adjustment")); }
        s.setAdjustmentAmount(BigDecimal.ZERO);
        try(PDDocument doc = Loader.loadPDF(renderer.renderPdf(s))) { assertFalse(new PDFTextStripper().getText(doc).contains("Correction Adjustment")); }
    }
}
