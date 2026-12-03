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

class PerformanceExportWorkerBatch84Test {

    @Test void nonpositiveMaxMarksUseFallback() {
        assertEquals(Double.valueOf(40), ReflectionTestUtils.<Double>invokeMethod(PerformanceExportWorker.class,"positiveOrDefault",BigDecimal.ZERO,40.0));
        assertEquals(Double.valueOf(40), ReflectionTestUtils.<Double>invokeMethod(PerformanceExportWorker.class,"positiveOrDefault",null,40.0));
    }
    private Object accumulator() throws Exception {
        Class<?> c=Class.forName("com.olp.service.PerformanceExportWorker$AssessmentAccumulator");
        var constructor=c.getDeclaredConstructor(String.class,Integer.class,String.class,double.class);
        constructor.setAccessible(true);
        return constructor.newInstance("QUIZ",1,"Quiz",100.0);
    }
    @Test void emptyAssessmentSummaryUsesZeroStatistics() throws Exception {
        PerformanceReportRenderer.AssessmentSummaryRow row=ReflectionTestUtils.invokeMethod(accumulator(),"toRow");
        assertEquals(0,row.getAttemptCount());
        assertEquals(0.0,row.getAverageMarks());
        assertEquals(0.0,row.getHighestMarks());
        assertEquals(0.0,row.getLowestMarks());
        assertEquals(0.0,row.getPassRatePercentage());
    }
    @Test void accumulatorKeepsMinimumWhenLaterMarkIsHigher() throws Exception {
        Object a=accumulator();
        ReflectionTestUtils.invokeMethod(a,"record",20.0,false);
        ReflectionTestUtils.invokeMethod(a,"record",80.0,true);
        PerformanceReportRenderer.AssessmentSummaryRow row=ReflectionTestUtils.invokeMethod(a,"toRow");
        assertEquals(20.0,row.getLowestMarks());
        assertEquals(80.0,row.getHighestMarks());
        assertEquals(50.0,row.getAverageMarks());
        assertEquals(50.0,row.getPassRatePercentage());
    }
}
