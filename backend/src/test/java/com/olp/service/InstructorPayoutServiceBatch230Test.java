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
class InstructorPayoutServiceBatch230Test {

    @Test void invalidPaginationAndNonInstructorQuoteCannotReadLedger(){InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);var service=new InstructorPayoutService(earnings);User admin=new User();admin.setId(230);admin.setRole("admin");for(int[] pair:new int[][]{{1000001,20},{0,0},{0,201}})assertThrows(IllegalArgumentException.class,()->service.earningsPage(admin,pair[0],pair[1]));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.payoutQuote(admin));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->service.earningsPage(null,0,20));verifyNoInteractions(earnings);}

}
