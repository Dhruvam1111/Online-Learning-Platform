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
class EmailServiceBatch108Test {

    final JavaMailSender sender=mock(JavaMailSender.class);final EmailService service=new EmailService(sender);
    @Test void associationEmailSkipsMissingRecipient(){service.setSenderEmail("sender@example.test");service.sendCourseAssociationDecisionEmail(null,"Instructor","Course",AssociationRequestStatus.APPROVED,null);service.sendCourseAssociationDecisionEmail(" ","Instructor","Course",AssociationRequestStatus.APPROVED,null);verifyNoInteractions(sender);}
    @Test void rejectedAssociationWithMissingNameAndCourseUsesFallbacks() throws Exception {service.setSenderEmail("sender@example.test");jakarta.mail.internet.MimeMessage msg=new jakarta.mail.internet.MimeMessage(jakarta.mail.Session.getInstance(new Properties()));when(sender.createMimeMessage()).thenReturn(msg);service.sendCourseAssociationDecisionEmail("instructor@example.test",null," ",AssociationRequestStatus.REJECTED,null);assertEquals("Course Association Request Rejected: Course",msg.getSubject());verify(sender).send(msg);}
    @Test void associationTransportFailureDoesNotPropagate(){service.setSenderEmail("sender@example.test");when(sender.createMimeMessage()).thenThrow(new IllegalStateException("SMTP offline"));assertDoesNotThrow(()->service.sendCourseAssociationDecisionEmail("i@example.test","Instructor","Course",AssociationRequestStatus.APPROVED,"note"));}
    @Test void passwordResetWithoutSmtpCanBeConfiguredToSkipOrFail(){service.setSenderEmail("");service.setFailOnUnconfigured(false);assertDoesNotThrow(()->service.sendPasswordResetLinkEmail("s@example.test",null,"https://example.test/reset",15));service.setFailOnUnconfigured(true);assertThrows(MailDeliveryException.class,()->service.sendPasswordResetLinkEmail("s@example.test",null,"https://example.test/reset",15));verifyNoInteractions(sender);}
    @Test void unexpectedResetTransportFailureHonorsStrictMode(){service.setSenderEmail("sender@example.test");when(sender.createMimeMessage()).thenThrow(new IllegalStateException("SMTP offline"));service.setFailOnUnconfigured(false);assertDoesNotThrow(()->service.sendPasswordResetLinkEmail("s@example.test",null,"https://example.test/reset",15));service.setFailOnUnconfigured(true);assertThrows(MailDeliveryException.class,()->service.sendPasswordResetLinkEmail("s@example.test",null,"https://example.test/reset",15));}
    @Test void htmlEscapingHandlesAbsentText(){assertEquals("",ReflectionTestUtils.invokeMethod(service,"escapeHtml",(String)null));assertEquals("&lt;&amp;&quot;&gt;",ReflectionTestUtils.invokeMethod(service,"escapeHtml","<&\">"));}

}
