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
class InstructorPayoutHistoryServiceBatch245Test {

    @Test void legacySummaryCountsUnknownStatusAndMissingAmountAsPending(){var earnings=mock(InstructorEarningRepository.class);var s=new InstructorPayoutHistoryService(null,earnings,null,null,null);PayoutHistoryItemDto unknown=mock(PayoutHistoryItemDto.class);PayoutHistoryItemDto held=mock(PayoutHistoryItemDto.class);when(held.isDisputeActive()).thenReturn(true);when(held.getAmount()).thenReturn(java.math.BigDecimal.TEN);PayoutStatusSummaryDto result=org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"computeSummary",List.of(unknown,held),245);assertEquals(2,result.getTotalPayoutsCount());assertEquals(1,result.getPendingCount());assertEquals(1,result.getHeldCount());assertEquals(new java.math.BigDecimal("0.00"),result.getPendingAmount());assertEquals(new java.math.BigDecimal("10.00"),result.getHeldAmount());}

}
