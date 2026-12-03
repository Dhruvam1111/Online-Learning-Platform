package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class PaymentSubscriptionServiceBatch106Test {

    final PaymentAuditService audit=mock(PaymentAuditService.class);
    final SimulatedPaymentMethods methods=mock(SimulatedPaymentMethods.class);
    final PaymentService payments=mock(PaymentService.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final PaymentPolicyService policies=mock(PaymentPolicyService.class);
    final PaymentSubscriptionService service=new PaymentSubscriptionService(audit,mock(WalletRepository.class),methods,payments,courses,policies);
    final User user=new User();
    final String due="2000-01-01T00:00:00Z";
    void setup(String renewal){user.setId(4);user.setRole("student");when(audit.get("sub")).thenReturn(Map.of("id","sub","owner",4,"courseId",8,"nextRenewalAt",renewal,"status","active","token","token"));Course c=new Course();c.setId(8);c.setTitle("Course");c.setStatus(CourseStatus.PUBLISHED);when(courses.findById(8)).thenReturn(Optional.of(c));when(policies.price(c)).thenReturn(BigDecimal.TEN);}
    void notice(String time){String key="notice-sub-"+due;when(audit.exists(key)).thenReturn(true);when(audit.get(key)).thenReturn(Map.of("notifiedAt",time));}
    @Test void futureRenewalCannotBeApproved(){setup("2999-01-01T00:00:00Z");assertThrows(IllegalStateException.class,()->service.approve(user,"sub",true,BigDecimal.TEN,"r1"));verifyNoInteractions(payments,methods);}
    @Test void dueRenewalNeedsNoticeAndFullDay(){setup(due);assertThrows(IllegalStateException.class,()->service.approve(user,"sub",true,BigDecimal.TEN,"r1"));notice(Instant.now().toString());assertThrows(IllegalStateException.class,()->service.approve(user,"sub",true,BigDecimal.TEN,"r2"));verifyNoInteractions(payments,methods);}
    @Test void amountMustMatchQuote(){setup(due);notice("1999-12-29T00:00:00Z");assertThrows(IllegalArgumentException.class,()->service.approve(user,"sub",true,null,"r1"));assertThrows(IllegalArgumentException.class,()->service.approve(user,"sub",true,BigDecimal.ONE,"r2"));verifyNoInteractions(payments,methods);}
    @Test void changedCheckoutPricePreventsDebit(){setup(due);notice("1999-12-29T00:00:00Z");PaymentOrderResponse created=new PaymentOrderResponse();created.setAmount(BigDecimal.ONE);when(payments.createPaymentOrder(eq(user),any(CreatePaymentOrderRequest.class))).thenReturn(created);assertThrows(IllegalStateException.class,()->service.approve(user,"sub",true,BigDecimal.TEN,"r1"));verifyNoInteractions(methods);}
    @Test void approvedRenewalRecordsPaymentAndApproval(){setup(due);notice("1999-12-29T00:00:00Z");PaymentOrderResponse created=new PaymentOrderResponse();created.setAmount(BigDecimal.TEN);created.setOrderId("order");when(payments.createPaymentOrder(eq(user),any(CreatePaymentOrderRequest.class))).thenReturn(created);Map<String,Object> result=service.approve(user,"sub",true,BigDecimal.TEN,"r1");assertEquals("order",result.get("orderId"));assertEquals("sub",result.get("subscriptionId"));assertTrue(Instant.parse(result.get("nextRenewalAt").toString()).isAfter(Instant.now()));verify(methods).pay(user,"token","order");verify(audit).record(eq("approve-sub-r1"),eq("subscription.approval"),eq(result));verify(audit).record(eq("renew-sub-"+due),eq("subscription.renewed"),eq(result));}

}
