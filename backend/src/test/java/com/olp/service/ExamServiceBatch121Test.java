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
class ExamServiceBatch121Test {

    final ExamRepository exams=mock(ExamRepository.class);
    final CourseRepository courses=mock(CourseRepository.class);
    final ExamQuestionRepository links=mock(ExamQuestionRepository.class);
    final ExamBlueprintRepository blueprints=mock(ExamBlueprintRepository.class);
    final QuestionRepository questions=mock(QuestionRepository.class);
    final ExamService service=new ExamService(exams,links,mock(ExamAttemptRepository.class),courses,mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(CoursePrerequisiteRepository.class),mock(CourseProgressService.class),questions,mock(UserRepository.class),mock(ApplicationEventPublisher.class),blueprints,null);
    User user(String role){User u=new User();u.setId(1);u.setRole(role);u.setAccountStatus("active");return u;}
    ExamCreateRequest request(){ExamCreateRequest r=new ExamCreateRequest();r.setCourseId(2);r.setTitle("Exam");r.setStartWindow(LocalDateTime.of(2030,1,1,10,0));r.setEndWindow(r.getStartWindow().plusHours(2));return r;}
    @Test void missingCoursePreventsCreation(){when(courses.findById(2)).thenReturn(Optional.empty());assertEquals("Course not found: 2",assertThrows(ResourceNotFoundException.class,()->service.createExam(user("admin"),request())).getMessage());verifyNoInteractions(exams);}
    @Test void missingQuestionPreventsLinkCreation(){Course c=new Course();c.setId(2);when(courses.findById(2)).thenReturn(Optional.of(c));when(exams.save(any(Exam.class))).thenAnswer(i->i.getArgument(0));when(questions.findById(9)).thenReturn(Optional.empty());ExamCreateRequest r=request();r.setQuestionIds(List.of(9));assertEquals("Question not found: 9",assertThrows(ResourceNotFoundException.class,()->service.createExam(user("admin"),r)).getMessage());verifyNoInteractions(links);}
    @Test void missingExamCannotBeUpdated(){assertEquals("Exam not found: 9",assertThrows(ResourceNotFoundException.class,()->service.updateExam(user("admin"),9,null)).getMessage());verify(exams,never()).save(any());}
    @Test void missingExamCannotBeStarted(){assertEquals("Exam not found: 9",assertThrows(ResourceNotFoundException.class,()->service.startExam(user("student"),9)).getMessage());}
    @Test void missingExamCannotCheckEligibility(){assertEquals("Exam not found: 9",assertThrows(ResourceNotFoundException.class,()->service.checkEligibility(user("student"),9)).getMessage());}
    @Test void missingCourseCannotAuthorizeInstructor(){assertEquals("Course not found: 9",assertThrows(ResourceNotFoundException.class,()->service.verifyCourseAssociation(9,user("instructor"))).getMessage());}
    @Test void blueprintIsMappedToResponse(){Exam exam=new Exam();exam.setId(3);ExamBlueprint bp=new ExamBlueprint(exam,"Algebra","EASY",2,java.math.BigDecimal.ONE,1);when(blueprints.findByExamIdOrderByOrderIndexAsc(3)).thenReturn(List.of(bp));ExamResponse response=service.mapToExamResponse(exam,LocalDateTime.of(2030,1,1,10,0));assertEquals(1,response.getBlueprints().size());assertEquals("Algebra",response.getBlueprints().get(0).getTopic());}

}
