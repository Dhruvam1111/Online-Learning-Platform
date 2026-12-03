package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CourseSubmissionServiceBatch84Test {

    private final CourseRepository courses=mock(CourseRepository.class);
    private final CourseSubmissionService service=new CourseSubmissionService(courses,null,null,null,null,null,null);
    private User admin(){ User u=mock(User.class); when(u.getRole()).thenReturn("admin"); return u; }
    @Test void nullCourseCannotBeSubmitted(){assertThrows(IllegalArgumentException.class,()->service.validateCourseForSubmission(null));}
    @Test void historyRequiresCourseId(){assertThrows(IllegalArgumentException.class,()->service.getSubmissionHistory(admin(),null));verifyNoInteractions(courses);}
    @Test void historyOfMissingCourseReturnsNotFound(){when(courses.findById(5)).thenReturn(Optional.empty());assertThrows(ResourceNotFoundException.class,()->service.getSubmissionHistory(admin(),5));}
    @Test void whitespaceDescriptionIsRejected(){Course c=mock(Course.class);when(c.getTitle()).thenReturn("Algorithms");when(c.getDescription()).thenReturn("  ");assertThrows(IllegalArgumentException.class,()->service.validateCourseForSubmission(c));}
}
