package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.InstructorPayoutAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorPayoutAccountControllerCoverageTest {
    private final InstructorPayoutAccountService service = mock(InstructorPayoutAccountService.class);
    private final InstructorPayoutAccountController controller = new InstructorPayoutAccountController(service);
    private final User user = mock(User.class);
    private final Authentication auth = mock(Authentication.class);
    @BeforeEach void setUp() { when(service.resolveUser(auth)).thenReturn(user); }
    @Test void account() {
        PayoutAccountResponse expected = mock(PayoutAccountResponse.class);
        when(service.getCurrentAccount(user, 7)).thenReturn(expected);
        var response = controller.getPayoutAccount(7, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).getCurrentAccount(user, 7);
    }
    @Test void upsert() {
        var request = mock(PayoutAccountUpsertRequest.class);
        PayoutAccountResponse expected = mock(PayoutAccountResponse.class);
        when(service.upsertPayoutAccount(user, request)).thenReturn(expected);
        var response = controller.upsertPayoutAccount(request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).upsertPayoutAccount(user, request);
    }
    @Test void status() {
        Map<String,Object> expected = Map.of("verified", true);
        when(service.getAccountStatus(user)).thenReturn(expected);
        var response = controller.getPayoutAccountStatus(auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).getAccountStatus(user);
    }
    @Test void pending() {
        List<PayoutAccountResponse> expected = List.of(mock(PayoutAccountResponse.class));
        when(service.listPendingVerifications(user)).thenReturn(expected);
        var response = controller.listPendingVerifications(auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(expected, response.getBody());
        verify(service).listPendingVerifications(user);
    }
    @Test void verifyAccount() {
        var request = mock(PayoutAccountVerificationRequest.class);
        PayoutAccountResponse expected = mock(PayoutAccountResponse.class);
        when(service.verifyAccount(user, 7, request)).thenReturn(expected);
        var response = controller.verifyPayoutAccount(7, request, auth);
        assertEquals(200, response.getStatusCode().value());
        assertSame(expected, response.getBody());
        verify(service).verifyAccount(user, 7, request);
    }

}
