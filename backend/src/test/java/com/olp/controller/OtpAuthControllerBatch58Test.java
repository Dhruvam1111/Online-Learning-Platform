package com.olp.controller;

import com.olp.dto.*;
import com.olp.entity.User;
import com.olp.service.OtpAuthService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OtpAuthControllerBatch58Test {
    private final OtpAuthService service = mock(OtpAuthService.class);
    private final OtpAuthController controller = new OtpAuthController(service);
    @Test void mobilePasswordResetSendsOtp() {
        SendMobileOtpRequest request = new SendMobileOtpRequest();
        request.setPhoneNumber("+15550102030");
        SendOtpResponse response = new SendOtpResponse("sent", null, "***2030");
        when(service.sendMobilePasswordResetOtp(request.getPhoneNumber())).thenReturn(response);
        var result = controller.sendMobilePasswordResetOtp(request);
        assertEquals(200, result.getStatusCode().value());
        assertSame(response,result.getBody());
    }
    @Test void mobilePasswordResetDelegatesAndConfirms() {
        ResetPasswordWithMobileOtpRequest request = mock(ResetPasswordWithMobileOtpRequest.class);
        var result = controller.resetPasswordWithMobileOtp(request);
        assertEquals(200,result.getStatusCode().value());
        assertTrue(result.getBody().get("message").contains("successfully reset"));
        verify(service).resetPasswordWithMobileOtp(request);
    }
    @Test void studentSignupPhoneSendAndVerifyDelegate() {
        User student = new User("Student", "student@example.test", "hash", "student", "active");
        student.setId(7);
        controller.sendSignupPhone(student);
        controller.verifySignupPhone(student,new OtpAuthController.PhoneCode("123456"));
        verify(service).sendSignupPhoneCode(7);
        verify(service).verifySignupPhone(7,"123456");
    }
}
