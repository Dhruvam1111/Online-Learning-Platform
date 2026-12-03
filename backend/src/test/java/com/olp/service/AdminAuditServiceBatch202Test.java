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
class AdminAuditServiceBatch202Test {

    @Test void ascendingAuditSortAndTrimmedFiltersArePassedToRepository(){AdminAuditLogRepository repo=mock(AdminAuditLogRepository.class);AdminAuditService s=new AdminAuditService(repo,mock(UserRepository.class));when(repo.findWithFilters(eq(7),eq("EDIT"),eq("COURSE"),isNull(),isNull(),eq("math"),any(org.springframework.data.domain.Pageable.class))).thenReturn(org.springframework.data.domain.Page.empty());assertTrue(s.getAuditLogs(7," EDIT "," COURSE ",null,null," math ",0,10," createdAt ","ASC").getContent().isEmpty());var cap=ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);verify(repo).findWithFilters(eq(7),eq("EDIT"),eq("COURSE"),isNull(),isNull(),eq("math"),cap.capture());assertTrue(cap.getValue().getSort().getOrderFor("createdAt").isAscending());}

}
