package com.olp.config;

import com.olp.entity.User;
import com.olp.service.PaymentAuditService;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.olp.repository.EnrollmentRepository;

class PaymentAccessEvidenceConfigBatch35Test {
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/courses/12/progress");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final Object handler = new Object();
    private HandlerInterceptor interceptor;

    @BeforeEach void setup() {
        SecurityContextHolder.clearContext();
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        when(registry.addInterceptor(any(HandlerInterceptor.class))).thenAnswer(i -> new InterceptorRegistration(i.getArgument(0)));
        new PaymentAccessEvidenceConfig(enrollments, audit).addInterceptors(registry);
        var capture = ArgumentCaptor.forClass(HandlerInterceptor.class);
        verify(registry).addInterceptor(capture.capture());
        interceptor = capture.getValue();
    }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private void login(String role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(7);
        when(user.getRole()).thenReturn(role);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, null));
    }
    private void complete(Exception exception) throws Exception { interceptor.afterCompletion(request, response, handler, exception); }
    @Test void failedResponseIgnored() throws Exception { response.setStatus(403); complete(null); verifyNoInteractions(enrollments, audit); }
    @Test void exceptionIgnored() throws Exception { complete(new IllegalStateException()); verifyNoInteractions(enrollments, audit); }
    @Test void anonymousIgnored() throws Exception { complete(null); verifyNoInteractions(enrollments, audit); }
    @Test void nonUserPrincipalIgnored() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("student", null));
        complete(null); verifyNoInteractions(enrollments, audit);
    }
    @Test void instructorIgnored() throws Exception { login("instructor"); complete(null); verifyNoInteractions(enrollments, audit); }
    @Test void unrelatedPathIgnored() throws Exception { login("student"); request.setRequestURI("/api/courses/12"); complete(null); verifyNoInteractions(enrollments, audit); }
    @Test void oversizedCourseIdIgnored() throws Exception { login("student"); request.setRequestURI("/api/courses/999999999999/progress"); complete(null); verifyNoInteractions(enrollments, audit); }
    @Test void unenrolledStudentNotRecorded() throws Exception { login("student"); complete(null); verify(enrollments).existsByStudentIdAndCourseId(7,12); verifyNoInteractions(audit); }
    @Test void enrolledStudentRecorded() throws Exception {
        login("student"); when(enrollments.existsByStudentIdAndCourseId(7,12)).thenReturn(true);
        complete(null);
        verify(audit).record(startsWith("access-"), eq("course.access"), eq(Map.of("studentId",7,"courseId",12,"method","GET","path","/api/courses/12/progress","status",200)));
    }
}
