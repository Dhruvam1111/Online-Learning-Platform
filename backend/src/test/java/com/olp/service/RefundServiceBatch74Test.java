package com.olp.service;


import com.olp.dto.RefundRequest;
import com.olp.dto.RefundResponse;
import com.olp.entity.Course;
import com.olp.entity.Payment;
import com.olp.entity.Refund;
import com.olp.entity.User;
import com.olp.exception.ResourceNotFoundException;
import com.olp.repository.EnrollmentRepository;
import com.olp.repository.PaymentRepository;
import com.olp.repository.RefundRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefundServiceBatch74Test {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private PaymentGateway gateway;
    @Mock
    private EmailService emailService;
    @Mock
    private WalletService walletService;
    @Mock
    private PaymentAuditService audit;

    private RefundService refundService;

    @BeforeEach
    void setUp() {
        refundService = new RefundService(
                paymentRepository, refundRepository, enrollmentRepository, gateway, emailService, walletService);
        ReflectionTestUtils.setField(refundService, "audit", audit);
    }

    private User user(Integer id, String role) {
        User u = new User("User-" + id, "u" + id + "@olp.test", "hash", role);
        u.setId(id);
        return u;
    }

    private Payment successfulPayment(User owner, LocalDateTime createdAt) {
        Course c = new Course();
        c.setId(50);
        c.setTitle("Spring Boot Mastery");
        Payment p = new Payment();
        p.setId(9);
        p.setStudent(owner);
        p.setCourse(c);
        p.setOrderId("ORD-9");
        p.setPaymentId("PAY-9");
        p.setAmount(new BigDecimal("300.00"));
        p.setWalletAmountUsed(new BigDecimal("200.00"));
        p.setStatus("success");
        p.setRefundStatus("none");
        p.setCreatedAt(createdAt);
        return p;
    }
@Test void approvedExceptionRequiresAdministrator() {
    assertThrows(AccessDeniedException.class,()->refundService.processApprovedException(null,new RefundRequest("PAY-9",null,"reason")));
    assertThrows(AccessDeniedException.class,()->refundService.processApprovedException(user(10,"student"),new RefundRequest("PAY-9",null,"reason")));
    verifyNoInteractions(paymentRepository,gateway);
}
@Test void adminRefundPageMapsProcessedAndPendingRows() {
    User owner=user(10,"student"); Payment p=successfulPayment(owner,LocalDateTime.now().minusDays(1));
    Refund processed=new Refund(p,"RFD-1",BigDecimal.TEN,"processed","reason");
    Refund pending=new Refund(p,"RFD-2",BigDecimal.ONE,"pending","reason");
    PageRequest page=PageRequest.of(0,10);
    when(refundRepository.findAllByOrderByCreatedAtDescIdDesc(page)).thenReturn(new PageImpl<>(List.of(processed,pending),page,2));
    var result=refundService.refundsPage(user(99,"admin"),0,10);
    assertEquals(2L,result.get("totalElements"));
    List<?> rows=(List<?>)result.get("content");assertEquals(2,rows.size());
    assertTrue(((RefundResponse)rows.get(0)).isEnrollmentRevoked());assertFalse(((RefundResponse)rows.get(1)).isEnrollmentRevoked());
}
@Test void pageRejectsOutOfRangeValues() {
    User admin=user(99,"admin");
    assertThrows(IllegalArgumentException.class,()->refundService.refundsPage(admin,1000001,10));
    assertThrows(IllegalArgumentException.class,()->refundService.refundsPage(admin,0,0));
    assertThrows(IllegalArgumentException.class,()->refundService.refundsPage(admin,0,201));
    verifyNoInteractions(refundRepository);
}
}
