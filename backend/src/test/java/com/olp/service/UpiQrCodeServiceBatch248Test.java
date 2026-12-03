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
class UpiQrCodeServiceBatch248Test {

    @Test void legacyPrincipalWithNoIdCanUseCaseInsensitiveEmail(){var s=new UpiQrCodeService(null);User u=new User();u.setId(null);u.setEmail("Student@example.test");User owner=new User();owner.setId(248);owner.setEmail("student@example.test");Payment p=mock(Payment.class);when(p.getStudent()).thenReturn(owner);Authentication a=mock(Authentication.class);when(a.getPrincipal()).thenReturn(u);assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertOwnership",a,p));u.setEmail("other@example.test");assertThrows(org.springframework.security.access.AccessDeniedException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertOwnership",a,p));}
    @Test void emptyLegacyOwnerDoesNotTriggerNullPointer(){var s=new UpiQrCodeService(null);Authentication a=mock(Authentication.class);User u=new User();u.setRole("student");when(a.getPrincipal()).thenReturn(u);Payment p=mock(Payment.class);assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"assertOwnership",a,p));}

}
