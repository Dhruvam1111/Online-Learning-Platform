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
class InstructorPayoutHistoryServiceBatch238Test {

    @Test void absentDateFiltersAndMissingPaymentOrderAreHandled(){var s=new InstructorPayoutHistoryService(null,null,null,null,null);assertNull(org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"parseStartDate"," "));assertNull(org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"parseEndDate"," "));assertNull(org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"parseDateTimeOrNull"," "));assertEquals("PAYOUT-ORDER-E238",org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"syntheticEarningReference",mock(Payment.class),238));}

}
