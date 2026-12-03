package com.olp.controller;
import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.service.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentEvidenceControllerBatch33Test {
    final PaymentEvidenceService service = mock(PaymentEvidenceService.class);
    final User user = mock(User.class);
    final PaymentEvidenceController controller = new PaymentEvidenceController(service);

    @Test void acceptPolicy() {
        assertEquals(Map.of("accepted",true),controller.accept(user,"o1",new PolicyAcceptanceRequest("v1")));
        verify(service).accept(user,"o1","v1");
    }
    @Test void rejectMissingPolicyBody() {
        assertThrows(IllegalArgumentException.class,()->controller.accept(user,"o1",null));
        verifyNoInteractions(service);
    }
    @Test void fetchEvidence() {
        Map<String,Object> expected = Map.of("orderId","o1");
        when(service.evidence(user,"o1")).thenReturn(expected);
        assertSame(expected,controller.evidence(user,"o1"));
    }

}
