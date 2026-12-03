package com.olp.service;

import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import com.olp.entity.AssociationRequestStatus;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

@ExtendWith(MockitoExtension.class)
class EmailServiceBranchCoverageTest {

    @Mock private JavaMailSender mailSender;
    @Mock private BrevoEmailClient brevoEmailClient;

    private EmailService service;

    @BeforeEach
    void setUp() {
        service = new EmailService(mailSender);
        service.setSenderEmail("noreply@focotech.com");
        lenient().when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage((Session) null));
    }

    @Test
    void brevoConfiguredBranches_andBlankSenderEmail() {
        ReflectionTestUtils.setField(service, "brevoEmailClient", brevoEmailClient);
        when(brevoEmailClient.isConfigured()).thenReturn(true);

        service.sendOtpEmail("u@olp.com", "User", "123456", "LOGIN", 10);
        service.sendPasswordResetLinkEmail("u@olp.com", null, "https://reset", 15);
        verify(brevoEmailClient, times(2)).sendHtml(any(), any(), any(), any());

        // Blank senderEmail (non-null but blank)
        service.setSenderEmail("   ");
        service.sendRefundDecisionEmail("u@olp.com", "User", "Java", "ORD1", "approved", "ok", BigDecimal.TEN);
        service.sendPaymentFailedEmail("u@olp.com", "   ", "Java", "ORD1", "   ");
        service.sendRefundConfirmationEmail("u@olp.com", "User", "Java", "ORD1", "RFD1", BigDecimal.TEN, "reason");
        service.sendCourseAssociationDecisionEmail("u@olp.com", "Prof", "Java", AssociationRequestStatus.APPROVED, "notes");
        service.sendNotificationEmail("u@olp.com", "User", "INFO", "Title", "Msg", "/link");
        service.sendAccountCreatedEmail("u@olp.com", "User", "STUDENT", "pwd");
        service.sendCourseInstructorChangeEmail("u@olp.com", "Prof", "Java", "ASSIGNED", "details");
        service.sendInstructorApprovalEmail("u@olp.com", "Prof", true);
        service.sendCourseReviewDecisionEmail("u@olp.com", "Prof", "Java", "APPROVED", "notes");
        service.sendVideoProcessingStatusEmail("u@olp.com", "Prof", "v.mp4", "L1", "READY", null);
        service.sendSubscriptionConfirmationEmail("u@olp.com", "User", "Java", "Pro", 1, BigDecimal.TEN, BigDecimal.TEN, "2026-12-31", "Card", "sub_1");
    }

    @Test
    void configuredSmtp_withNullBlankAndEdgeFieldValues() {
        // Payment success with null/blank invoice, txn, orderId, zero/null amount, short orderId
        service.sendPaymentSuccessEmail("u@olp.com", "User", "Java", "   ", "   ", "   ", BigDecimal.ZERO, null);
        service.sendPaymentSuccessEmail("u@olp.com", "User", "Java", null, null, "12", null, "/inv");
        service.sendPaymentSuccessEmail("u@olp.com", "User", "Java", "INV-1", "TXN-1", "ORD-123456", new BigDecimal("100.00"), "/inv");

        // Payment failed with null vs blank vs populated name/reason
        service.sendPaymentFailedEmail("u@olp.com", null, "Java", "ORD1", null);
        service.sendPaymentFailedEmail("u@olp.com", "   ", "Java", "ORD1", "   ");
        service.sendPaymentFailedEmail("u@olp.com", "Alice", "Java", "ORD1", "Declined");

        // Refund confirmation with zero/null amount, blank orderId, blank refundId
        service.sendRefundConfirmationEmail("u@olp.com", null, "Java", "   ", "   ", BigDecimal.ZERO, null);
        service.sendRefundConfirmationEmail("u@olp.com", "Alice", "Java", null, null, new BigDecimal("50.00"), "   ");

        // Association decision with blank vs populated fields
        service.sendCourseAssociationDecisionEmail("u@olp.com", "   ", "   ", AssociationRequestStatus.REJECTED, "   ");
        service.sendCourseAssociationDecisionEmail("u@olp.com", null, null, AssociationRequestStatus.APPROVED, null);

        // Notification email with blank vs populated fields
        service.sendNotificationEmail("u@olp.com", "   ", "   ", "   ", null, "   ");
        service.sendNotificationEmail("u@olp.com", null, null, null, "Hello", null);

        // Account created with blank vs null name/role
        service.sendAccountCreatedEmail("u@olp.com", "   ", "   ", "pwd");
        service.sendAccountCreatedEmail("u@olp.com", null, null, "pwd");

        // Course instructor change with blank vs null fields
        service.sendCourseInstructorChangeEmail("u@olp.com", "   ", "   ", "   ", null);
        service.sendCourseInstructorChangeEmail("u@olp.com", null, null, null, "Updated");

        // Instructor approval with blank/null name
        service.sendInstructorApprovalEmail("u@olp.com", "   ", false);
        service.sendInstructorApprovalEmail("u@olp.com", null, true);

        // Course review decision with blank/null fields
        service.sendCourseReviewDecisionEmail("u@olp.com", "   ", "   ", "   ", "   ");
        service.sendCourseReviewDecisionEmail("u@olp.com", null, null, null, null);

        // Video processing status with blank/null fields
        service.sendVideoProcessingStatusEmail("u@olp.com", "   ", "v.mp4", "   ", "FAILED", "   ");
        service.sendVideoProcessingStatusEmail("u@olp.com", null, "v.mp4", null, "FAILED", null);

        // Subscription confirmation with blank/null planName
        service.sendSubscriptionConfirmationEmail("u@olp.com", "   ", "Java", "   ", 0, null, null, "short", "   ", null);
        service.sendSubscriptionConfirmationEmail("u@olp.com", null, "Java", null, 3, BigDecimal.TEN, BigDecimal.TEN, "2026-12-31T00:00", "UPI", "sub_2");

        // Reset link HTML with blank name
        service.sendPasswordResetLinkEmail("u@olp.com", "   ", "https://reset", 15);
    }
}
