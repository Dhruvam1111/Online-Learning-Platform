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
class EmailServiceBatch176Test {

    final org.springframework.mail.javamail.JavaMailSender sender=mock(org.springframework.mail.javamail.JavaMailSender.class);final EmailService service=new EmailService(sender);
    @Test void blankSmtpSenderSkipsPaymentAndRefundMail(){service.setSenderEmail(" ");service.sendPaymentSuccessEmail("student@example.com","Student","Course","order-1","txn-1","inv-1",java.math.BigDecimal.TEN,null);service.sendPaymentFailedEmail("student@example.com","Student","Course","order-1","declined");service.sendRefundConfirmationEmail("student@example.com","Student","Course","order-1","refund-1",java.math.BigDecimal.ONE,"requested");verifyNoInteractions(sender);}
    @Test void blankOrderAndInvoiceUseFallbackReceiptIdentifiers() throws Exception {service.setSenderEmail("sender@example.com");var m=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(m);service.sendPaymentSuccessEmail("student@example.com","Student","Course"," "," "," ",java.math.BigDecimal.ZERO,null," ");verify(sender).send(m);m.saveChanges();assertNotNull(m.getSubject());assertEquals("student@example.com",m.getAllRecipients()[0].toString());}

}
