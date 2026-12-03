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
class ExamServiceBatch162Test {

    final ExamRepository exams=mock(ExamRepository.class);final ExamBlueprintRepository blueprints=mock(ExamBlueprintRepository.class);final CourseRepository courses=mock(CourseRepository.class);final ExamService service=new ExamService(exams,mock(ExamQuestionRepository.class),mock(ExamAttemptRepository.class),courses,mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),mock(CoursePrerequisiteRepository.class),mock(CourseProgressService.class),mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class),blueprints,null);
    @Test void randomizedCreationSavesOrderedBlueprintsWithDefaults(){User admin=new User();admin.setId(1);admin.setRole("admin");admin.setAccountStatus("active");Course c=new Course();c.setId(2);when(courses.findById(2)).thenReturn(Optional.of(c));when(exams.save(any(Exam.class))).thenAnswer(i->{Exam e=i.getArgument(0);e.setId(3);return e;});ExamCreateRequest r=new ExamCreateRequest();r.setCourseId(2);r.setTitle("Exam");r.setStartWindow(LocalDateTime.of(2030,1,1,10,0));r.setEndWindow(r.getStartWindow().plusHours(1));r.setIsRandomized(true);r.setRandomSeed(99L);r.setTotalSets(3);ExamBlueprintItemDto a=new ExamBlueprintItemDto();a.setTopic(" Routing ");a.setQuestionCount(null);a.setMarksPerQuestion(null);ExamBlueprintItemDto b=new ExamBlueprintItemDto();b.setDifficulty(" HARD ");b.setQuestionCount(2);b.setMarksPerQuestion(java.math.BigDecimal.TEN);r.setBlueprints(List.of(a,b));var result=service.createExam(admin,r);assertTrue(result.getIsRandomized());assertEquals(99L,result.getRandomSeed());assertEquals(3,result.getTotalSets());ArgumentCaptor<ExamBlueprint> cap=ArgumentCaptor.forClass(ExamBlueprint.class);verify(blueprints,times(2)).save(cap.capture());var rows=cap.getAllValues();assertEquals("Routing",rows.get(0).getTopic());assertEquals(1,rows.get(0).getQuestionCount());assertEquals(0,java.math.BigDecimal.ONE.compareTo(rows.get(0).getMarksPerQuestion()));assertEquals(2,rows.get(1).getOrderIndex());assertEquals("HARD",rows.get(1).getDifficulty());assertEquals(2,rows.get(1).getQuestionCount());}

}
