package com.olp.service;
import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupplementaryMaterialServiceBatch74Test {
private final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
private final LessonRepository lessons=mock(LessonRepository.class);
private final CourseModuleRepository modules=mock(CourseModuleRepository.class);
private final LectureRepository lectures=mock(LectureRepository.class);
private final LectureProgressRepository lectureProgress=mock(LectureProgressRepository.class);
private final LessonProgressRepository lessonProgress=mock(LessonProgressRepository.class);
private final CourseCompletionCriteriaRepository criteria=mock(CourseCompletionCriteriaRepository.class);
private final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,lessons,modules,lectures,null,null,null,null,null,lectureProgress,lessonProgress,criteria);
@Test void detectsExistingLessonAndLectureProgress() {
    LectureMaterial m=new LectureMaterial(); m.setLessonId(5);
    when(lessonProgress.existsByLessonId(5)).thenReturn(true);
    assertEquals(Boolean.TRUE,ReflectionTestUtils.invokeMethod(service,"hasStudentProgress",m));
    when(lessonProgress.existsByLessonId(5)).thenReturn(false);
    when(lectureProgress.existsByLectureId(5)).thenReturn(true);
    assertEquals(Boolean.TRUE,ReflectionTestUtils.invokeMethod(service,"hasStudentProgress",m));
    m.setLessonId(null);m.setLectureId(6);when(lectureProgress.existsByLectureId(6)).thenReturn(true);
    assertEquals(Boolean.TRUE,ReflectionTestUtils.invokeMethod(service,"hasStudentProgress",m));
}
@Test void missingProgressAndNullMaterialReturnFalse() {
    assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(service,"hasStudentProgress",(Object)null));
    LectureMaterial m=new LectureMaterial();m.setLessonId(5);m.setLectureId(6);
    assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(service,"hasStudentProgress",m));
}
@Test void criteriaLookupFailureDoesNotBlockMaterialRemovalWarning() {
    when(criteria.findByCourseId(10)).thenThrow(new IllegalStateException("database unavailable"));
    assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(service,"checkCompletionCriteriaWarning",10,5));
    assertEquals(Boolean.FALSE,ReflectionTestUtils.invokeMethod(service,"checkCompletionCriteriaWarning",null,5));
}
@Test void resolvesModuleWhenLessonIsMissing() {
    LectureMaterial m=new LectureMaterial();m.setLessonId(5);m.setModuleId(6);
    Course c=new Course();c.setId(10); CourseModule module=new CourseModule(c,"Module",null,1);
    when(lessons.findById(5)).thenReturn(Optional.empty());when(modules.findById(6)).thenReturn(Optional.of(module));
    assertSame(c,ReflectionTestUtils.invokeMethod(service,"resolveCourseFromMaterial",m));
}
@Test void rejectsIncompleteMaterialHierarchy() {
    LectureMaterial m=new LectureMaterial();m.setLessonId(5);when(lessons.findById(5)).thenReturn(Optional.of(new Lesson()));
    assertThrows(ResourceNotFoundException.class,()->ReflectionTestUtils.invokeMethod(service,"resolveCourseFromMaterial",m));
}
}
