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

class PaymentSimulationControllerBatch33Test {
    final SimulatedPaymentMethods methods = mock(SimulatedPaymentMethods.class);
    final PaymentEventActions actions = mock(PaymentEventActions.class);
    final PaymentWebhookService webhooks = mock(PaymentWebhookService.class);
    final PaymentWebhookAuthenticator signatures = mock(PaymentWebhookAuthenticator.class);
    final User user = mock(User.class);
    final PaymentSimulationController controller = new PaymentSimulationController(methods,actions,webhooks,signatures);

    @Test void listAndCreate() {
        Map<String,Object> expected = Map.of("token","t1");
        var req = new SavedMethodRequest("card",true);
        when(methods.list(user)).thenReturn(List.of(expected));
        when(methods.create(user,req)).thenReturn(expected);
        assertEquals(List.of(expected),controller.list(user));
        assertSame(expected,controller.create(user,req));
    }
    @Test void revoke() {
        assertEquals(Map.of("status","revoked"),controller.revoke(user,"t1"));
        verify(methods).revoke(user,"t1");
    }
    @Test void payAndRejectMissingBody() {
        var expected = mock(PaymentTransactionResponse.class);
        when(methods.pay(user,"t1","o1")).thenReturn(expected);
        assertSame(expected,controller.pay(user,"t1",new TokenPaymentRequest("o1")));
        assertThrows(IllegalArgumentException.class,()->controller.pay(user,"t1",null));
        verify(methods,times(1)).pay(any(),anyString(),anyString());
    }
    @Test void refund() {
        var req = mock(RefundRequest.class);
        Map<String,Object> expected = Map.of("accepted",true);
        when(actions.requestRefund(user,req)).thenReturn(expected);
        assertSame(expected,controller.refund(user,req));
    }
    @Test void acceptsValidAndRejectsInvalidEvent() {
        when(signatures.sign("payload")).thenReturn("signature");
        when(webhooks.processWebhook("payload","signature")).thenReturn(true,false);
        assertEquals(Map.of("accepted",true),controller.event("payload"));
        assertThrows(IllegalArgumentException.class,()->controller.event("payload"));
    }

}
