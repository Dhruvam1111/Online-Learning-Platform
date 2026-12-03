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

class ExamMonitoringServiceBatch85Test {

    private final ExamRepository exams=mock(ExamRepository.class);
    private final CourseRepository courses=mock(CourseRepository.class);
    private final CourseInstructorRepository instructors=mock(CourseInstructorRepository.class);
    private final ExamMonitoringService service=new ExamMonitoringService(exams,null,null,courses,instructors,null);
    @Test void nullClockRestoresUtcClock(){service.setClock(null);Clock c=(Clock)ReflectionTestUtils.getField(service,"clock");assertEquals(ZoneOffset.UTC,c.getZone());}
    @Test void missingExamCannotAcceptConsent(){when(exams.findById(5)).thenReturn(Optional.empty());assertThrows(ResourceNotFoundException.class,()->service.recordStudentConsent(mock(User.class),5,null));}
    @Test void missingCourseCannotBeManaged(){User u=mock(User.class);when(u.getRole()).thenReturn("instructor");when(courses.findById(5)).thenReturn(Optional.empty());assertThrows(ResourceNotFoundException.class,()->service.verifyCourseAssociation(5,u));}
    @Test void collaboratorCanManageCourse(){User u=mock(User.class);when(u.getRole()).thenReturn("instructor");when(u.getId()).thenReturn(1);Course c=mock(Course.class);when(courses.findById(5)).thenReturn(Optional.of(c));when(instructors.existsByCourseIdAndInstructorId(5,1)).thenReturn(true);assertDoesNotThrow(()->service.verifyCourseAssociation(5,u));}
}
