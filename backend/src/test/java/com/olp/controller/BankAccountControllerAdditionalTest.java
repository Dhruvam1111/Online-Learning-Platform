package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.CourseRepository;
import com.olp.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BankAccountControllerAdditionalTest {
    private final BankAccountService service = mock(BankAccountService.class);
    private final User user = mock(User.class);
    private final BankAccountController controller = new BankAccountController(service);
    private final Map<String,Object> result = Map.of("status", "pending");
    @Test void currentReturnsServiceResult() {
        when(service.current(user)).thenReturn(result);
        assertSame(result, controller.current(user));
    }
    @Test void pendingReturnsServiceResult() {
        when(service.pending(user)).thenReturn(List.of(result));
        assertEquals(List.of(result), controller.pending(user));
    }
    @Test void saveRejectsNullBody() {
        assertThrows(IllegalArgumentException.class, () -> controller.save(user, null));
        verifyNoInteractions(service);
    }
    @Test void saveDelegatesBankDetails() {
        var request = new BankAccountRequest("123456789", "HDFC0001234", "Test Bank", "Test User", true);
        var bank = new BankPayoutRequest(request.accountNumber(), request.ifscCode(), request.bankName());
        when(service.save(user, bank, "Test User", true)).thenReturn(result);
        assertSame(result, controller.save(user, request));
        verify(service).save(user, bank, "Test User", true);
    }
    @Test void decideRejectsNullBody() {
        assertThrows(IllegalArgumentException.class, () -> controller.decide(user, null));
        verifyNoInteractions(service);
    }
    @Test void decideDelegatesApproval() {
        var request = new BankAccountDecisionRequest(1, "a1", true, true, "Verified");
        when(service.decide(user, 1, "a1", true, true, "Verified")).thenReturn(result);
        assertSame(result, controller.decide(user, request));
        verify(service).decide(user, 1, "a1", true, true, "Verified");
    }
}
