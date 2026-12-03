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
class CourseSubmissionServiceBatch231Test {

    @Test void detachedCourseUsesNestedContentWhenRepositoriesUnavailable(){CourseSubmissionService s=new CourseSubmissionService(null,null,null,null,null,null,null);Course c=new Course();c.setTitle("Networks");c.setDescription("Routing and transport");c.setPrice(java.math.BigDecimal.TEN);c.setStatus(CourseStatus.DRAFT);CourseModule m=new CourseModule();CourseSection sec=new CourseSection();sec.setLessons(List.of(new Lesson()));m.setSections(List.of(sec));c.setModules(List.of(m));assertDoesNotThrow(()->s.validateCourseForSubmission(c));sec.setLessons(null);assertThrows(IllegalStateException.class,()->s.validateCourseForSubmission(c));m.setSections(null);assertThrows(IllegalStateException.class,()->s.validateCourseForSubmission(c));c.setModules(null);assertThrows(IllegalStateException.class,()->s.validateCourseForSubmission(c));}

}
