package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class SimulatedPaymentMethodsBatch108Test {

    final SimulatedPaymentMethods service=new SimulatedPaymentMethods(mock(WebhookEventRepository.class),mock(PaymentRepository.class),mock(WalletRepository.class),mock(PaymentService.class));
    @Test void legacyCardWithoutTokenUsesFallbackDigits(){Map<String,Object> data=new HashMap<>();data.put("method","card");ReflectionTestUtils.invokeMethod(service,"enrichRecognizableDetailsInto",data);assertEquals("4242",data.get("last4"));assertEquals("Visa",data.get("cardBrand"));assertEquals("12/28",data.get("expiry"));}
    @Test void shortTokenPreservesExplicitWalletLabel(){Map<String,Object> data=new HashMap<>();data.put("method","wallet");data.put("token","ab");data.put("walletProvider"," ");data.put("displayName","My wallet");ReflectionTestUtils.invokeMethod(service,"enrichRecognizableDetailsInto",data);assertEquals("4242",data.get("last4"));assertEquals("OLP Learner Wallet",data.get("walletProvider"));assertEquals("My wallet",data.get("displayName"));}
    @Test void malformedSavedRecordRaisesDomainError(){IllegalStateException ex=assertThrows(IllegalStateException.class,()->ReflectionTestUtils.invokeMethod(service,"decode","not-json"));assertEquals("Invalid saved method record.",ex.getMessage());assertNotNull(ex.getCause());}
    @Test void unsupportedEmptyBeanCannotBeSerialized(){Map<String,Object> data=new HashMap<>();data.put("unsupported",new Object());assertThrows(IllegalStateException.class,()->ReflectionTestUtils.invokeMethod(service,"encode",data));}

}
