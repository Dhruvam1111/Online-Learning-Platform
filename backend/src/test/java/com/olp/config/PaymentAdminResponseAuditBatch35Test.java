package com.olp.config;

import com.olp.service.PaymentAuditService;
import org.junit.jupiter.api.*;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentAdminResponseAuditBatch35Test {
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final PaymentAdminResponseAudit advice = new PaymentAdminResponseAudit(audit);
    private final MockHttpServletRequest servlet = new MockHttpServletRequest();
    @BeforeEach void setup() { RequestContextHolder.resetRequestAttributes(); }
    @AfterEach void cleanup() { RequestContextHolder.resetRequestAttributes(); }
    private Object write(Object body) {
        return advice.beforeBodyWrite(body,mock(MethodParameter.class),MediaType.APPLICATION_JSON,MappingJackson2HttpMessageConverter.class,mock(ServerHttpRequest.class),mock(ServerHttpResponse.class));
    }
    private void bind(boolean audited) {
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servlet));
        if (audited) { servlet.setAttribute("paymentAuditId","audit-1"); servlet.setAttribute("paymentAuditActor",9); }
    }
    private void verifySubject(Map<String,?> subject) {
        verify(audit).record("audit-1-subject","admin.payment.subject",Map.of("requestEventId","audit-1","actorId",9,"subject",subject));
    }
    @Test void supportsJsonConverter() { assertTrue(advice.supports(mock(MethodParameter.class),MappingJackson2HttpMessageConverter.class)); }
    @Test void absentRequestContextIgnored() { Object body = new Object(); assertSame(body,write(body)); verifyNoInteractions(audit); }
    @Test void absentAuditIdIgnored() { bind(false); Object body = new Object(); assertSame(body,write(body)); verifyNoInteractions(audit); }
    @Test void mapOnlyRecordsAllowedSafeIdentifiers() {
        bind(true);
        Map<String,Object> body = Map.of("id",12,"orderId","o-1","reference","x".repeat(129),"utrNumber","x".repeat(128),"paymentId",true,"secret","never record");
        assertSame(body,write(body)); verifySubject(Map.of("id",12,"orderId","o-1","utrNumber","x".repeat(128)));
    }
    @Test void beanIdentifiersRecorded() { bind(true); Subject bean = new Subject(); assertSame(bean,write(bean)); verifySubject(Map.of("id",17,"reference","ref")); }
    @Test void nullBodyRecordsEmptySubject() { bind(true); assertNull(write(null)); verifySubject(Map.of()); }
    public static class Subject { public int getId(){return 17;} public String getReference(){return "ref";} public String getSecret(){return "hidden";} }
}
