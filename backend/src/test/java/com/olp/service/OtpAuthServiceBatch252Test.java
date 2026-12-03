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
class OtpAuthServiceBatch252Test {

    final OtpAuthService service=new OtpAuthService(null,null,null,null,null,mock(SmsService.class),null);
    @Test void recognizedEmailDomainsAreAcceptedWithoutNetwork(){for(String domain:List.of("YAHOO.COM","outlook.com","hotmail.com","icloud.com","dau.ac.in")){assertEquals(Boolean.TRUE,org.springframework.test.util.ReflectionTestUtils.<Boolean>invokeMethod(service,"isDomainDeliverable","student@"+domain),domain);}for(String email:Arrays.asList(null,"student","student@","student@localhost")){assertEquals(Boolean.FALSE,org.springframework.test.util.ReflectionTestUtils.<Boolean>invokeMethod(service,"isDomainDeliverable",(Object)email));}}
    @Test void maskedRecipientDoesNotRevealShortIdentifiers(){for(String email:Arrays.asList(null,"invalid")){assertEquals("***",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"maskEmail",(Object)email));}assertEquals("a***@test.com",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"maskEmail","a@test.com"));for(String phone:Arrays.asList(null,"123")){assertEquals("***",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"maskPhone",(Object)phone));}assertEquals("***34",org.springframework.test.util.ReflectionTestUtils.<String>invokeMethod(service,"maskPhone","1234"));}

}
