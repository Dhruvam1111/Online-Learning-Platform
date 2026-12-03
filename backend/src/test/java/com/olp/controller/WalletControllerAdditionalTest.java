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

class WalletControllerAdditionalTest {
    private final WalletService service = mock(WalletService.class);
    private final SimulatedPaymentMethods methods = mock(SimulatedPaymentMethods.class);
    private final User user = mock(User.class);
    private final WalletController controller = new WalletController(service, methods);
    private final Map<String,Object> result = Map.of("status", "success");
    private WalletTopUpRequest topUp(String method, String token) {
        return new WalletTopUpRequest(BigDecimal.TEN, "r1", "success", method, token);
    }
    @Test void walletRequiresAuthentication() {
        assertThrows(InvalidCredentialsException.class, () -> controller.getWallet(null));
        verifyNoInteractions(service);
    }
    @Test void walletReturnsBalanceAndHistory() {
        when(user.getId()).thenReturn(1);
        when(service.getOrCreateWallet(user)).thenReturn(new Wallet(user, BigDecimal.TEN));
        when(service.getTransactionHistory(user)).thenReturn(List.of());
        var response = controller.getWallet(user);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Map.of("studentId", 1, "balance", BigDecimal.TEN, "currency", "INR", "transactions", List.of()), response.getBody());
    }
    @Test void rewardRequiresAuthentication() {
        assertThrows(InvalidCredentialsException.class, () -> controller.addRewardCredit(null, null));
        verifyNoInteractions(service);
    }
    @Test void rewardUsesDefaultsForNullPayload() {
        when(service.getBalance(user)).thenReturn(BigDecimal.valueOf(50));
        var response = controller.addRewardCredit(user, null);
        assertEquals(BigDecimal.valueOf(50), response.getBody().get("creditedAmount"));
        verify(service).creditWallet(user, BigDecimal.valueOf(50), "Achievement Bonus Reward");
    }
    @Test void rewardUsesDefaultsForEmptyPayload() {
        when(service.getBalance(user)).thenReturn(BigDecimal.valueOf(50));
        assertEquals(BigDecimal.valueOf(50), controller.addRewardCredit(user, Map.of()).getBody().get("currentBalance"));
        verify(service).creditWallet(user, BigDecimal.valueOf(50), "Achievement Bonus Reward");
    }
    @Test void rewardUsesCustomAmountAndReason() {
        when(service.getBalance(user)).thenReturn(BigDecimal.TEN);
        var response = controller.addRewardCredit(user, Map.of("amount", " 10 ", "reason", "Quiz"));
        assertEquals(BigDecimal.TEN, response.getBody().get("creditedAmount"));
        verify(service).creditWallet(user, BigDecimal.TEN, "Quiz");
    }
    @Test void rewardRejectsInvalidAmount() {
        assertThrows(IllegalArgumentException.class, () -> controller.addRewardCredit(user, Map.of("amount", "bad")));
        verifyNoInteractions(service);
    }
    @Test void topUpRejectsNullBody() {
        assertThrows(IllegalArgumentException.class, () -> controller.topUp(user, null));
    }
    @Test void topUpRejectsMissingMethod() {
        assertThrows(IllegalArgumentException.class, () -> controller.topUp(user, topUp(null, null)));
    }
    @Test void topUpRejectsWalletFunding() {
        assertThrows(IllegalArgumentException.class, () -> controller.topUp(user, topUp("wallet", null)));
    }
    @Test void topUpAllowsDirectCardAndBlankToken() {
        when(service.topUp(user, BigDecimal.TEN, "r1", "success")).thenReturn(result);
        assertSame(result, controller.topUp(user, topUp("card", " ")));
        verifyNoInteractions(methods);
    }
    @Test void topUpRejectsUnavailableSavedMethods() {
        assertThrows(IllegalArgumentException.class, () -> new WalletController(service).topUp(user, topUp("card", "t1")));
    }
    @Test void topUpRejectsUnknownSavedToken() {
        when(methods.list(user)).thenReturn(List.of(Map.of("token", "other", "method", "upi")));
        assertThrows(IllegalArgumentException.class, () -> controller.topUp(user, topUp("card", "t1")));
    }
    @Test void topUpRejectsSavedTokenWithoutMethod() {
        when(methods.list(user)).thenReturn(List.of(Map.of("token", "t1")));
        assertThrows(IllegalArgumentException.class, () -> controller.topUp(user, topUp("card", "t1")));
    }
    @Test void topUpUsesSavedMethod() {
        when(methods.list(user)).thenReturn(List.of(Map.of("token", "other", "method", "card"), Map.of("token", "t1", "method", "upi")));
        when(service.topUp(user, BigDecimal.TEN, "r1", "success")).thenReturn(result);
        assertSame(result, controller.topUp(user, topUp(null, "t1")));
        verify(service).topUp(user, BigDecimal.TEN, "r1", "success");
    }
}
