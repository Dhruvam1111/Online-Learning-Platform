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

class InstructorPayoutStatementServiceBatch78Test {
    private final InstructorPayoutStatementService service = new InstructorPayoutStatementService(null,null,null,null,null,null,null,null,null,null,null);
    private Object call(String method,Object... args) { return ReflectionTestUtils.invokeMethod(service,method,args); }
    @Test void customDateWindowAcceptsIsoTimestamps() {
        assertEquals(LocalDateTime.of(2026,12,1,10,30),call("parseStart","2026-12-01T10:30:00"));
        assertEquals(LocalDateTime.of(2026,12,2,12,0),call("parseEnd","2026-12-02T12:00:00"));
        assertThrows(IllegalArgumentException.class, () -> call("parseStart","bad-date"));
        assertThrows(IllegalArgumentException.class, () -> call("parseEnd","bad-date"));
    }
    @Test void blankAndMalformedLineItemsBecomeEmpty() {
        assertEquals(List.of(),call("deserializeLineItems",(Object)null));
        assertEquals(List.of(),call("deserializeLineItems"," "));
        assertEquals(List.of(),call("deserializeLineItems","not-json"));
    }
    @Test void malformedRateUsesFallback() {
        BigDecimal fallback = new BigDecimal("0.18");
        assertEquals(fallback,ReflectionTestUtils.invokeMethod(InstructorPayoutStatementService.class,"parseRate",null,fallback));
        assertEquals(fallback,ReflectionTestUtils.invokeMethod(InstructorPayoutStatementService.class,"parseRate","not-rate",fallback));
    }
    @Test void invalidPeriodTypeAndMissingEndAreRejected() {
        PayoutStatementGenerateRequest req = new PayoutStatementGenerateRequest();
        req.setStartDate("2026-12-01");
        assertThrows(IllegalArgumentException.class, () -> call("resolvePeriodWindow",req));
        req.setEndDate("2026-12-02"); req.setPeriodType("invalid");
        assertThrows(IllegalArgumentException.class, () -> call("resolvePeriodWindow",req));
    }
}
