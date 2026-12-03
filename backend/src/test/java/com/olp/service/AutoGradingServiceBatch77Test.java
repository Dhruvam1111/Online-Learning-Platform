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

class AutoGradingServiceBatch77Test {
    private final AutoGradingService service = new AutoGradingService();
    private Object call(String method,Object... args) { return ReflectionTestUtils.invokeMethod(service,method,args); }
    @Test void invalidToleranceFallsBackToZero() {
        GradingPolicy policy = new GradingPolicy(false,false,new BigDecimal("-1"));
        assertEquals(BigDecimal.ZERO,call("resolveTolerance",null,policy));
        assertEquals(BigDecimal.ZERO,call("resolveTolerance",new BigDecimal("-2"),policy));
        assertEquals(new BigDecimal("0.25"),call("resolveTolerance",new BigDecimal("0.25"),policy));
    }
    @Test void negativeMarksRequirePositivePenaltyAndEnabledPolicy() {
        GradingPolicy policy = GradingPolicy.withNegativeMarking(true);
        assertEquals(new BigDecimal("0.00"),call("resolveFailureMarks",null,policy));
        assertEquals(new BigDecimal("0.00"),call("resolveFailureMarks",new BigDecimal("-1"),policy));
        assertEquals(new BigDecimal("-1.25"),call("resolveFailureMarks",new BigDecimal("1.25"),policy));
    }
    @Test void stringSetSkipsNullAndBlankJsonElements() {
        assertEquals(Set.of("A","B"),call("parseNormalizedStringSet","[\"A\",null,\"  \" ,\"B\"]"));
        assertEquals(Set.of("A","B"),call("parseNormalizedStringSet","A, , B"));
    }
    @Test void booleanAliasesAreNormalized() {
        for(String input: List.of("true","t","1","yes")) assertEquals("TRUE",call("normalizeBooleanString",input));
        for(String input: List.of("false","f","0","no")) assertEquals("FALSE",call("normalizeBooleanString",input));
        assertNull(call("normalizeBooleanString","unknown"));
        assertNull(call("normalizeBooleanString",(Object)null));
    }
    @Test void serializationFailureUsesStringRepresentation() {
        Object selfReferencing = new Object() { public Object getSelf(){ return this; } public String toString(){return "fallback";} };
        assertEquals("fallback",call("toJson",selfReferencing));
    }
}
