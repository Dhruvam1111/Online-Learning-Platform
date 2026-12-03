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

class FinancialGovernanceControllerBatch33Test {
    final FinancialGovernanceService service = mock(FinancialGovernanceService.class);
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final User user = mock(User.class);
    final FinancialGovernanceController controller = new FinancialGovernanceController(service,jdbc);

    @Test void policyChecksAdmin() {
        Map<String,Object> expected = Map.of("mode","simulation");
        when(service.policy()).thenReturn(expected);
        assertSame(expected,controller.policy(user));
        verify(service).admin(user);
    }
    @Test void updateRejectsNull() {
        assertThrows(IllegalArgumentException.class,()->controller.update(user,null));
        verifyNoInteractions(service);
    }
    @Test void updateWithDefaultTax() {
        Map<String,Object> expected = Map.of("updated",true);
        when(service.update(user,300,30,BigDecimal.ZERO)).thenReturn(expected);
        assertSame(expected,controller.update(user,new FinancialGovernancePolicyRequest(300,30,BigDecimal.ZERO,null)));
    }
    @Test void updateWithExplicitTax() {
        var tax = new BigDecimal("0.18");
        Map<String,Object> expected = Map.of("updated",true);
        when(service.update(user,300,30,BigDecimal.ZERO,tax)).thenReturn(expected);
        assertSame(expected,controller.update(user,new FinancialGovernancePolicyRequest(300,30,BigDecimal.ZERO,tax)));
    }
    @Test void invalidPagination() {
        assertThrows(IllegalArgumentException.class,()->controller.ledger(user,-1,20));
        assertThrows(IllegalArgumentException.class,()->controller.ledger(user,0,0));
        assertThrows(IllegalArgumentException.class,()->controller.ledger(user,0,201));
        assertThrows(IllegalArgumentException.class,()->controller.ledger(user,1000001,20));
        verifyNoInteractions(jdbc);
    }
    @Test void ledgerWithCountAndNullCount() {
        List<Map<String,Object>> rows = List.of(Map.of("id",1));
        when(jdbc.queryForList(anyString(),eq(20),eq(40L))).thenReturn(rows);
        when(jdbc.queryForObject("SELECT count(*) FROM financial_ledger",Long.class)).thenReturn(5L,(Long)null);
        var result = controller.ledger(user,2,20);
        assertEquals(5L,result.get("total"));
        assertEquals(2,result.get("page"));
        assertEquals(20,result.get("size"));
        assertSame(rows,result.get("records"));
        assertEquals(0L,controller.ledger(user,2,20).get("total"));
    }

}
