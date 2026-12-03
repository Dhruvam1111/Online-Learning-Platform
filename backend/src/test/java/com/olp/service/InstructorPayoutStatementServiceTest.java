package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.ResourceNotFoundException;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class InstructorPayoutStatementServiceTest {
    private final InstructorPayoutStatementRepository statements = mock(InstructorPayoutStatementRepository.class);
    private final CourseRepository courses = mock(CourseRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final InstructorPayoutRepository payouts = mock(InstructorPayoutRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final WalletRepository locks = mock(WalletRepository.class);
    private final PaymentPolicyService policy = mock(PaymentPolicyService.class);
    private final FinancialGovernanceService governance = mock(FinancialGovernanceService.class);
    private final InstructorPayoutAccountService accounts = mock(InstructorPayoutAccountService.class);
    private final PaymentAuditService audit = mock(PaymentAuditService.class);
    private final PayoutStatementPdfRenderer pdf = mock(PayoutStatementPdfRenderer.class);
    private final InstructorPayoutStatementService service = new InstructorPayoutStatementService(statements, courses, payments, payouts, users, locks, policy, governance, accounts, audit, pdf);
    private final User instructor = user(7, "instructor");
    private final User admin = user(8, "admin");
    private static User user(int id, String role) {
        User u = new User("Test", "u" + id + "@example.com", "hash", role, "active");
        u.setId(id); return u;
    }
    private static BigDecimal money(String s) { return new BigDecimal(s); }
    @BeforeEach void setup() {
        when(policy.current()).thenReturn(Map.of("commissionRate", money("0.20")));
        when(governance.commissionTaxRate()).thenReturn(money("0.18"));
        when(governance.withholdingRate()).thenReturn(money("0.10"));
        when(statements.save(any(InstructorPayoutStatement.class))).thenAnswer(i -> {
            InstructorPayoutStatement s = i.getArgument(0); if (s.getId() == null) s.setId(99); return s;
        });
    }
    private PayoutStatementGenerateRequest month(String month) {
        PayoutStatementGenerateRequest r = new PayoutStatementGenerateRequest(); r.setMonth(month); return r;
    }
    private PayoutStatementGenerateRequest dates(String start, String end, String type) {
        PayoutStatementGenerateRequest r = new PayoutStatementGenerateRequest(); r.setStartDate(start); r.setEndDate(end); r.setPeriodType(type); return r;
    }
    private InstructorPayoutStatement oldStatement() {
        InstructorPayoutStatement s = new InstructorPayoutStatement(); s.setId(10); s.setInstructor(instructor);
        s.setStatementSeriesKey("I7-20261101_20261130"); s.setStatementNumber("STMT-2026-11-I7-V1");
        s.setVersionNumber(1); s.setIsLatest(true); s.setStatus("ISSUED"); s.setPeriodType("MONTHLY"); s.setPeriodLabel("2026-11");
        s.setPeriodStart(LocalDateTime.parse("2026-11-01T00:00:00")); s.setPeriodEnd(LocalDateTime.parse("2026-11-30T23:59:59"));
        s.setSha256Digest("digest"); return s;
    }
    @Test void resolvesAuthentication() {
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(null));
        Authentication a = mock(Authentication.class); assertThrows(AccessDeniedException.class, () -> service.resolveUser(a));
        when(a.isAuthenticated()).thenReturn(true); when(a.getPrincipal()).thenReturn(instructor);
        assertSame(instructor, service.resolveUser(a));
        when(a.getPrincipal()).thenReturn("email"); when(a.getName()).thenReturn("email");
        assertThrows(AccessDeniedException.class, () -> service.resolveUser(a));
        when(users.findByEmail("email")).thenReturn(Optional.of(instructor)); assertSame(instructor, service.resolveUser(a));
    }
    @Test void generatesEmptyMonthlyStatement() {
        var r = service.generateStatement(instructor, month("2026-11"));
        assertEquals("STMT-2026-11-I7-V1", r.getStatementNumber()); assertTrue(r.isImmutable()); assertTrue(r.isLatest());
        assertEquals(money("0.00"), r.getNetPayableAmount()); assertEquals(64, r.getSha256Digest().length());
        assertTrue(r.getCourseLineItems().isEmpty()); verify(locks).lockStudent(7);
        verify(audit).record(anyString(), eq("payout.statement.issued"), anyMap());
    }
    @Test void generatesStatementWithSalesRefundsAndPayouts() {
        Course c = new Course(instructor, "Networks", "Course"); c.setId(11);
        Payment p = new Payment(); p.setCourse(c); p.setAmount(money("100")); p.setWalletAmountUsed(money("20")); p.setPlatformFee(null);
        Payment refund = new Payment(); refund.setCourse(c); refund.setAmount(money("100")); refund.setRefundStatus("refunded"); refund.setRefundAmount(money("50")); refund.setPlatformFee(money("20"));
        Payment full = new Payment(); full.setCourse(c); full.setAmount(money("10")); full.setRefundStatus("refunded"); full.setRefundAmount(money("15"));
        when(courses.findByInstructorId(7)).thenReturn(List.of(c));
        when(payments.findConfirmedPaymentsForEarnings(eq(List.of(11)), any(), any())).thenReturn(List.of(p, refund, full));
        InstructorPayout paid = mock(InstructorPayout.class); when(paid.getPayoutDate()).thenReturn(LocalDateTime.parse("2026-11-10T00:00:00"));
        when(paid.getEffectiveStatus()).thenReturn("successful"); when(paid.getAmount()).thenReturn(money("20"));
        when(payouts.findByInstructorIdOrderByPayoutDateDesc(7)).thenReturn(List.of(paid, new InstructorPayout()));
        var r = service.generateStatement(instructor, month("2026-11"));
        assertEquals(money("230.00"), r.getGrossSales()); assertEquals(money("60.00"), r.getRefundsAmount());
        assertEquals(money("34.00"), r.getTotalCommission()); assertEquals(money("122.40"), r.getNetPayableAmount());
        assertEquals(money("20.00"), r.getPaidOutInPeriod()); assertEquals(1, r.getCourseLineItems().size());
    }
    @Test void customPeriodAndAdminScope() {
        var request = dates("2026-11-01", "2026-11-05T12:00:00", " quarterly "); request.setInstructorId(7);
        when(users.findById(7)).thenReturn(Optional.of(instructor));
        var r = service.generateStatement(admin, request);
        assertEquals("QUARTERLY", r.getPeriodType()); assertEquals("STMT-20261101-20261105-I7-V1", r.getStatementNumber());
        assertEquals("CUSTOM", service.generateStatement(instructor, dates("2026-11-01T01:00:00", "2026-11-03", null)).getPeriodType());
    }
    @Test void validatesPeriodAndPermissions() {
        assertThrows(AccessDeniedException.class, () -> service.generateStatement(user(1,"student"), month("2026-11")));
        assertThrows(IllegalArgumentException.class, () -> service.generateStatement(instructor, null));
        assertThrows(IllegalArgumentException.class, () -> service.generateStatement(instructor, month("bad")));
        for (var r : List.of(dates(null,"2026-11-02",null), dates("bad","2026-11-02",null), dates("2026-11-01","bad",null), dates("2026-11-03","2026-11-02",null), dates("2026-11-01","2026-11-02","WEEKLY")))
            assertThrows(IllegalArgumentException.class, () -> service.generateStatement(instructor,r));
        var other = month("2026-11"); other.setInstructorId(123);
        assertThrows(AccessDeniedException.class, () -> service.generateStatement(instructor,other));
        assertThrows(ResourceNotFoundException.class, () -> service.generateStatement(admin,other));
    }
    @Test void refusesDuplicateAndCreatesCorrection() {
        var old = oldStatement(); when(statements.findBySeriesKeyOrderByVersionDesc(old.getStatementSeriesKey())).thenReturn(List.of(old));
        assertThrows(IllegalStateException.class, () -> service.generateStatement(instructor,month("2026-11")));
        when(statements.findByIdWithUsers(10)).thenReturn(Optional.of(old));
        PayoutStatementCorrectionRequest r = new PayoutStatementCorrectionRequest();
        assertThrows(IllegalArgumentException.class, () -> service.correctStatement(instructor,10,r));
        r.setCorrectionReason("Correct amount"); r.setAdjustmentAmount(money("12.50"));
        assertThrows(AccessDeniedException.class, () -> service.correctStatement(instructor,10,r));
        var corrected = service.correctStatement(admin,10,r);
        assertEquals(2, corrected.getVersionNumber()); assertEquals(10, corrected.getSupersedesStatementId());
        assertEquals(money("12.50"), corrected.getNetPayableAmount()); assertFalse(old.getIsLatest()); assertEquals("SUPERSEDED",old.getStatus());
    }
    @Test void retrievesListsVersionsAndPdf() {
        var old = oldStatement(); when(statements.findByIdWithUsers(10)).thenReturn(Optional.of(old));
        when(statements.findBySeriesKeyOrderByVersionDesc(old.getStatementSeriesKey())).thenReturn(List.of(old));
        when(statements.findByInstructorIdOrderByPeriodDesc(7)).thenReturn(List.of(old));
        when(statements.findAllOrderByPeriodDesc()).thenReturn(List.of(old));
        assertEquals(10,service.getStatement(instructor,10).getId());
        assertEquals(1,service.getStatementVersions(admin,10).size());
        assertEquals(1L,service.listStatements(instructor,null,true,"monthly",0,10).get("totalElements"));
        assertEquals(0L,service.listStatements(admin,null,false,"CUSTOM",0,10).get("totalElements"));
        assertThrows(AccessDeniedException.class, () -> service.getStatement(user(9,"instructor"),10));
        assertThrows(ResourceNotFoundException.class, () -> service.getStatement(admin,999));
        assertThrows(IllegalArgumentException.class, () -> service.listStatements(admin,null,false,null,-1,10));
        assertThrows(AccessDeniedException.class, () -> service.listStatements(instructor,8,false,null,0,10));
        when(pdf.renderPdf(any())).thenReturn(new byte[]{1,2,3});
        var download = service.renderStatementPdf(instructor,10); assertArrayEquals(new byte[]{1,2,3},download.pdfBytes()); assertEquals("digest",download.sha256Digest());
    }
    @Test void invalidCommissionRateFallsBack() {
        when(policy.current()).thenReturn(Map.of("commissionRate","invalid"));
        assertEquals(money("0.20"),service.getCurrentAdminTaxRates().get("commissionRate"));
        when(policy.current()).thenReturn(Map.of()); assertEquals(money("0.20"),service.getCurrentAdminTaxRates().get("commissionRate"));
    }
}
