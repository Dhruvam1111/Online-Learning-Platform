package com.olp.config;

import com.olp.entity.User;
import com.olp.service.PaymentAuditService;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAdminAuditConfigBatch35Test {
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/payments/refunds");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final Object handler = new Object();
    private HandlerInterceptor interceptor;
    @BeforeEach void setup() {
        SecurityContextHolder.clearContext();
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        when(registry.addInterceptor(any(HandlerInterceptor.class))).thenAnswer(i -> new InterceptorRegistration(i.getArgument(0)));
        new PaymentAdminAuditConfig(audit).addInterceptors(registry);
        var capture = ArgumentCaptor.forClass(HandlerInterceptor.class);
        verify(registry).addInterceptor(capture.capture());
        interceptor = capture.getValue();
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(Object principal) { SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(principal, null)); }
    private void loginRole(String role) { User user = mock(User.class); when(user.getRole()).thenReturn(role); when(user.getId()).thenReturn(9); login(user); }
    private void checkIgnored() throws Exception {
        assertTrue(interceptor.preHandle(request,response,handler));
        assertNull(request.getAttribute("paymentAuditId"));
        interceptor.afterCompletion(request,response,handler,null);
        verifyNoInteractions(audit);
    }
    @Test void anonymousIgnored() throws Exception { checkIgnored(); }
    @Test void stringPrincipalIgnored() throws Exception { login("admin"); checkIgnored(); }
    @Test void studentIgnored() throws Exception { loginRole("student"); checkIgnored(); }
    private void checkOutcome(int status, Exception error, String expected) throws Exception {
        loginRole("admin");
        assertTrue(interceptor.preHandle(request,response,handler));
        String id = (String) request.getAttribute("paymentAuditId");
        assertNotNull(id); assertTrue(id.startsWith("admin-action-"));
        assertEquals(9, request.getAttribute("paymentAuditActor"));
        verify(audit).record(eq(id),eq("admin.payment.action"),eq(Map.of("actorId",9,"method","POST","path","/api/payments/refunds","phase","requested")));
        response.setStatus(status);
        interceptor.afterCompletion(request,response,handler,error);
        verify(audit).record(eq(id+"-result"),eq("admin.payment.outcome"),eq(Map.of("requestEventId",id,"actorId",9,"method","POST","path","/api/payments/refunds","httpStatus",status,"outcome",expected)));
    }
    @Test void successfulActionRecorded() throws Exception { checkOutcome(200,null,"succeeded"); }
    @Test void httpFailureRecorded() throws Exception { checkOutcome(400,null,"failed"); }
    @Test void exceptionRecorded() throws Exception { checkOutcome(200,new IllegalStateException(),"failed"); }
}
