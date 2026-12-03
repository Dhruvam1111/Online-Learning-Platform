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

class InstructorMissedTopicsServiceBatch78Test {
    private static Object call(String method,Object... args) { return ReflectionTestUtils.invokeMethod(InstructorMissedTopicsService.class,method,args); }
    @Test void thresholdBoundariesAreValidated() {
        assertEquals(0.0, (Double) call("normalizeThreshold",0.0),0.0001);
        assertEquals(100.0, (Double) call("normalizeThreshold",100.0),0.0001);
        assertThrows(IllegalArgumentException.class, () -> call("normalizeThreshold",-1.0));
        assertThrows(IllegalArgumentException.class, () -> call("normalizeThreshold",101.0));
    }
    @Test void dateParsingCoversBlankAndMalformedDates() {
        assertNull(call("parseDateTime"," ",false));
        assertEquals(LocalDateTime.of(2026,12,1,14,30),call("parseDateTime","2026-12-01T14:30:00",false));
        assertThrows(IllegalArgumentException.class, () -> call("parseDateTime","invalid",true));
    }
    @Test void tagsAreDeduplicatedAndBlankPartsIgnored() {
        assertEquals(List.of(),call("parseTags",(Object)null));
        assertEquals(List.of(),call("parseTags"," "));
        assertEquals(List.of("Java","SQL"),call("parseTags","Java, ; SQL | Java"));
    }
    @Test void assessmentAndSeverityBoundaries() {
        assertEquals("ALL",call("normalizeAssessmentType"," "));
        assertEquals("EXAM",call("normalizeAssessmentType"," exam "));
        assertThrows(IllegalArgumentException.class, () -> call("normalizeAssessmentType","assignment"));
        assertEquals("LOW",call("resolveSeverity",24.99));
        assertEquals("MODERATE",call("resolveSeverity",25.0));
        assertEquals("HIGH",call("resolveSeverity",40.0));
        assertEquals("CRITICAL",call("resolveSeverity",60.0));
    }
}
