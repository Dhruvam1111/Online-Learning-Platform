package com.olp.service;

import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InstructorEarningsSummaryServiceTest {
    private final PaymentRepository payments=mock(PaymentRepository.class);
    private final InstructorEarningRepository earnings=mock(InstructorEarningRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final CourseInstructorRepository coInstructors=mock(CourseInstructorRepository.class);
    private final UserRepository users=mock(UserRepository.class);
    private final InstructorEarningsSummaryService service=new InstructorEarningsSummaryService(payments,earnings,courses,coInstructors,null,null,null,users);
    private final User teacher=new User("Teacher","teacher@example.com","hash","instructor","active");
    private final Course course=new Course(teacher,"Networks","Description");
    @BeforeEach void setup(){ teacher.setId(7); course.setId(3); when(courses.findById(3)).thenReturn(Optional.of(course)); }
    private Payment payment(int id,String refundStatus,String refund){
        Payment p=new Payment("order-"+id,null,course,new BigDecimal("100"),"INR");
        p.setId(id); p.setCreatedAt(LocalDateTime.of(2026,1,id,12,0)); p.setRefundStatus(refundStatus);
        p.setRefundAmount(new BigDecimal(refund)); return p;
    }
    private void givenPayments(Payment... list){ when(payments.findConfirmedPaymentsForEarnings(eq(Set.of(3)),isNull(),isNull())).thenReturn(List.of(list)); }
    @Test void resolvesUserOrRejectsMissingAuthentication(){
        Authentication auth=mock(Authentication.class);
        assertThrows(InvalidCredentialsException.class,()->service.resolveUser(null));
        assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn(teacher); assertSame(teacher,service.resolveUser(auth));
        when(auth.getPrincipal()).thenReturn("teacher@example.com"); when(auth.getName()).thenReturn("teacher@example.com");
        assertThrows(InvalidCredentialsException.class,()->service.resolveUser(auth));
        when(users.findByEmail("teacher@example.com")).thenReturn(Optional.of(teacher)); assertSame(teacher,service.resolveUser(auth));
    }
    @ParameterizedTest @CsvSource({"ALL,MONTH","TODAY,DAY","7D,DAY","30D,DAY","90D,WEEK","MTD,DAY","QTD,WEEK","YTD,MONTH","1Y,MONTH"})
    void periodDefaultsWithoutCourses(String period,String group){
        var result=service.getEarningsSummary(teacher,null,period,null,null,null);
        assertEquals(period,result.getPeriod()); assertEquals(group,result.getGroupBy()); assertEquals(0,result.getConfirmedTransactionsCount());
        verifyNoInteractions(payments);
    }
    @Test void customDateRangeAndGroup(){
        var result=service.getEarningsSummary(teacher,null,null,"2026-01-01","2026-01-31","day");
        assertEquals("CUSTOM",result.getPeriod()); assertEquals("DAY",result.getGroupBy()); assertEquals("2026-01-01",result.getStartDate()); assertEquals("2026-01-31",result.getEndDate());
    }
    @Test void rejectsInvalidInputsAndAccess(){
        assertThrows(InvalidCredentialsException.class,()->service.getEarningsSummary(null,null,null,null,null,null));
        User student=new User("S","s@example.com","hash","student","active"); student.setId(8);
        assertThrows(AccessDeniedException.class,()->service.getEarningsSummary(student,null,null,null,null,null));
        assertThrows(ResourceNotFoundException.class,()->service.getEarningsSummary(teacher,99,null,null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsSummary(teacher,null,"bad",null,null,null));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsSummary(teacher,null,null,null,null,"bad"));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsSummary(teacher,null,null,"2026-02-01","2026-01-01",null));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsSummary(teacher,null,null,"bad",null,null));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsTransactions(teacher,null,null,null,null,-1,10));
        assertThrows(IllegalArgumentException.class,()->service.getEarningsTransactions(teacher,null,null,null,null,0,201));
    }
    @Test void computesSalesRefundsAndNetEarnings(){
        Payment normal=payment(1,"none","0"), refunded=payment(2,"refunded","0"), partial=payment(3,"refunded","25"), pending=payment(4,"pending","50");
        givenPayments(normal,refunded,partial,pending);
        var result=service.getEarningsSummary(teacher,3,"ALL",null,null,"DAY");
        assertEquals(new BigDecimal("400.00"),result.getTotalSales());
        assertEquals(new BigDecimal("125.00"),result.getTotalRefunds()); assertEquals(new BigDecimal("50.00"),result.getPendingRefunds());
        assertEquals(new BigDecimal("220.00"),result.getNetEarnings()); assertEquals(4,result.getConfirmedTransactionsCount());
        assertEquals(2,result.getRefundedTransactionsCount()); assertEquals(1,result.getCourseBreakdowns().size()); assertEquals(4,result.getPeriodSeries().size());
    }
    @Test void recordedFeeWalletAndPayoutStatusAreRespected(){
        Payment p=payment(1,null,"0"); p.setWalletAmountUsed(new BigDecimal("20")); p.setPlatformFee(new BigDecimal("30"));
        givenPayments(p); InstructorEarning e=new InstructorEarning(); e.setPayment(p); e.setPayoutStatus("paid");
        when(earnings.findByCourseIdOrderByCreatedAtDesc(3)).thenReturn(List.of(e));
        var result=service.getEarningsSummary(teacher,3,"ALL",null,null,"WEEK");
        assertEquals(new BigDecimal("120.00"),result.getTotalSales()); assertEquals(new BigDecimal("90.00"),result.getNetEarnings()); assertEquals(new BigDecimal("90.00"),result.getPaidOutAmount());
        e.setPayoutStatus("halted"); assertEquals(new BigDecimal("90.00"),service.getEarningsSummary(teacher,3,null,null,null,null).getHaltedAmount());
    }
    @Test void transactionLedgerPaginatesAndHandlesEmptyScope(){
        var empty=service.getEarningsTransactions(teacher,null,null,null,null,0,10);
        assertEquals(List.of(),empty.get("transactions"));
        givenPayments(payment(1,null,"0"),payment(2,"refunded","50"));
        var result=service.getEarningsTransactions(teacher,3,"ALL",null,null,1,1);
        assertEquals(2,result.get("totalElements")); assertEquals(2,result.get("totalPages")); assertEquals(1,((List<?>)result.get("transactions")).size());
        var beyond=service.getEarningsTransactions(teacher,3,"ALL",null,null,9,1);
        assertEquals(List.of(),beyond.get("transactions"));
    }
}
