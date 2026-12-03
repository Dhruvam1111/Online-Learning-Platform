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
class AdminServiceBatch231Test {

    @Test void ascendingDirectoriesNormalizeBlankFilters(){UserRepository users=mock(UserRepository.class);CourseRepository courses=mock(CourseRepository.class);AdminService s=new AdminService(users,courses);var page=org.springframework.data.domain.PageRequest.of(0,10,org.springframework.data.domain.Sort.by("id").ascending());when(users.findUsersWithFilters(null,null,null,page)).thenReturn(org.springframework.data.domain.Page.empty(page));when(courses.findCoursesWithFilters(null,null,page)).thenReturn(org.springframework.data.domain.Page.empty(page));s.getUsers(" "," "," ",0,10,"id","asc");s.getCourses(" "," ",0,10,"id","asc");verify(users).findUsersWithFilters(null,null,null,page);verify(courses).findCoursesWithFilters(null,null,page);}

}
