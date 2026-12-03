package com.olp.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.olp.dto.PaymentSimulationDtos.SavedMethodRequest;
import com.olp.dto.PaymentTransactionResponse;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SimulatedPaymentMethodsBatch40Test {
    private static final String TOKEN = "simtok_" + "a".repeat(32);
    private final WebhookEventRepository events = mock(WebhookEventRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final WalletRepository locks = mock(WalletRepository.class);
    private final PaymentService settlement = mock(PaymentService.class);
    private final SimulatedPaymentMethods service = new SimulatedPaymentMethods(events,payments,locks,settlement);
    private User user(int id) { User u = new User("Learner","learner@example.test","hash","student","active"); u.setId(id); return u; }
    private WebhookEvent record(String method,int owner,String expiry) throws Exception {
        Map<String,Object> data = new HashMap<>(); data.put("token",TOKEN); data.put("owner",owner); data.put("method",method);
        if(expiry != null) data.put("expiresAt",expiry);
        return new WebhookEvent(TOKEN,"method.created",new ObjectMapper().writeValueAsString(data));
    }
    private String future() { return Instant.now().plusSeconds(3600).toString(); }
    @Test void rejectsUnsupportedMethodAndMissingConsent() {
        User u = user(1);
        assertThrows(IllegalArgumentException.class, () -> service.create(u,(SavedMethodRequest)null));
        assertThrows(IllegalArgumentException.class, () -> service.create(u,"card",false));
        assertThrows(IllegalArgumentException.class, () -> service.create(u,null,true));
        assertThrows(IllegalArgumentException.class, () -> service.create(u,"invalid",true));
        assertThrows(AccessDeniedException.class, () -> service.create(null,"card",true));
        verifyNoInteractions(events);
    }
    @Test void explicitCardDetailsAndGatewayTokenArePreserved() {
        PaymentGateway gateway = mock(PaymentGateway.class); when(gateway.createMethodToken("card")).thenReturn(TOKEN);
        ReflectionTestUtils.setField(service,"gateway",gateway);
        var data = service.create(user(1),new SavedMethodRequest("card",true,"Mastercard"," 1234 ","01","30","Test User",null,null,null,"My Card"));
        assertEquals(TOKEN,data.get("token")); assertEquals("1234",data.get("last4")); assertEquals("Mastercard",data.get("cardBrand"));
        assertEquals("01/30",data.get("expiry")); assertEquals("Test User",data.get("cardholderName")); assertEquals("My Card",data.get("displayName"));
        verify(events).save(any(WebhookEvent.class));
    }
    @Test void fallbackNamesAndExplicitNonCardDetails() {
        User u = user(1); u.setName(null);
        assertEquals("Student Learner",service.create(u,"card",true).get("cardholderName"));
        assertEquals("learner@okhdfcbank",service.create(u,"upi",true).get("upiId"));
        u.setEmail(null);
        assertTrue(service.create(u,"upi",true).get("upiId").toString().startsWith("student"));
        var upi = service.create(u,new SavedMethodRequest("upi",true,null,null,null,null,null,"test@upi",null,null,null));
        assertEquals("test@upi",upi.get("upiId"));
        var bank = service.create(u,new SavedMethodRequest("netbanking",true,null,null,null,null,null,null,"Demo Bank",null,null));
        assertEquals("Demo Bank",bank.get("bankName"));
        var wallet = service.create(u,new SavedMethodRequest("wallet",true,null,null,null,null,null,null,null,"Demo Wallet",null));
        assertEquals("Demo Wallet",wallet.get("walletProvider"));
    }
    @Test void listFiltersExpiredForeignAndMissingExpiryRecords() throws Exception {
        when(events.findByEventType("method.created")).thenReturn(List.of(record("wallet",1,future()),record("card",2,future()),record("card",1,Instant.now().minusSeconds(3600).toString()),record("upi",1,null)));
        var result = service.list(user(1)); assertEquals(1,result.size()); assertEquals("OLP Learner Wallet",result.get(0).get("walletProvider"));
        when(events.existsByEventId("revoked_"+TOKEN)).thenReturn(true); assertTrue(service.list(user(1)).isEmpty());
    }
    @ParameterizedTest @CsvSource({"card,Card","upi,UPI","netbanking,Net Banking","wallet,Wallet","legacy,legacy"})
    void paysOwnedOrderWithCorrectMethodLabel(String method,String label) throws Exception {
        User u = user(1); Payment p = new Payment(); p.setStudent(u);
        when(payments.findByOrderIdForUpdate("order")).thenReturn(Optional.of(p));
        when(events.findByEventId(TOKEN)).thenReturn(Optional.of(record(method,1,future())));
        PaymentTransactionResponse result = mock(PaymentTransactionResponse.class);
        when(settlement.confirmPayment("order",label)).thenReturn(result);
        assertSame(result,service.pay(u,TOKEN,"order")); verify(settlement).confirmPayment("order",label); verify(locks).lockStudent(1);
    }
    @Test void payRejectsMissingForeignAndRevokedOrders() throws Exception {
        User u = user(1); Payment p = new Payment();
        assertThrows(IllegalArgumentException.class, () -> service.pay(u,TOKEN,"order"));
        when(payments.findByOrderIdForUpdate("order")).thenReturn(Optional.of(p));
        assertThrows(AccessDeniedException.class, () -> service.pay(u,TOKEN,"order"));
        p.setStudent(user(2)); assertThrows(AccessDeniedException.class, () -> service.pay(u,TOKEN,"order"));
        p.setStudent(u); when(events.findByEventId(TOKEN)).thenReturn(Optional.of(record("card",1,future())));
        when(events.existsByEventId("revoked_"+TOKEN)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.pay(u,TOKEN,"order")); verifyNoInteractions(settlement);
    }
    @Test void revokeChecksTokenOwnerAndExpiry() throws Exception {
        User u = user(1);
        assertThrows(IllegalArgumentException.class, () -> service.revoke(u,null));
        assertThrows(IllegalArgumentException.class, () -> service.revoke(u,"invalid"));
        assertThrows(IllegalArgumentException.class, () -> service.revoke(u,TOKEN));
        when(events.findByEventId(TOKEN)).thenReturn(Optional.of(record("card",2,future())));
        assertThrows(AccessDeniedException.class, () -> service.revoke(u,TOKEN));
        when(events.findByEventId(TOKEN)).thenReturn(Optional.of(record("card",1,Instant.now().minusSeconds(60).toString())));
        assertThrows(IllegalArgumentException.class, () -> service.revoke(u,TOKEN));
        when(events.findByEventId(TOKEN)).thenReturn(Optional.of(record("card",1,future())));
        service.revoke(u,TOKEN); when(events.existsByEventId("revoked_"+TOKEN)).thenReturn(true); service.revoke(u,TOKEN);
        verify(events).save(any(WebhookEvent.class));
    }
}
