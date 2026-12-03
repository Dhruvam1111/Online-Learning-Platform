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
class ExamRandomizationServiceBatch228Test {

    @Test void previewUsesConfiguredAndExplicitSeedsAndSetCounts(){ExamRepository exams=mock(ExamRepository.class);ExamBlueprintRepository blueprints=mock(ExamBlueprintRepository.class);QuestionRepository questions=mock(QuestionRepository.class);var service=new ExamRandomizationService(exams,blueprints,questions,mock(CourseRepository.class),mock(CourseInstructorRepository.class),new com.fasterxml.jackson.databind.ObjectMapper());User admin=new User();admin.setRole("admin");admin.setId(1);Course c=new Course();c.setId(228);Exam e=new Exam();e.setId(229);e.setCourse(c);e.setTitle("Exam");e.setRandomSeed(123L);e.setTotalSets(3);when(exams.findById(229)).thenReturn(Optional.of(e));when(blueprints.findByExamIdOrderByOrderIndexAsc(229)).thenReturn(List.of(new ExamBlueprint(e,"Networks","EASY",1,java.math.BigDecimal.ONE,1)));Question q=new Question();q.setId(1);q.setQuestionText("Routing");when(questions.findByCourseIdAndTopicAndDifficulty(228,"Networks","EASY")).thenReturn(List.of(q));var configured=service.previewExamSets(admin,229,null,0);assertEquals(Long.valueOf(123),configured.getMasterSeed());assertEquals(Integer.valueOf(3),configured.getTotalSetsGenerated());var explicit=service.previewExamSets(admin,229,456L,1);assertEquals(Long.valueOf(456),explicit.getMasterSeed());assertEquals(Integer.valueOf(1),explicit.getTotalSetsGenerated());}

}
