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
class CourseStructureServiceBatch237Test {

    @Test void updateWithoutOptionalFieldsPreservesModuleMetadata(){CourseRepository courses=mock(CourseRepository.class);CourseModuleRepository modules=mock(CourseModuleRepository.class);var s=new CourseStructureService(courses,modules,null,null,null);User u=new User();u.setId(1);u.setRole("admin");u.setAccountStatus("active");Course c=new Course();c.setId(237);c.setStatus(CourseStatus.DRAFT);CourseModule m=new CourseModule(c,"Old","Keep description",4);m.setId(2);when(courses.findById(237)).thenReturn(Optional.of(c));when(modules.findByIdAndCourseId(2,237)).thenReturn(Optional.of(m));when(modules.save(m)).thenReturn(m);CourseModuleRequest r=new CourseModuleRequest();r.setTitle(" New ");r.setDescription(null);r.setOrderIndex(0);s.updateModule(u,237,2,r);assertEquals("New",m.getTitle());assertEquals("Keep description",m.getDescription());assertEquals(4,m.getOrderIndex());verify(modules).save(m);}

}
