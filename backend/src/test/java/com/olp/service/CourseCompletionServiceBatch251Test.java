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
class CourseCompletionServiceBatch251Test {

    @Test void optionalNullMandatoryQuizEntryDoesNotRejectValidCourseQuiz(){
        var quizzes=mock(QuizRepository.class);var service=new CourseCompletionService(null,null,null,null,null,null,null,null,null,quizzes,null,null,null);
        Quiz quiz=new Quiz();quiz.setId(251);when(quizzes.findByCourseIdOrderByCreatedAtDesc(250)).thenReturn(List.of(quiz));
        CourseCompletionCriteriaRequest request=new CourseCompletionCriteriaRequest();request.setMandatoryQuizIds(Arrays.asList(null,251));
        assertDoesNotThrow(()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validateCriteriaRequest",250,request));
        request.setMandatoryQuizIds(Arrays.asList(null,999));assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(service,"validateCriteriaRequest",250,request));
    }

}
