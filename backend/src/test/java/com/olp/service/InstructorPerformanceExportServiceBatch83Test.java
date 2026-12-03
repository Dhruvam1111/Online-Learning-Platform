package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorPerformanceExportServiceBatch83Test {

    @Test void missingOrBlankFormatsDefaultToCsv() {
        for(String v: Arrays.asList(null,"  ")) assertEquals("CSV",ReflectionTestUtils.<String>invokeMethod(InstructorPerformanceExportService.class,"normalizeFormat",(Object)v));
    }
    @Test void missingOrBlankAssessmentTypeMeansAll() {
        for(String v: Arrays.asList(null,"  ")) assertEquals("ALL",ReflectionTestUtils.<String>invokeMethod(InstructorPerformanceExportService.class,"normalizeAssessmentType",(Object)v));
    }
    @Test void whitespaceDateIsUnbounded() {
        assertNull(ReflectionTestUtils.invokeMethod(InstructorPerformanceExportService.class,"parseDateTime","  ",true));
    }
}
