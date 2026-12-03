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
class CoursePreviewServiceBatch234Test {

    @Test void legacyMissingOutcomesAndQuizStatusUseSafeDefaults(){CourseRepository courses=mock(CourseRepository.class);QuizRepository quizzes=mock(QuizRepository.class);var s=new CoursePreviewService(courses,null,null,null,null,null,null,null,quizzes,null,null);Course c=mock(Course.class);when(c.getId()).thenReturn(234);when(c.getLearningOutcomesList()).thenReturn(null);when(courses.findById(234)).thenReturn(Optional.of(c));Quiz q=mock(Quiz.class);when(q.getId()).thenReturn(235);when(quizzes.findByCourseIdOrderByCreatedAtDesc(234)).thenReturn(List.of(q));User admin=new User();admin.setRole("admin");admin.setId(1);var result=s.previewCourseAsStudent(admin,234);assertTrue(result.getLearningOutcomes().isEmpty());assertEquals("DRAFT",result.getQuizzes().get(0).getStatus());}

}
