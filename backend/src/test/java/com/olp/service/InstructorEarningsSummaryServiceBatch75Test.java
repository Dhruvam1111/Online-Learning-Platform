package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorEarningsSummaryServiceBatch75Test {
    private static Object call(String name, Object... args) {
        return ReflectionTestUtils.invokeMethod(InstructorEarningsSummaryService.class, name, args);
    }
    @Test void customPeriodWithExplicitBounds() {
        assertEquals("CUSTOM", call("normalizePeriod", "ALL", "2026-01-01", "2026-01-31"));
        assertEquals("CUSTOM", call("normalizePeriod", " ", "2026-01-01", null));
        assertEquals("30D", call("normalizePeriod", " 30d ", null, "2026-01-31"));
    }
    @Test void missingAndMalformedRatesUseFallback() {
        BigDecimal fallback = new BigDecimal("0.18");
        Map<String,Object> rates = new HashMap<>();
        rates.put("tax", null);
        assertEquals(fallback, call("extractRate", null, "tax", fallback));
        assertEquals(fallback, call("extractRate", rates, "tax", fallback));
        assertEquals(fallback, call("extractRate", Map.of("tax", "invalid"), "tax", fallback));
        assertEquals(new BigDecimal("0.25"), call("extractRate", Map.of("tax", "0.25"), "tax", fallback));
    }
    @Test void nullAmountIsZeroAndDecimalsAreRounded() {
        assertEquals(new BigDecimal("0.00"), call("scale2", (Object) null));
        assertEquals(new BigDecimal("1.24"), call("scale2", new BigDecimal("1.235")));
    }
    @Test void dateParserAcceptsTimestampAndRejectsMalformedInput() {
        assertNull(call("parseDateTime", " ", false));
        assertEquals(LocalDateTime.of(2026,1,2,3,4), call("parseDateTime", "2026-01-02T03:04:00", false));
        assertThrows(IllegalArgumentException.class, () -> call("parseDateTime", "bad-date", false));
    }
    @Test void bucketAndGroupDefaultsAreConsistent() {
        assertEquals("DAY", call("normalizeGroupBy", null, "TODAY"));
        assertEquals("WEEK", call("normalizeGroupBy", " ", "QTD"));
        assertEquals("MONTH", call("normalizeGroupBy", null, "ALL"));
        LocalDate before = LocalDate.now();
        Object bucket = call("formatBucket", null, "DAY");
        assertTrue(before.toString().equals(bucket) || LocalDate.now().toString().equals(bucket));
    }
}
