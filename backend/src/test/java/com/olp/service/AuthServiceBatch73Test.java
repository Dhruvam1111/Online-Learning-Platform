package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceBatch73Test {
private final UserRepository users=mock(UserRepository.class);
private final InstructorProfileRepository profiles=mock(InstructorProfileRepository.class);
private final org.springframework.security.crypto.password.PasswordEncoder encoder=mock(org.springframework.security.crypto.password.PasswordEncoder.class);
private final com.olp.security.JwtUtil jwt=mock(com.olp.security.JwtUtil.class);
private final AuthService service=new AuthService(users,profiles,encoder,jwt);
private final GoogleLoginIdentity google=mock(GoogleLoginIdentity.class);
private final GoogleAuthRequest request=new GoogleAuthRequest(null,null,"test-credential");
private void identity() {
    ReflectionTestUtils.setField(service,"googleIdentity",google);
    when(google.verify(request)).thenReturn(new GoogleLoginIdentity.Identity("alice@example.com","Alice"));
}
@Test void googleLoginUnavailableIsRejected() {
    assertThrows(InvalidCredentialsException.class,()->service.loginOrRegisterWithGoogle(request)); verifyNoInteractions(users,jwt);
}
@Test void googleLoginRejectsSuspendedRejectedAndInactiveAccounts() {
    identity(); User u=new User("Alice","alice@example.com","hash","student","suspended"); u.setId(1);
    when(users.findByEmail("alice@example.com")).thenReturn(Optional.of(u));
    for(String status:List.of("suspended","rejected","inactive")) {
        u.setAccountStatus(status); assertThrows(AccountStatusException.class,()->service.loginOrRegisterWithGoogle(request));
    }
    verifyNoInteractions(jwt); verify(users,never()).save(any());
}
@Test void googleRegistrationProvisionsActiveStudent() {
    identity(); when(users.findByEmail("alice@example.com")).thenReturn(Optional.empty());
    when(encoder.encode(anyString())).thenReturn("encoded");
    when(users.save(any(User.class))).thenAnswer(i->{User u=i.getArgument(0);u.setId(8);return u;});
    when(jwt.generateToken(8,"student")).thenReturn("jwt");
    assertEquals("jwt",service.loginOrRegisterWithGoogle(request).getToken());
    var captor=org.mockito.ArgumentCaptor.forClass(User.class); verify(users).save(captor.capture());
    assertEquals("active",captor.getValue().getAccountStatus()); assertEquals("student",captor.getValue().getRole());
    assertEquals("encoded",captor.getValue().getPasswordHash());
}
@Test void currentUserResponsePreservesStatus() {
    User u=new User("Alice","alice@example.com","hash","student","active");u.setId(8);
    var result=service.getCurrentUser(u);assertEquals(8,result.getId());assertEquals("active",result.getAccountStatus()); assertEquals("alice@example.com",result.getEmail());
}
@Test void cleansConfiguredFrontendBaseUrl() {
    service.setFrontendUrl("https://example.com/");
    assertEquals("https://example.com/",ReflectionTestUtils.getField(service,"frontendUrl"));
    assertEquals("https://example.com",ReflectionTestUtils.invokeMethod(service,"cleanBaseUrl"," https://example.com/// ","http://localhost"));
    assertEquals("http://localhost",ReflectionTestUtils.invokeMethod(service,"cleanBaseUrl"," ","http://localhost/"));
}
}
