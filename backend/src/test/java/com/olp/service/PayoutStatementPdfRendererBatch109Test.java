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
class PayoutStatementPdfRendererBatch109Test {

    @Test void sanitizeNullAndUnsupportedCharacters(){assertEquals("",ReflectionTestUtils.invokeMethod(PayoutStatementPdfRenderer.class,"sanitize",(String)null));assertEquals("A B * INR ?",ReflectionTestUtils.invokeMethod(PayoutStatementPdfRenderer.class,"sanitize","A\nB\t• ₹é"));}
    @Test void wrapHandlesEmptyAndUnbrokenWords(){assertEquals(List.of(""),ReflectionTestUtils.invokeMethod(PayoutStatementPdfRenderer.class,"wrap","",4));assertEquals(List.of("abcd","efgh","i"),ReflectionTestUtils.invokeMethod(PayoutStatementPdfRenderer.class,"wrap","abcdefghi",4));}

}
