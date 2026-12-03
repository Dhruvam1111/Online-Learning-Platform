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
class PaymentServiceBatch247Test {

    @Test void legacyCatalogUsesAllKeywordAndIdTiers(){Course c=mock(Course.class);when(c.getPrice()).thenReturn(null);String[] titles={"AI","Deep Learning","Java","Backend","SQL","Postgres","Unclassified"};int[] prices={899,899,799,799,699,699,499};for(int i=0;i<titles.length;i++){when(c.getTitle()).thenReturn(titles[i]);assertEquals(java.math.BigDecimal.valueOf(prices[i]),PaymentService.catalogPrice(c),titles[i]);}when(c.getTitle()).thenReturn(null);for(int id:new int[]{4,5,2,99}){when(c.getId()).thenReturn(id);assertEquals(java.math.BigDecimal.valueOf(id==4?899:id==5?799:id==2?699:499),PaymentService.catalogPrice(c));}}
    @Test void adminPaginationRejectsAllOutOfRangeInputs(){var s=new PaymentService(null,null,null,null,null,null,null,null);User admin=new User();admin.setRole("admin");for(int[] p:new int[][]{{-1,1},{1000001,1},{0,0},{0,201}}){assertThrows(IllegalArgumentException.class,()->s.transactionsPage(admin,p[0],p[1]));}assertThrows(org.springframework.security.access.AccessDeniedException.class,()->s.transactionsPage(null,0,10));}
    @Test void receiptDeliveryFailureDoesNotUndoSettlement(){PaymentRepository payments=mock(PaymentRepository.class);EnrollmentRepository enrollments=mock(EnrollmentRepository.class);EmailService email=mock(EmailService.class);var s=new PaymentService(payments,mock(CourseRepository.class),enrollments,mock(InstructorEarningRepository.class),mock(CouponService.class),email,mock(InvoiceService.class),mock(UserRepository.class));User student=new User();student.setId(247);student.setEmail("student@example.test");student.setName("Student");Course c=new Course();c.setId(248);c.setTitle("Networks");Payment p=new Payment("order247",student,c,java.math.BigDecimal.TEN,"INR");p.setId(249);p.setPaymentId("payment247");doThrow(new IllegalStateException("SMTP unavailable")).when(email).sendPaymentSuccessEmail(anyString(),anyString(),anyString(),anyString(),anyString(),nullable(String.class),any(java.math.BigDecimal.class),nullable(String.class),nullable(String.class));org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"processSuccessfulSettlement",p,student);assertEquals("success",p.getStatus());verify(payments).save(p);verify(enrollments).save(any(Enrollment.class));verify(email).sendPaymentSuccessEmail(eq(student.getEmail()),eq(student.getName()),eq(c.getTitle()),eq(p.getOrderId()),eq(p.getPaymentId()),nullable(String.class),any(java.math.BigDecimal.class),isNull(),isNull());}

}
