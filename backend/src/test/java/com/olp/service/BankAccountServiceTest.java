package com.olp.service;

import com.olp.dto.BankPayoutRequest;
import com.olp.entity.User;
import com.olp.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class BankAccountServiceTest {
    private PaymentAuditService audit;
    private WalletRepository locks;
    private PaymentGateway gateway;
    private BankAccountService service;
    private User instructor, admin;
    private static final String ID="bank_12345678-1234-1234-1234-123456789abc";
    private final BankPayoutRequest bank=new BankPayoutRequest("123456789012", "HDFC0001234", "HDFC Bank");
    @BeforeEach void setup() {
        audit=mock(PaymentAuditService.class); locks=mock(WalletRepository.class); gateway=mock(PaymentGateway.class);
        service=new BankAccountService(audit,locks,gateway);
        instructor=new User(); instructor.setId(1); instructor.setName("Test Instructor"); instructor.setRole("instructor");
        admin=new User(); admin.setId(2); admin.setRole("admin");
    }
    private Map<String,Object> account(int owner,String id,String status) {
        return Map.of("id",id,"instructorId",owner,"status",status,"providerAccountToken","token");
    }
    private void rows(Map<String,Object> row) { when(audit.list("bank.account")).thenReturn(List.of(row)); }
    @Test void rejectsUnauthorizedUsers() {
        assertThrows(AccessDeniedException.class,()->service.current(null));
        assertThrows(AccessDeniedException.class,()->service.current(admin));
        assertThrows(AccessDeniedException.class,()->service.pending(null));
        assertThrows(AccessDeniedException.class,()->service.pending(instructor));
        verifyNoInteractions(audit);
    }
    @Test void noAccountReturnsNotConfigured() {
        assertEquals("not_configured",service.current(instructor).get("status"));
        assertThrows(IllegalStateException.class,()->service.requireVerified(instructor));
        verify(locks).lockStudent(1);
    }
    @Test void rejectsInvalidSaveRequests() {
        assertThrows(IllegalArgumentException.class,()->service.save(instructor,null,"Test Instructor",true));
        assertThrows(IllegalArgumentException.class,()->service.save(instructor,bank,"Test Instructor",false));
        assertThrows(IllegalArgumentException.class,()->service.save(instructor,bank,null,true));
        assertThrows(IllegalArgumentException.class,()->service.save(instructor,bank,"Other Person",true));
        instructor.setName(null);
        assertThrows(IllegalArgumentException.class,()->service.save(instructor,bank,"Test Instructor",true));
        verifyNoInteractions(gateway,locks);
    }
    @Test void savesMaskedAccountAndReturnsPending() {
        when(gateway.linkBankAccount(bank,"Test Instructor")).thenReturn("provider-token");
        var result=service.save(instructor,bank,"Test Instructor",true);
        assertEquals("pending",result.get("status"));
        assertEquals("Test Instructor",result.get("holderName"));
        assertTrue(result.get("account").toString().endsWith("9012"));
        assertFalse(result.containsKey("providerAccountToken"));
        assertFalse(result.toString().contains("123456789012"));
        verify(locks).lockStudent(1);
        verify(audit).record(eq(result.get("id").toString()),eq("bank.account"),argThat(m->"provider-token".equals(m.get("providerAccountToken"))));
    }
    @Test void latestAccountIsSelectedAndDecisionMerged() {
        when(audit.list("bank.account")).thenReturn(List.of(account(1,"old","pending"),account(1,ID,"pending"),account(3,"other","pending")));
        when(audit.exists("bank-decision-"+ID)).thenReturn(true);
        when(audit.get("bank-decision-"+ID)).thenReturn(Map.of("status","verified"));
        var result=service.current(instructor);
        assertEquals(ID,result.get("id")); assertEquals("verified",result.get("status"));
        assertFalse(result.containsKey("providerAccountToken"));
        assertEquals("token",service.requireVerified(instructor).get("providerAccountToken"));
    }
    @Test void pendingListExcludesVerifiedAndDeduplicatesOwners() {
        when(audit.list("bank.account")).thenReturn(List.of(account(1,"old","pending"),account(1,ID,"pending"),account(3,"other","verified")));
        var pending=service.pending(admin);
        assertEquals(1,pending.size()); assertEquals(ID,pending.get(0).get("id"));
        assertFalse(pending.get(0).containsKey("providerAccountToken"));
    }
    @Test void rejectsInvalidOrStaleDecisions() {
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,null,ID,true,true,"review"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,0,ID,true,true,"review"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,1,null,true,true,"review"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,1,"bad",true,true,"review"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,1,ID,true,true," "));
        assertThrows(IllegalStateException.class,()->service.decide(admin,1,ID,true,true,"review"));
    }
    @Test void approvalRequiresIdentityAndCannotBeRepeated() {
        rows(account(1,ID,"pending"));
        assertThrows(IllegalArgumentException.class,()->service.decide(admin,1,ID,true,false,"review"));
        when(audit.exists("bank-decision-"+ID)).thenReturn(true);
        when(audit.get("bank-decision-"+ID)).thenReturn(Map.of("status","verified"));
        assertThrows(IllegalStateException.class,()->service.decide(admin,1,ID,true,true,"review"));
    }
    @Test void recordsApprovalAndRejection() {
        rows(account(1,ID,"pending"));
        var approved=service.decide(admin,1,ID,true,true," checked ");
        assertEquals("verified",approved.get("status")); assertEquals("checked",approved.get("reason"));
        var rejected=service.decide(admin,1,ID,false,false,"rejected");
        assertEquals("rejected",rejected.get("status"));
        verify(audit,times(2)).record(eq("bank-decision-"+ID),eq("bank.decision"),anyMap());
    }
}
