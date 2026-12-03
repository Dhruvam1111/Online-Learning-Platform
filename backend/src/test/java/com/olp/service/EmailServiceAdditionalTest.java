package com.olp.service;

import jakarta.mail.*;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceAdditionalTest {
    private static final String TO = "student@example.com";
    private JavaMailSender sender;
    private EmailService service;
    private MimeMessage message;
    @BeforeEach void setup() {
        sender = mock(JavaMailSender.class);
        service = new EmailService(sender);
        service.setSenderEmail("noreply@example.com");
        message = new MimeMessage((Session)null);
        when(sender.createMimeMessage()).thenReturn(message);
    }
    private void sent(String subject) throws Exception {
        verify(sender).send(message);
        assertEquals(subject,message.getSubject());
        assertEquals(TO,message.getAllRecipients()[0].toString());
    }
    private static String body(Part part) throws Exception {
        Object value=part.getContent();
        if(value instanceof String s) return s;
        if(value instanceof Multipart m) {
            StringBuilder result=new StringBuilder();
            for(int i=0;i<m.getCount();i++) result.append(body(m.getBodyPart(i)));
            return result.toString();
        }
        return "";
    }
    private static List<String> attachments(Part part) throws Exception {
        List<String> result = new ArrayList<>();
        if(part.getFileName()!=null) result.add(part.getFileName());
        Object content=part.getContent();
        if(content instanceof Multipart m) for(int i=0;i<m.getCount();i++) result.addAll(attachments(m.getBodyPart(i)));
        return result;
    }
    @Test void paymentReceiptContainsGeneratedInvoiceAttachment() throws Exception {
        service.sendPaymentSuccessEmail(TO,"Alice","Java","ORD123456","TXN1","INV1",new BigDecimal("1180"),null);
        sent("Payment Confirmed: Enrollment in Java");
        assertTrue(body(message).contains("INV1"));
        assertTrue(attachments(message).contains("Tax-Invoice-INV1.html"));
    }
    @Test void paymentReceiptCanUseProvidedAttachment() throws Exception {
        service.sendPaymentSuccessEmail(TO,null,"Java","ORD123456",null,null,BigDecimal.ZERO,null,"<html>Custom invoice</html>");
        sent("Payment Confirmed: Enrollment in Java");
        assertTrue(attachments(message).contains("Tax-Invoice-ORD123456.html"));
    }
    @Test void paymentFailureWithDefaultReason() throws Exception {
        service.sendPaymentFailedEmail(TO,null,"Java","ORD1",null);
        sent("Payment Alert: Course Enrollment Not Completed");
        assertTrue(body(message).contains("Payment authorization was not completed."));
    }
    @Test void paymentFailureWithExplicitReason() throws Exception {
        service.sendPaymentFailedEmail(TO,"Alice","Java","ORD1","Card declined");
        sent("Payment Alert: Course Enrollment Not Completed");
        assertTrue(body(message).contains("Card declined"));
    }
    @Test void refundConfirmationIncludesCreditNote() throws Exception {
        service.sendRefundConfirmationEmail(TO,"Alice","Java","ORD1","REF1",new BigDecimal("499"),"Course cancelled");
        sent("Refund Confirmed: Java");
        assertTrue(body(message).contains("Course cancelled"));
        assertTrue(attachments(message).contains("Refund-Receipt-REF1.html"));
    }
    @Test void refundConfirmationWithDefaults() throws Exception {
        service.sendRefundConfirmationEmail(TO,null,"Java",null,null,null,null);
        sent("Refund Confirmed: Java");
        assertTrue(body(message).contains("Student requested 100% money-back refund."));
    }
    @ParameterizedTest @CsvSource({"approved,has been processed","rejected,remain unchanged"})
    void refundDecisionReflectsOutcome(String decision,String expected) throws Exception {
        service.sendRefundDecisionEmail(TO,"Alice","Java","ORD1",decision,"Reviewed",BigDecimal.TEN);
        sent("Refund request "+decision+" — Focotech");
        assertTrue(body(message).contains(expected));
    }
    @Test void notificationEscapesHtmlAndIncludesLink() throws Exception {
        service.sendNotificationEmail(TO,"Alice","course","Update","<script>","https://example.com/?a=1&b=2");
        sent("Focotech [COURSE]: Update");
        String html=body(message);
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("a=1&amp;b=2"));
    }
    @Test void notificationDefaultsWithoutLink() throws Exception {
        service.sendNotificationEmail(TO,null,null,null,null,null);
        sent("Focotech [NOTIFICATION]: New Platform Notification");
        assertFalse(body(message).contains("View in Portal"));
    }
    @Test void accountCreationEscapesPassword() throws Exception {
        service.sendAccountCreatedEmail(TO,"Alice"," STUDENT ","<temp>");
        sent("Your Focotech student account has been created");
        assertTrue(body(message).contains("&lt;temp&gt;"));
    }
    @Test void instructorChangeUsesDefaults() throws Exception {
        service.sendCourseInstructorChangeEmail(TO,null,null,null,null);
        sent("Course Instructor Update: Course (UPDATED)");
        assertTrue(body(message).contains("Your instructor assignment has been updated."));
    }
    @Test void instructorChangeIncludesProvidedDetails() throws Exception {
        service.sendCourseInstructorChangeEmail(TO,"Alice","Java","assigned","Welcome aboard");
        sent("Course Instructor Update: Java (ASSIGNED)");
        assertTrue(body(message).contains("Welcome aboard"));
    }
    @ParameterizedTest @CsvSource({"true,Approved","false,Rejected"})
    void instructorApproval(boolean approved,String label) throws Exception {
        service.sendInstructorApprovalEmail(TO,"Alice",approved);
        sent("Instructor Application "+label+" — Focotech");
    }
    @ParameterizedTest @CsvSource({"APPROVED,Approved","PUBLISHED,Approved","REJECTED,Rejected","CHANGES_REQUESTED,Changes Requested","REVIEWED,REVIEWED"})
    void courseReviewDecisions(String decision,String label) throws Exception {
        service.sendCourseReviewDecisionEmail(TO,"Alice","Java",decision,"<review>");
        sent("Course Review Update: Java - "+label);
        assertTrue(body(message).contains("&lt;review&gt;"));
    }
    @Test void courseReviewUsesDefaults() throws Exception {
        service.sendCourseReviewDecisionEmail(TO,null,null,null,null);
        sent("Course Review Update: Course - REVIEWED");
    }
    @Test void videoReadyNotification() throws Exception {
        service.sendVideoProcessingStatusEmail(TO,"Alice","lecture.mp4","Lesson 1","READY",null);
        sent("Video Ready: lecture.mp4 is now available for students");
        assertTrue(body(message).contains("Video Transcoding Complete"));
    }
    @Test void videoFailureUsesDefaultReason() throws Exception {
        service.sendVideoProcessingStatusEmail(TO,null,"lecture.mp4",null,"FAILED",null);
        sent("Video Processing Alert: lecture.mp4 processing failed");
        assertTrue(body(message).contains("Unknown processing error occurred."));
    }
    @Test void subscriptionConfirmationWithPlan() throws Exception {
        service.sendSubscriptionConfirmationEmail(TO,"Alice","Java","Quarterly",3,BigDecimal.TEN,new BigDecimal("30"),"2027-01-01T00:00","Card","SUB1");
        sent("Subscription Confirmed: Java (Quarterly)");
        assertTrue(body(message).contains("SUB1"));
    }
    @Test void subscriptionConfirmationWithDefaults() throws Exception {
        service.sendSubscriptionConfirmationEmail(TO,null,"Java",null,null,null,null,null,null,null);
        sent("Subscription Confirmed: Java (Active Plan)");
        assertTrue(body(message).contains("Monthly Plan"));
    }
    @Test void unconfiguredSmtpSkipsNoncriticalMessages() {
        service.setSenderEmail(" ");
        assertFalse(service.isSmtpConfigured());
        service.sendPaymentSuccessEmail(TO,null,"Java","ORD1",null,null,null,null);
        service.sendPaymentFailedEmail(TO,null,"Java","ORD1",null);
        service.sendRefundConfirmationEmail(TO,null,"Java","ORD1","REF1",null,null);
        service.sendRefundDecisionEmail(TO,null,"Java","ORD1","rejected",null,null);
        service.sendNotificationEmail(TO,null,null,null,null,null);
        service.sendAccountCreatedEmail(TO,null,null,null);
        service.sendCourseInstructorChangeEmail(TO,null,null,null,null);
        service.sendInstructorApprovalEmail(TO,null,false);
        service.sendCourseReviewDecisionEmail(TO,null,null,null,null);
        service.sendVideoProcessingStatusEmail(TO,null,"v.mp4",null,"FAILED",null);
        service.sendSubscriptionConfirmationEmail(TO,null,"Java",null,null,null,null,null,null,null);
        verifyNoInteractions(sender);
    }
    @Test void invalidRecipientsAreSkipped() {
        assertTrue(service.isSmtpConfigured());
        for(String recipient : new String[]{null," "}) {
            service.sendNotificationEmail(recipient,null,null,null,null,null);
            service.sendAccountCreatedEmail(recipient,null,null,null);
            service.sendCourseInstructorChangeEmail(recipient,null,null,null,null);
            service.sendInstructorApprovalEmail(recipient,null,false);
            service.sendCourseReviewDecisionEmail(recipient,null,null,null,null);
        }
        verifyNoInteractions(sender);
    }
    @Test void noncriticalMailFailureDoesNotEscapeService() {
        when(sender.createMimeMessage()).thenThrow(new MailSendException("offline"));
        assertDoesNotThrow(() -> service.sendPaymentSuccessEmail(TO,null,"Java","ORD1",null,null,null,null));
        assertDoesNotThrow(() -> service.sendPaymentFailedEmail(TO,null,"Java","ORD1",null));
        assertDoesNotThrow(() -> service.sendRefundConfirmationEmail(TO,null,"Java","ORD1","REF1",null,null));
        assertDoesNotThrow(() -> service.sendRefundDecisionEmail(TO,null,"Java","ORD1","rejected",null,null));
        assertDoesNotThrow(() -> service.sendNotificationEmail(TO,null,null,null,null,null));
        assertDoesNotThrow(() -> service.sendAccountCreatedEmail(TO,null,null,null));
        assertDoesNotThrow(() -> service.sendCourseInstructorChangeEmail(TO,null,null,null,null));
        assertDoesNotThrow(() -> service.sendInstructorApprovalEmail(TO,null,false));
        assertDoesNotThrow(() -> service.sendCourseReviewDecisionEmail(TO,null,null,null,null));
        assertDoesNotThrow(() -> service.sendVideoProcessingStatusEmail(TO,null,"v.mp4",null,"FAILED",null));
        assertDoesNotThrow(() -> service.sendSubscriptionConfirmationEmail(TO,null,"Java",null,null,null,null,null,null,null));
        verify(sender,times(11)).createMimeMessage();
    }
}
