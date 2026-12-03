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
class InstructorCourseServiceBatch94Test {

    final CourseRepository courses=mock(CourseRepository.class);
    final InstructorCourseService service=new InstructorCourseService(courses,mock(UserRepository.class),null,null);
    CoursePrerequisiteRequest req(String type,Integer id,String title,String description) {
        CoursePrerequisiteRequest r=new CoursePrerequisiteRequest(); r.setType(type); r.setRequiredCourseId(id); r.setTitle(title); r.setDescription(description); return r;
    }
    void validate(CoursePrerequisiteRequest r,Integer self) {ReflectionTestUtils.invokeMethod(service,"validatePrerequisites",List.of(r),self);}
    @Test void rejectsLongPrerequisiteTitle() {assertThrows(IllegalArgumentException.class,()->validate(req("SKILL",null,"a".repeat(201),null),2));}
    @Test void rejectsLongPrerequisiteDescription() {assertThrows(IllegalArgumentException.class,()->validate(req("SKILL",null,"Java","a".repeat(501)),2));}
    @Test void rejectsNonpositiveCoursePrerequisite() {assertThrows(IllegalArgumentException.class,()->validate(req(null,0,null,null),2)); verifyNoInteractions(courses);}
    @Test void rejectsSelfPrerequisite() {assertThrows(IllegalArgumentException.class,()->validate(req("COURSE",2,null,null),2)); verifyNoInteractions(courses);}
    @Test void acceptsExistingOtherCourse() {Course c=new Course(); c.setId(3); when(courses.findById(3)).thenReturn(Optional.of(c)); assertDoesNotThrow(()->validate(req(null,3,null,null),2)); verify(courses).findById(3);}
    @Test void rejectsUnknownOtherCourse() {assertThrows(ResourceNotFoundException.class,()->validate(req("COURSE",3,null,null),2));}
    @Test void rejectsBlankSkillTitle() {assertThrows(IllegalArgumentException.class,()->validate(req("SKILL",null,"  ",null),2));}

}
