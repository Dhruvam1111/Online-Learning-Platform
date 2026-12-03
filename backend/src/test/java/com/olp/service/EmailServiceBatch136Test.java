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
class EmailServiceBatch136Test {

    final org.springframework.mail.javamail.JavaMailSender sender=mock(org.springframework.mail.javamail.JavaMailSender.class);
    final EmailService service=new EmailService(sender);
    @Test void paymentReceiptWithoutInvoiceNumberAttachesOrderNamedHtml() throws Exception {service.setSenderEmail("sender@example.test");var msg=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(msg);service.sendPaymentSuccessEmail("student@example.test"," ","Networks","order123","txn123",null,new java.math.BigDecimal("199.00"),null,"<html>Receipt</html>");verify(sender).send(msg);assertTrue(hasAttachment(msg,"Tax-Invoice-order123.html"));}
    @Test void refundReceiptIncludesCreditNoteAttachment() throws Exception {service.setSenderEmail("sender@example.test");var msg=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(msg);service.sendRefundConfirmationEmail("student@example.test","Student","Networks","order123","refund123",new java.math.BigDecimal("199.00"),null);verify(sender).send(msg);assertTrue(hasAttachment(msg,"Refund-Receipt-refund123.html"));}
    boolean hasAttachment(jakarta.mail.Part part,String name) throws Exception {if(name.equals(part.getFileName()))return true;Object content=part.getContent();if(content instanceof jakarta.mail.Multipart multipart){for(int i=0;i<multipart.getCount();i++)if(hasAttachment(multipart.getBodyPart(i),name))return true;}return false;}

}
