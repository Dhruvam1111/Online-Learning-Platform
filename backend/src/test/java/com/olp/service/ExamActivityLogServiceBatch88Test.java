package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamActivityLogServiceBatch88Test {

    private final ExamActivityLogService service=new ExamActivityLogService(null,null,null,null,null);
    @Test void malformedOptionsAreReturnedUnchanged() {
        assertEquals("not-json",ReflectionTestUtils.<String>invokeMethod(service,"applyOptionPermutation","not-json",List.of(0)));
    }
    @Test void absentPermutationKeepsOriginalOptions() {
        assertNull(ReflectionTestUtils.invokeMethod(service,"applyOptionPermutation",null,List.of(0)));
        assertEquals("[]",ReflectionTestUtils.<String>invokeMethod(service,"applyOptionPermutation","[]",null));
        assertEquals("[]",ReflectionTestUtils.<String>invokeMethod(service,"applyOptionPermutation","[]",List.of()));
    }
    @Test void blankFlagsAreReplacedAndDuplicateFlagsNotAdded() {
        ExamAttempt attempt=new ExamAttempt(); attempt.setMonitoringFlags(" ");
        ReflectionTestUtils.invokeMethod(service,"appendMonitoringFlag",attempt,"TAB_SWITCH");
        assertEquals("TAB_SWITCH",attempt.getMonitoringFlags());
        ReflectionTestUtils.invokeMethod(service,"appendMonitoringFlag",attempt,"TAB_SWITCH");
        assertEquals("TAB_SWITCH",attempt.getMonitoringFlags());
    }

}
