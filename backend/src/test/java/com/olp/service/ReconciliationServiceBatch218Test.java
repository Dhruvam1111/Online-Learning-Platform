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
class ReconciliationServiceBatch218Test {

    final PaymentRepository payments=mock(PaymentRepository.class);final RefundRepository refunds=mock(RefundRepository.class);final PaymentAuditService audit=mock(PaymentAuditService.class);final PaymentGateway gateway=mock(PaymentGateway.class);final ReconciliationService service=new ReconciliationService(payments,refunds,mock(InstructorEarningRepository.class));
    Payment payment(String id,String status){Payment p=new Payment(id,null,null,java.math.BigDecimal.TEN,"INR");p.setStatus(status);p.setPaymentId("pay-"+id);return p;}
    Map<String,Object> capture(String id,String currency,String amount,String providerCurrency,String providerAmount){Map<String,Object> row=new HashMap<>();row.put("orderId",id);row.put("currency",currency);row.put("amount",amount);row.put("providerCurrency",providerCurrency);if(providerAmount!=null)row.put("providerAmount",providerAmount);return row;}
    Map<String,Object> quote(String id){return Map.of("orderId",id,"providerCurrency","USD","providerAmount","1.00");}
    @Test void distinguishesReversedOrdersAndEveryCaptureMismatch(){org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);org.springframework.test.util.ReflectionTestUtils.setField(service,"gateway",gateway);User admin=new User();admin.setRole("admin");when(payments.findAll()).thenReturn(List.of(payment("reversed","failed"),payment("failed","failed"),payment("amount","success"),payment("currency","success"),payment("providerMissing","success"),payment("providerAmount","success"),payment("providerCurrency","success"),payment("good","success")));when(audit.list("order.settlement")).thenReturn(List.of(Map.of("ignored",true),quote("providerMissing"),quote("providerAmount"),quote("providerCurrency"),quote("good")));when(audit.list("gateway.reversal")).thenReturn(List.of(Map.of("orderId","reversed")));when(gateway.captureReports()).thenReturn(List.of(capture("reversed","INR","10","USD","1"),capture("failed","INR","10","USD","1"),capture("amount","INR","9","USD","1"),capture("currency","EUR","10","USD","1"),capture("providerMissing","INR","10","USD",null),capture("providerAmount","INR","10","USD","2"),capture("providerCurrency","INR","10","EUR","1"),capture("good","INR","10","USD","1")));var report=service.generateReconciliationReport(admin);assertEquals("ATTENTION_REQUIRED",report.getStatus());assertEquals(6,report.getUnresolvedDiscrepancies());for(String id:List.of("failed","amount","currency"))assertTrue(report.getDiscrepancyDetails().contains("Gateway capture amount/status/currency mismatch: "+id));for(String id:List.of("providerMissing","providerAmount","providerCurrency"))assertTrue(report.getDiscrepancyDetails().contains("Provider-currency capture mismatch: "+id));}
    @Test void refundWithWrongAmountIsFlagged(){org.springframework.test.util.ReflectionTestUtils.setField(service,"audit",audit);org.springframework.test.util.ReflectionTestUtils.setField(service,"gateway",gateway);User admin=new User();admin.setRole("admin");Payment p=payment("order218","success");Refund r=new Refund(p,"refund218",java.math.BigDecimal.ONE,"processed","reason");when(payments.findAll()).thenReturn(List.of(p));when(refunds.findAll()).thenReturn(List.of(r));when(gateway.captureReports()).thenReturn(List.of(capture("order218","INR","10","USD","1")));when(gateway.refundReports()).thenReturn(List.of(Map.of("refundId","refund218","orderId","order218","amount","2")));var result=service.generateReconciliationReport(admin);assertEquals(List.of("Gateway refund amount/order mismatch: refund218"),result.getDiscrepancyDetails());}

}
