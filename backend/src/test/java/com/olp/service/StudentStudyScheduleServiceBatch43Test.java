package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentStudyScheduleServiceBatch43Test {
    @Mock UserRepository users;
    @Mock EnrollmentRepository enrollments;
    @Mock StudentScheduleEnrollmentRepository studentEnrollments;
    @Mock CourseRepository courses;
    @Mock StudentStudySessionRepository sessions;
    @Mock AssignmentRepository assignments;
    @Mock ExamRepository exams;
    @Mock QuizRepository quizzes;
    @Mock LectureRepository lectures;
    @Mock LectureProgressRepository lectureProgress;
    @Mock Authentication auth;

    private StudentStudyScheduleService service;
    private User student;
    private Course course;
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-12-02T18:00:00+05:30");
    private static final OffsetDateTime END = OffsetDateTime.parse("2026-12-02T19:00:00+05:30");

    @BeforeEach
    void setUp() {
        service = new StudentStudyScheduleService(users, enrollments, studentEnrollments, courses,
                sessions, assignments, exams, quizzes, lectures, lectureProgress,
                Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
        student = new User("Learner", "learner@test.com", "hash", "STUDENT");
        student.setId(12);
        course = new Course();
        course.setId(3);
        course.setTitle("Networking");
    }

    private void authenticated() {
        when(auth.isAuthenticated()).thenReturn(true);
        when(auth.getPrincipal()).thenReturn(student);
    }

    private void enrolled() {
        when(enrollments.existsByStudentIdAndCourseId(12, 3)).thenReturn(true);
        when(courses.findById(3)).thenReturn(Optional.of(course));
    }

    private StudySessionRequest request() {
        return new StudySessionRequest(3, "Revise routing", "Chapter 4", START, END);
    }

    private StudentStudySession existing() {
        StudentStudySession s = new StudentStudySession();
        s.setId(55);
        s.setStudent(student);
        s.setCourse(course);
        s.setTitle("Revise routing");
        s.setStartsAtUtc(LocalDateTime.of(2026, 12, 2, 12, 30));
        s.setEndsAtUtc(LocalDateTime.of(2026, 12, 2, 13, 30));
        return s;
    }



    @Test void emailAuthenticationResolvesStudent() {
        when(auth.isAuthenticated()).thenReturn(true); when(auth.getPrincipal()).thenReturn("learner@test.com");
        when(auth.getName()).thenReturn("learner@test.com"); when(users.findByEmail("learner@test.com")).thenReturn(Optional.of(student));
        assertSame(student, service.student(auth));
    }
    @Test void missingEmailUserReturnsUnauthorized() {
        when(auth.isAuthenticated()).thenReturn(true); when(auth.getPrincipal()).thenReturn("missing@test.com");
        when(auth.getName()).thenReturn("missing@test.com"); when(users.findByEmail("missing@test.com")).thenReturn(Optional.empty());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class, () -> service.student(auth)).getStatusCode());
    }
    @Test void updateOwnedSessionTrimsFields() {
        authenticated(); enrolled();
        StudentStudySession s = existing(); when(sessions.findByIdAndStudentId(55,12)).thenReturn(Optional.of(s));
        when(sessions.save(any(StudentStudySession.class))).thenAnswer(i -> i.getArgument(0));
        service.update(auth,55,new StudySessionRequest(3,"  New title  ","  Notes  ",START,END));
        assertEquals("New title",s.getTitle()); assertEquals("Notes",s.getNotes());
        verify(sessions).save(s);
    }
    @Test void invalidSessionFieldsRejectedBeforeRepositoryAccess() {
        authenticated();
        for (StudySessionRequest r : List.of(new StudySessionRequest(3," ",null,START,END),new StudySessionRequest(3,"x".repeat(201),null,START,END),new StudySessionRequest(3,"Title","x".repeat(4001),START,END),new StudySessionRequest(3,"Title",null,START,START.plusHours(9)))) {
            assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ResponseStatusException.class,()->service.create(auth,r)).getStatusCode());
        }
        verifyNoInteractions(sessions,enrollments);
    }
    @Test void listRejectsTooWideOrReversedDateRange() {
        authenticated();
        assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ResponseStatusException.class,()->service.list(auth,START,START.plusDays(121))).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,assertThrows(ResponseStatusException.class,()->service.list(auth,END,START)).getStatusCode());
        verifyNoInteractions(sessions);
    }
    @Test void defaultConstructorStillAuthenticates() {
        authenticated();
        var normal = new StudentStudyScheduleService(users,enrollments,studentEnrollments,courses,sessions,assignments,exams,quizzes,lectures,lectureProgress);
        assertSame(student,normal.student(auth));
    }

}
