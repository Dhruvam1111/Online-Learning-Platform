package com.olp.service;

import com.olp.dto.PayoutStatementResponse;
import com.olp.dto.StatementCourseLineItemDto;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PayoutStatementPdfRendererBatch264Test {
    @Test void rendersCorrectedStatementAndCourseBreakdown() throws Exception {
        var statement = new PayoutStatementResponse();
        statement.setStatementNumber("PAYOUT-TEST-264");
        statement.setVersionNumber(2);
        statement.setStatus("ISSUED");
        statement.setSupersedesStatementId(42);
        statement.setCorrectionReason("Refund adjustment");
        statement.setCurrency("INR");
        statement.setAdjustmentAmount(new BigDecimal("-12.50"));
        statement.setNetPayableAmount(new BigDecimal("123.45"));
        var item = new StatementCourseLineItemDto();
        item.setCourseTitle("Java Testing");
        item.setTransactionCount(2);
        item.setNetPayable(new BigDecimal("123.45"));
        statement.setCourseLineItems(List.of(item));
        byte[] pdf = new PayoutStatementPdfRenderer().renderPdf(statement);
        try (var document = Loader.loadPDF(pdf)) {
            assertTrue(document.getNumberOfPages() > 0);
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("PAYOUT-TEST-264"));
            assertTrue(text.contains("Refund adjustment"));
            assertTrue(text.contains("Java Testing"));
            assertTrue(text.contains("123.45"));
        }
    }
}
