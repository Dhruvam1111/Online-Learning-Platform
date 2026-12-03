package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class RefundServiceBatch206Test {

    @Test void foreignCurrencyRefundRecordsSettlementAndAdjustsRoyalties(){
        var payments=mock(PaymentRepository.class);var refunds=mock(RefundRepository.class);var enrollment=mock(EnrollmentRepository.class);var gateway=mock(PaymentGateway.class);var audit=mock(PaymentAuditService.class);var settlement=mock(PaymentSettlementService.class);var royalties=mock(RoyaltyRefundService.class);
        var service=new RefundService(payments,refunds,enrollment,gateway);org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);org.springframework.test.util.ReflectionTestUtils.setField(service,"settlement",settlement);org.springframework.test.util.ReflectionTestUtils.setField(service,"royalties",royalties);
        User u=new User();u.setId(206);u.setRole("student");Course c=new Course();c.setId(207);c.setTitle("Networks");var amt=new java.math.BigDecimal("100.00");var provider=new java.math.BigDecimal("1.25");Payment p=new Payment("ord206",u,c,amt,"INR");p.setId(208);p.setPaymentId("pay206");p.setStatus("success");p.setCreatedAt(LocalDateTime.now());when(payments.findByPaymentIdForUpdate("pay206")).thenReturn(Optional.of(p));when(settlement.refundProviderAmount(p,amt)).thenReturn(provider);when(settlement.forOrder(p)).thenReturn(Map.of("providerCurrency","USD"));when(gateway.executeRefund("pay206",provider,"USD","Requested refund")).thenReturn("rfd206");Map<String,Object> record=Map.of("refundId","rfd206");when(settlement.refundRecord(p,"rfd206",amt)).thenReturn(record);when(enrollment.existsByStudentIdAndCourseId(206,207)).thenReturn(true);
        var response=service.processRefund(u,new RefundRequest("pay206",amt,"Requested refund"));assertEquals("rfd206",response.getRefundId());assertTrue(response.isEnrollmentRevoked());assertEquals("refunded",p.getRefundStatus());verify(audit).record("gateway-refund-rfd206","gateway.refund",record);verify(royalties).adjust(p,amt,"rfd206");verify(enrollment).deleteByStudentIdAndCourseId(206,207);verify(refunds).save(any(Refund.class));
    }

}
