package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import java.util.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.olp.repository.UserRepository;

class StripePaymentControllerCoverageTest {
    private final StripePaymentService service = mock(StripePaymentService.class);
    private final UserRepository repository = mock(UserRepository.class);
    private final StripePaymentController controller = new StripePaymentController(service, repository);
    private final User user = mock(User.class);

    private Authentication authenticated(Object principal) {
        return new UsernamePasswordAuthenticationToken(principal, null, List.of());
    }

    private void expectPayment(User expectedUser, int course, BigDecimal amount) {
        var transaction = new PaymentTransactionResponse();
        transaction.setOrderId("order-1");
        transaction.setAmount(amount);
        when(service.createLocalPayment(expectedUser, course, amount)).thenReturn(transaction);
    }

    private void assertCreated(ResponseEntity<?> response, BigDecimal amount) {
        assertEquals(200, response.getStatusCode().value());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertNotNull(body);
        assertEquals("order-1", body.get("orderId"));
        assertEquals("/api/payments/confirm/order-1", body.get("sessionUrl"));
        assertEquals("created", body.get("status"));
        assertEquals(amount, body.get("amount"));
        assertTrue(body.get("sessionId").toString().matches("cs_test_[0-9a-f]{32}"));
    }

    @Test
    void providedPrincipalTakesPriorityAndNumericCourseIdWorks() {
        BigDecimal amount = new BigDecimal("25.50");
        expectPayment(user, 12, amount);
        assertCreated(controller.createSession(user, null, Map.of("courseId", 12L, "amount", "25.50")), amount);
        verifyNoInteractions(repository);
    }

    @Test
    void userPrincipalFromAuthenticationAndStringCourseIdWork() {
        expectPayment(user, 9, BigDecimal.valueOf(499));
        assertCreated(controller.createSession(null, authenticated(user), Map.of("courseId", " 9 ")), BigDecimal.valueOf(499));
        verifyNoInteractions(repository);
    }

    @Test
    void emailPrincipalIsResolvedAndDefaultsAreApplied() {
        when(repository.findByEmail("student@example.test")).thenReturn(Optional.of(user));
        expectPayment(user, 1, BigDecimal.valueOf(499));
        assertCreated(controller.createSession(null, authenticated("student@example.test"), Map.of()), BigDecimal.valueOf(499));
    }

    @Test
    void invalidCourseIdUsesDefault() {
        expectPayment(user, 1, BigDecimal.valueOf(499));
        assertCreated(controller.createSession(user, null, Map.of("courseId", "invalid")), BigDecimal.valueOf(499));
    }

    @Test
    void missingAuthenticationIsUnauthorized() {
        var response = controller.createSession(null, null, Map.of());
        assertEquals(401, response.getStatusCode().value());
        assertEquals(Map.of("message", "Authentication required."), response.getBody());
        verifyNoInteractions(service, repository);
    }

    @Test
    void unauthenticatedPrincipalIsRejected() {
        var auth = new UsernamePasswordAuthenticationToken(user, null);
        assertEquals(401, controller.createSession(null, auth, Map.of()).getStatusCode().value());
        verifyNoInteractions(service, repository);
    }

    @Test
    void anonymousPrincipalIsRejected() {
        assertEquals(401, controller.createSession(null, authenticated("anonymousUser"), Map.of()).getStatusCode().value());
        verifyNoInteractions(service, repository);
    }

    @Test
    void unknownEmailIsRejected() {
        when(repository.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        assertEquals(401, controller.createSession(null, authenticated("missing@example.test"), Map.of()).getStatusCode().value());
        verifyNoInteractions(service);
    }

    @Test
    void verifyRejectsMissingOrderId() {
        var response = controller.verifySession(null, null, Map.of());
        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "orderId is required."), response.getBody());
    }

    @Test
    void verifyRejectsBlankOrderId() {
        assertEquals(400, controller.verifySession(user, null, Map.of("orderId", "  ")).getStatusCode().value());
    }

    @Test
    void verifyReturnsConfirmationUrl() {
        var response = controller.verifySession(user, null, Map.of("orderId", "order-1"));
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Map.of("message", "Use POST /api/payments/confirm/order-1 to confirm this payment.", "confirmUrl", "/api/payments/confirm/order-1"), response.getBody());
        verifyNoInteractions(service, repository);
    }
}
