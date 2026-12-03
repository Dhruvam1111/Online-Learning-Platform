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
class AuthServiceBatch210Test {

    @Test void registrationPersistsNormalizedPhone(){UserRepository users=mock(UserRepository.class);PasswordEncoder encoder=mock(PasswordEncoder.class);JwtUtil jwt=mock(JwtUtil.class);var service=new AuthService(users,mock(InstructorProfileRepository.class),encoder,jwt);when(encoder.encode("password123")).thenReturn("hashed");when(users.save(any(User.class))).thenAnswer(i->{User u=i.getArgument(0);u.setId(210);return u;});RegisterRequest req=new RegisterRequest("Learner","student@example.test","password123","student");req.setPhoneNumber("+919876543210");service.register(req);ArgumentCaptor<User> saved=ArgumentCaptor.forClass(User.class);verify(users).save(saved.capture());assertEquals(SmsService.normalizePhoneNumber(req.getPhoneNumber()),saved.getValue().getPhoneNumber());assertNotNull(saved.getValue().getPhoneNumber());}

}
