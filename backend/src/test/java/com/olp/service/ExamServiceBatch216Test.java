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
class ExamServiceBatch216Test {

    @Test void blueprintDrivenAttemptStoresSeedAndGeneratedQuestionOrder(){
        ExamRepository exams=mock(ExamRepository.class); ExamAttemptRepository attempts=mock(ExamAttemptRepository.class); ExamBlueprintRepository blueprints=mock(ExamBlueprintRepository.class); ExamRandomizationService randomizer=mock(ExamRandomizationService.class);
        ExamService service=new ExamService(exams,mock(ExamQuestionRepository.class),attempts,mock(CourseRepository.class),mock(CourseInstructorRepository.class),mock(EnrollmentRepository.class),null,null,mock(QuestionRepository.class),mock(UserRepository.class),mock(ApplicationEventPublisher.class),blueprints,randomizer);
        LocalDateTime now=LocalDateTime.of(2030,1,1,12,0); service.setClock(Clock.fixed(now.toInstant(ZoneOffset.UTC),ZoneOffset.UTC));
        User student=new User();student.setId(1);student.setRole("student");Course c=new Course();c.setId(2);Exam exam=new Exam();exam.setId(3);exam.setCourse(c);exam.setTitle("Exam");exam.setRequireEnrollment(false);exam.setRequirePrerequisites(false);exam.setDurationMinutes(30);exam.setStartWindow(now.minusHours(1));exam.setEndWindow(now.plusHours(1));exam.setMaxMarks(java.math.BigDecimal.TEN);exam.setIsRandomized(true);exam.setRandomSeed(42L);exam.setTotalSets(2);
        ExamBlueprint bp=new ExamBlueprint(exam,"Networks","EASY",1,java.math.BigDecimal.ONE,1);var item=new ExamQuestionItemDto(7,4,"Question","MULTIPLE_CHOICE","[\"A\",\"B\"]",java.math.BigDecimal.ONE,1);
        when(exams.findById(3)).thenReturn(Optional.of(exam));when(blueprints.findByExamIdOrderByOrderIndexAsc(3)).thenReturn(List.of(bp));when(randomizer.generateSingleSet(eq(exam),eq(List.of(bp)),eq("SET_A"),eq(10050L))).thenReturn(new ExamSetVariantDto("SET_A",10050L,java.math.BigDecimal.ONE,1,List.of(item)));
        when(randomizer.shuffleOptions(item.getOptionsJson(),10054L)).thenReturn(new ExamRandomizationService.ShuffledOptionsResult("[\"B\",\"A\"]",List.of(1,0)));when(attempts.save(any(ExamAttempt.class))).thenAnswer(i->{ExamAttempt a=i.getArgument(0);a.setId(9);return a;});
        var result=service.startExam(student,3);assertEquals(9,result.getAttemptId());assertEquals("SET_A",result.getSetLabel());assertEquals("[\"B\",\"A\"]",result.getQuestions().get(0).getOptionsJson());verify(attempts).save(argThat(a->"4".equals(a.getQuestionOrder())&&a.getRandomSeed()==10050L));
    }

}
