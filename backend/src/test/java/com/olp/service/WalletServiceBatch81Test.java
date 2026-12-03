package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WalletServiceBatch81Test {
    private final WalletRepository wallets = mock(WalletRepository.class);
    private final WalletTransactionRepository transactions = mock(WalletTransactionRepository.class);
    private final WalletService service = new WalletService(wallets,transactions);
    @Test void nullAmountsDoNotMutateWallet() {
        service.creditWallet(null,null,"credit");
        assertEquals(BigDecimal.ZERO,service.debitWallet(null,null,"debit"));
        verifyNoInteractions(wallets,transactions);
    }
    @Test void invalidTopUpDetailsRejectedBeforeWalletAccess() {
        User student = mock(User.class); when(student.getRole()).thenReturn("student");
        assertThrows(IllegalArgumentException.class, () -> service.topUp(student,null,"request","success"));
        assertThrows(IllegalArgumentException.class, () -> service.topUp(student,BigDecimal.ONE,null,"success"));
        assertThrows(IllegalArgumentException.class, () -> service.topUp(student,BigDecimal.ONE,"request",null));
        assertThrows(IllegalArgumentException.class, () -> service.topUp(student,BigDecimal.ONE,"request","other"));
        verifyNoInteractions(wallets,transactions);
    }
}
