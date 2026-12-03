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

class PaymentSubscriptionServiceBatch87Test {

    private final PaymentAuditService audit=mock(PaymentAuditService.class);
    private final WalletRepository locks=mock(WalletRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final PaymentSubscriptionService service=new PaymentSubscriptionService(audit,locks,null,null,courses,null);
    @Test void legacyCreateStillRequiresExplicitConsent() {
        User student=new User(); student.setId(4); student.setRole("student");
        assertThrows(IllegalArgumentException.class, () -> service.create(student,5,"token",false));
        verify(locks).lockStudent(4);
        verifyNoInteractions(audit);
    }
    @Test void renewalCancellationAndNoticeAreReflectedInState() {
        String date="2027-01-01T00:00:00Z";
        Map<String,Object> original=Map.of("id","sub1","owner",4,"status","active","nextRenewalAt","2026-12-01T00:00:00Z");
        Map<String,Object> notice=Map.of("message","Review renewal");
        when(audit.get("sub1")).thenReturn(original);
        when(audit.list("subscription.renewed")).thenReturn(List.of(Map.of("subscriptionId","other","nextRenewalAt","unused"),Map.of("subscriptionId","sub1","nextRenewalAt",date)));
        when(audit.exists("cancel-sub1")).thenReturn(true);
        when(audit.exists("notice-sub1-"+date)).thenReturn(true);
        when(audit.get("notice-sub1-"+date)).thenReturn(notice);
        Map<String,Object> state=ReflectionTestUtils.invokeMethod(service,"state","sub1");
        assertEquals(date,state.get("nextRenewalAt"));
        assertEquals("cancelled",state.get("status"));
        assertEquals(notice,state.get("notice"));
        assertEquals("active",original.get("status"));
    }
    @Test void futureRenewalDoesNotProduceEarlyNotice() {
        Map<String,Object> original=Map.of("id","sub2","owner",4,"status","active","nextRenewalAt",Instant.now().plusSeconds(7*86400).toString());
        when(audit.list("subscription.created")).thenReturn(List.of(original));
        when(audit.get("sub2")).thenReturn(original);
        when(audit.list("subscription.renewed")).thenReturn(List.of());
        service.prepareNotices();
        verify(audit,never()).record(anyString(),anyString(),anyMap());
    }

}
