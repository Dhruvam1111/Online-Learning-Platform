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
class EmailServiceBatch154Test {

    final org.springframework.mail.javamail.JavaMailSender sender=mock(org.springframework.mail.javamail.JavaMailSender.class);final EmailService service=new EmailService(sender);
    jakarta.mail.internet.MimeMessage setup(){service.setSenderEmail("sender@example.com");jakarta.mail.internet.MimeMessage m=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(m);return m;}
    @Test void blankVideoDetailsUseSafeFallbacks() throws Exception{var m=setup();service.sendVideoProcessingStatusEmail("learner@example.com"," ","lecture.mp4"," ","FAILED"," ");verify(sender).send(m);assertEquals("Video Processing Alert: lecture.mp4 processing failed",m.getSubject());}
    @Test void nullSubscriptionDetailsUseDefaultPlan() throws Exception{var m=setup();service.sendSubscriptionConfirmationEmail("learner@example.com"," ","Networks",null,0,null,null,"short"," ",null);verify(sender).send(m);assertEquals("Subscription Confirmed: Networks (Active Plan)",m.getSubject());}
    @Test void missingSenderSkipsVideoAndSubscriptionMessages(){service.setSenderEmail(" ");service.sendVideoProcessingStatusEmail("learner@example.com",null,"lecture.mp4",null,"FAILED",null);service.sendSubscriptionConfirmationEmail("learner@example.com",null,"Networks",null,null,null,null,null,null,null);verifyNoInteractions(sender);}

}
