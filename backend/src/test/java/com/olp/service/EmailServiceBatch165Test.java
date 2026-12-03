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
class EmailServiceBatch165Test {

    final org.springframework.mail.javamail.JavaMailSender sender=mock(org.springframework.mail.javamail.JavaMailSender.class);final EmailService service=new EmailService(sender);
    jakarta.mail.internet.MimeMessage setup(){service.setSenderEmail("sender@example.com");var m=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(m);return m;}
    boolean attachment(jakarta.mail.Part p,String name) throws Exception {if(name.equals(p.getFileName()))return true;Object body=p.getContent();if(body instanceof jakarta.mail.Multipart parts){for(int i=0;i<parts.getCount();i++)if(attachment(parts.getBodyPart(i),name))return true;}return false;}
    @Test void paymentReceiptUsesOrderIdForBlankInvoiceNumber() throws Exception{var m=setup();service.sendPaymentSuccessEmail("student@example.com"," ","Networks","order-123456","txn-123"," ",java.math.BigDecimal.TEN,null,"<html>Receipt</html>");verify(sender).send(m);m.saveChanges();assertTrue(attachment(m,"Tax-Invoice-order-123456.html"));}
    @Test void refundReceiptSupportsBlankNameAndReason() throws Exception{var m=setup();service.sendRefundConfirmationEmail("student@example.com"," ","Networks","order-123456","refund-1",java.math.BigDecimal.TEN," ");verify(sender).send(m);m.saveChanges();assertTrue(attachment(m,"Refund-Receipt-refund-1.html"));}

}
