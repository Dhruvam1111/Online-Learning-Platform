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
class CourseCatalogServiceBatch155Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final LectureRepository lectures=mock(LectureRepository.class);
    final ReviewRepository reviews=mock(ReviewRepository.class);
    final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);
    final BookmarkRepository bookmarks=mock(BookmarkRepository.class);
    final CoursePricingService pricing=mock(CoursePricingService.class);
    final CourseCatalogService service=new CourseCatalogService(courses,lectures,reviews,bookmarks,enrollments,mock(UserRepository.class),null,null,pricing);
    Course course(){Course c=new Course();c.setId(9);c.setTitle("Networks");c.setStatus(CourseStatus.PUBLISHED);return c;}
    @Test void malformedAggregateRowsDoNotHideValidRows(){Course c=course();List<Integer> ids=List.of(9);when(lectures.countLecturesByCourseIds(ids)).thenReturn(Arrays.<Object[]>asList(null,new Object[]{9},new Object[]{"9",7},new Object[]{9,"bad"},new Object[]{9,4L}));when(reviews.findReviewStatsByCourseIds(ids)).thenReturn(Arrays.<Object[]>asList(null,new Object[]{9,1},new Object[]{"9",1,5},new Object[]{9,"bad","bad"}));PublicCourseResponse result=service.mapToPublicCourseResponses(List.of(c),null).get(0);assertEquals(4,result.getTotalLectures());assertEquals(0,result.getTotalReviews());assertEquals(4.8,result.getAverageRating(),0.0001);}
    @Test void nullBatchQueryResultsUseDefaults(){Course c=course();User u=new User();u.setId(7);List<Integer> ids=List.of(9);when(lectures.countLecturesByCourseIds(ids)).thenReturn(null);when(reviews.findReviewStatsByCourseIds(ids)).thenReturn(null);when(enrollments.findEnrolledCourseIds(7,ids)).thenReturn(null);when(bookmarks.findBookmarkedCourseIds(7,ids)).thenReturn(null);PublicCourseResponse result=service.mapToPublicCourseResponses(List.of(c),u).get(0);assertFalse(result.isEnrolled());assertFalse(result.isBookmarked());assertEquals(0,result.getTotalLectures());}
    @Test void unsavedCourseSkipsAggregateQueries(){Course c=new Course();c.setTitle("Draft");PublicCourseResponse result=service.mapToPublicCourseResponses(List.of(c),null).get(0);assertNull(result.getId());assertEquals("Draft",result.getTitle());verifyNoInteractions(lectures,reviews,enrollments,bookmarks);}
    @Test void paginatedBlankSearchUsesNullQuery(){var page=org.springframework.data.domain.PageRequest.of(0,10);when(courses.findPublishedCourses(isNull(),eq(page))).thenReturn(org.springframework.data.domain.Page.empty(page));assertTrue(service.getPublishedCourses("  ",null,page).isEmpty());verify(courses).findPublishedCourses(isNull(),eq(page));}

}
