package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceBatch86Test {

    @Test void explicitMethodTakesPrecedence(){Payment p=mock(Payment.class);assertEquals("Saved Card",PaymentService.resolvePaymentMethod(p,"saved-card"));verifyNoInteractions(p);}
    @Test void missingOrQrMethodFallsBackToQrPayment(){assertEquals("QR Payment",PaymentService.resolvePaymentMethod(null,null));Payment p=mock(Payment.class);for(String method:Arrays.asList(null," ","UPI","QR Payment")){when(p.getPaymentMethod()).thenReturn(method);assertEquals("QR Payment",PaymentService.resolvePaymentMethod(p," "));}}
    @Test void persistedNonQrMethodIsPreserved(){Payment p=mock(Payment.class);when(p.getPaymentMethod()).thenReturn("net banking");assertEquals("Net Banking",PaymentService.resolvePaymentMethod(p,null));}
    @Test void alternativeSavedCardSpellingsAreNormalized(){assertEquals("Saved Card",PaymentService.normalizePaymentMethod("saved-card"));assertEquals("Saved Card",PaymentService.normalizePaymentMethod("saved card"));assertEquals("Net Banking",PaymentService.normalizePaymentMethod("net banking"));}
}
