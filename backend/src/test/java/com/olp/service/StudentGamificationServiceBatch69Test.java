package com.olp.service;
import com.olp.entity.StudentGamification;
import com.olp.repository.GamificationPointLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;

class StudentGamificationServiceBatch69Test {
    private final GamificationPointLogRepository log=mock(GamificationPointLogRepository.class);
    private final StudentGamificationService service=new StudentGamificationService(null,log,null,null,null,null,null,null,null,null);
    @Test void defaultActivityPointsCoverEveryActivity() {
        String[] activity={"LECTURE_COMPLETED","QUIZ_PASSED","EXAM_PASSED","COURSE_COMPLETED","DISCUSSION_POST","ASSIGNMENT_SUBMITTED","DAILY_LOGIN","unknown",null};
        int[] points={10,25,50,150,15,20,5,5,5};
        for(int i=0;i<activity.length;i++) assertEquals(points[i],(Integer)ReflectionTestUtils.invokeMethod(service,"computePoints",(Object)activity[i]));
    }
    @Test void challengeProgressOnlyIncrementsForMatchingActivity() {
        StudentGamification g=new StudentGamification(); g.setCurrentStreakDays(4);
        String[][] cases={{"COMPLETE_LESSONS","LECTURE_COMPLETED"},{"PASS_QUIZZES","QUIZ_PASSED"},{"QUIZ_PASS","QUIZ_PASSED"},{"PASS_EXAMS","EXAM_PASSED"},{"SUBMIT_ASSIGNMENTS","ASSIGNMENT_SUBMITTED"},{"DISCUSSION_POSTS","DISCUSSION_POST"}};
        for(String[] c:cases){assertEquals(1,increment(c[0],c[1],10,g));assertEquals(0,increment(c[0],"DAILY_LOGIN",10,g));}
        assertEquals(0,increment(null,"DAILY_LOGIN",10,g)); assertEquals(0,increment("EARN_POINTS",null,10,g));
        assertEquals(0,increment("EARN_POINTS","DAILY_LOGIN",-5,g)); assertEquals(10,increment("EARN_POINTS","DAILY_LOGIN",10,g)); assertEquals(4,increment("STREAK_DAYS","DAILY_LOGIN",10,g)); assertEquals(0,increment("other","DAILY_LOGIN",10,g));
    }
    private int increment(String target,String activity,int points,StudentGamification g){return ReflectionTestUtils.invokeMethod(service,"computeChallengeIncrement",target,activity,points,g);}
    @Test void metricValuesUseCorrectActivityCounters() {
        StudentGamification g=new StudentGamification();g.setTotalPoints(25);g.setCurrentStreakDays(3);
        when(log.countByStudentAndActivityType(7,"QUIZ_PASSED")).thenReturn(2L);
        when(log.countByStudentAndActivityType(7,"EXAM_PASSED")).thenReturn(1L);
        when(log.countByStudentAndActivityType(7,"LECTURE_COMPLETED")).thenReturn(5L);
        String[] types={"POINTS","STREAK_DAYS","QUIZZES_PASSED","EXAMS_PASSED","LECTURES_COMPLETED","other",null}; long[] values={25,3,2,1,5,0,0};
        for(int i=0;i<types.length;i++) assertEquals(values[i],(Long)ReflectionTestUtils.invokeMethod(service,"resolveMetricValue",7,g,types[i]));
    }
    @Test void malformedBadgeCriteriaIsTreatedAsEmpty() {
        assertEquals(List.of(),ReflectionTestUtils.invokeMethod(service,"parseBadgeCriteria","{invalid"));
        assertEquals(List.of(),ReflectionTestUtils.invokeMethod(service,"parseBadgeCriteria","[]"));
        assertEquals("Learner #1000",ReflectionTestUtils.invokeMethod(StudentGamificationService.class,"defaultPseudonym",(Object)null));
    }
}
