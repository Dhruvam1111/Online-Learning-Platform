package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentStudyScheduleServiceBatch78Test {
    private final UserRepository users = mock(UserRepository.class);
    private final StudentStudyScheduleService service = new StudentStudyScheduleService(users,mock(EnrollmentRepository.class),
            mock(StudentScheduleEnrollmentRepository.class),mock(CourseRepository.class),mock(StudentStudySessionRepository.class),
            mock(AssignmentRepository.class),mock(ExamRepository.class),mock(QuizRepository.class),mock(LectureRepository.class),mock(LectureProgressRepository.class));
    private Authentication authenticatedStudent() {
        User u = new User("Student","s@example.com","hash","student","active"); u.setId(3);
        Authentication auth = mock(Authentication.class); when(auth.isAuthenticated()).thenReturn(true); when(auth.getPrincipal()).thenReturn(u); return auth;
    }
    @Test void malformedAuthenticationIsRejected() {
        Authentication auth = mock(Authentication.class); when(auth.isAuthenticated()).thenReturn(true);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.student(auth));
        assertEquals(401,ex.getStatusCode().value());
    }
    @Test void invalidRequestFieldsAreRejected() {
        Authentication auth = authenticatedStudent(); OffsetDateTime start = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        OffsetDateTime end = start.plusHours(1);
        for (StudySessionRequest req : List.of(new StudySessionRequest(null,"Review",null,start,end),
                new StudySessionRequest(1,null,null,start,end), new StudySessionRequest(1," ",null,start,end),
                new StudySessionRequest(1,"x".repeat(201),null,start,end), new StudySessionRequest(1,"Review",null,null,end),
                new StudySessionRequest(1,"Review",null,start,null), new StudySessionRequest(1,"Review","x".repeat(4001),start,end))) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.create(auth,req));
            assertEquals(400,ex.getStatusCode().value());
        }
    }
    @Test void sessionsOutsideAllowedDurationAreRejected() {
        Authentication auth = authenticatedStudent(); OffsetDateTime start = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        for (OffsetDateTime end : List.of(start.plusMinutes(14),start.plusHours(8).plusMinutes(1))) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.create(auth,new StudySessionRequest(1,"Review",null,start,end)));
            assertEquals(400,ex.getStatusCode().value());
        }
    }
    @Test void listRejectsMissingAndExcessiveDates() {
        Authentication auth = authenticatedStudent(); OffsetDateTime start = OffsetDateTime.parse("2026-12-01T10:00:00Z");
        assertThrows(ResponseStatusException.class, () -> service.list(auth,null,start));
        assertThrows(ResponseStatusException.class, () -> service.list(auth,start,null));
        assertThrows(ResponseStatusException.class, () -> service.list(auth,start,start.plusDays(121)));
    }
}
