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
class ExamServiceBatch224Test {

    final ExamRepository exams=mock(ExamRepository.class);final ExamAttemptRepository attempts=mock(ExamAttemptRepository.class);final CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);final CourseProgressService progress=mock(CourseProgressService.class);
    final ExamService service=new ExamService(exams,mock(ExamQuestionRepository.class),attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),prerequisites,progress,mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class),null,null);
    final User student=new User();final Exam exam=new Exam();final Course course=new Course();final Course required=new Course();
    void setup(){student.setId(224);student.setRole("student");course.setId(225);required.setId(226);exam.setId(227);exam.setCourse(course);exam.setRequireEnrollment(false);exam.setRequirePrerequisites(true);exam.setMaxAttempts(2);exam.setMinProgressPercentage(java.math.BigDecimal.ZERO);LocalDateTime now=LocalDateTime.of(2030,1,1,12,0);service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));exam.setStartWindow(now.minusHours(1));exam.setEndWindow(now.plusHours(1));when(exams.findById(227)).thenReturn(Optional.of(exam));}
    @Test void completedCourseAndSkillPrerequisiteDoNotBlockExam(){setup();when(prerequisites.findByCourseIdOrderByIdAsc(225)).thenReturn(List.of(new CoursePrerequisite(course,"SKILL",null,"Skill",null),new CoursePrerequisite(course,"COURSE",null,"Missing reference",null),new CoursePrerequisite(course,"COURSE",required,"Required course",null)));CourseProgressResponse p=new CourseProgressResponse();p.setPercentage(100);when(progress.getCourseProgress(224,226)).thenReturn(p);assertTrue(service.checkEligibility(student,227).getIsEligible());verify(progress).getCourseProgress(224,226);}
    @Test void prerequisiteAtNinetyNinePercentRemainsIncomplete(){setup();when(prerequisites.findByCourseIdOrderByIdAsc(225)).thenReturn(List.of(new CoursePrerequisite(course,"COURSE",required,"Required course",null)));CourseProgressResponse p=new CourseProgressResponse();p.setPercentage(99);when(progress.getCourseProgress(224,226)).thenReturn(p);var result=service.checkEligibility(student,227);assertFalse(result.getIsEligible());assertEquals("PREREQUISITE_UNMET",result.getDenialReason());}
    @Test void absentOptionalWindowsDoNotBlockExam(){setup();exam.setRequirePrerequisites(false);exam.setStartWindow(null);exam.setEndWindow(null);exam.setMaxAttempts(null);assertTrue(service.checkEligibility(student,227).getIsEligible());}

}
