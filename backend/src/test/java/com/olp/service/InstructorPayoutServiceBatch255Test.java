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
class InstructorPayoutServiceBatch255Test {

    @Test void unauthenticatedAdministratorCannotReadOrMutatePayouts(){var earnings=mock(InstructorEarningRepository.class);var s=new InstructorPayoutService(earnings);String reason="Verified dispute review";assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.getAllEarningsForAdmin(null));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.settleEarningPayout(null,255));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.haltEarningPayout(null,255,reason));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.unhaltEarningPayout(null,255,reason));verifyNoInteractions(earnings);}

}
