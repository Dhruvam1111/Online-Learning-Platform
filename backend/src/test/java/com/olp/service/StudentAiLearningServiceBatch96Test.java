package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class StudentAiLearningServiceBatch96Test {

    final CourseRepository courses=mock(CourseRepository.class);final EnrollmentRepository enrollments=mock(EnrollmentRepository.class);final LectureRepository lectures=mock(LectureRepository.class);final AiLearningQueryRepository logs=mock(AiLearningQueryRepository.class);final LessonRepository lessons=mock(LessonRepository.class);
    final StudentAiLearningService service=new StudentAiLearningService(courses,enrollments,lectures,mock(LectureMaterialRepository.class),mock(QuestionRepository.class),mock(QuizAttemptAnswerRepository.class),mock(ExamAttemptRepository.class),logs,null,lessons,null,null);
    final User student=new User();final Course course=new Course();
    void setup(){student.setId(1);student.setRole("student");course.setId(2);course.setTitle("Networks");when(courses.findById(2)).thenReturn(Optional.of(course));when(enrollments.existsByStudentIdAndCourseId(1,2)).thenReturn(true);}
    @Test void pdfReadFailureIsReportedBeforeAiCall() throws IOException {setup();MultipartFile file=mock(MultipartFile.class);when(file.isEmpty()).thenReturn(false);when(file.getBytes()).thenThrow(new IOException("broken"));IllegalArgumentException ex=assertThrows(IllegalArgumentException.class,()->service.askAssistantWithPdf(student,2,"Explain",null,null,file));assertTrue(ex.getMessage().contains("broken"));verifyNoInteractions(logs);}
    @Test void missingLectureInCourseRejected(){setup();assertThrows(ResourceNotFoundException.class,()->service.askAssistantWithPdf(student,2,"Explain",9,null,null));verifyNoInteractions(logs);}
    @Test void missingLessonRejected(){setup();assertThrows(ResourceNotFoundException.class,()->service.askAssistantWithPdf(student,2,"Explain",null,9,null));verifyNoInteractions(logs);}
    @Test void lessonFallbackLogsTrimmedQuestion(){setup();Lesson lesson=new Lesson();lesson.setId(9);lesson.setTitle("Routing");lesson.setContent("Routing connects networks");when(lessons.findById(9)).thenReturn(Optional.of(lesson));when(logs.save(any(AiLearningQuery.class))).thenAnswer(inv->{AiLearningQuery q=inv.getArgument(0);q.setId(17);return q;});RagAskResponse r=service.askAssistantWithPdf(student,2,"  Explain routing  ",null,9,new MockMultipartFile("file","notes.pdf","application/pdf",new byte[]{1,2}));assertEquals("DETERMINISTIC_FALLBACK",r.getMode());assertEquals("Routing",r.getContextTitle());assertEquals("Explain routing",r.getQuestion());assertEquals(17,r.getQueryId().intValue());verify(logs).save(any(AiLearningQuery.class));}

}
