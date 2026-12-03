package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PerformanceReportRendererBatch109Test {

    @Test void tinyColumnTruncatesWithoutEllipsis(){assertEquals("ab",ReflectionTestUtils.invokeMethod(PerformanceReportRenderer.class,"truncate","abcdef",2));assertEquals("abc",ReflectionTestUtils.invokeMethod(PerformanceReportRenderer.class,"truncate","abcdef",3));assertEquals("a...",ReflectionTestUtils.invokeMethod(PerformanceReportRenderer.class,"truncate","abcdef",4));}
    @Test void carriageReturnCsvFieldIsQuoted(){assertEquals("\"a\rb\"",ReflectionTestUtils.invokeMethod(PerformanceReportRenderer.class,"escapeCsv","a\rb"));}
    @Test void pdfTextRemovesUnsupportedGlyphs(){assertEquals("A B INR 2",ReflectionTestUtils.invokeMethod(PerformanceReportRenderer.class,"safeText","AéB ₹2"));}

}
