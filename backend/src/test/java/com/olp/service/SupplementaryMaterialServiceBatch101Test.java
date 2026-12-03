package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class SupplementaryMaterialServiceBatch101Test {

    final LectureRepository lectures=mock(LectureRepository.class);final UserRepository users=mock(UserRepository.class);final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,mock(LessonRepository.class),mock(CourseModuleRepository.class),lectures,mock(CourseInstructorRepository.class),users,mock(MaterialStorageService.class),mock(VirusScanner.class),mock(ContentDeclarationService.class));
    User admin(){User u=new User();u.setRole("admin");u.setId(1);return u;}
    @Test void legacyLectureResolvesCourse(){LectureMaterial m=new LectureMaterial();m.setLectureId(7);Course c=new Course();Lecture l=new Lecture();l.setCourse(c);when(lectures.findById(7)).thenReturn(Optional.of(l));assertSame(c,ReflectionTestUtils.invokeMethod(service,"resolveCourseFromMaterial",m));}
    @Test void nullMaterialIdOrLessonIdRejected(){User a=admin();assertThrows(IllegalArgumentException.class,()->service.removeMaterial(a,null));assertThrows(IllegalArgumentException.class,()->service.reorderMaterialsInLesson(a,null,List.of(1)));verifyNoInteractions(materials);}
    @Test void authenticationRequiresPrincipal(){assertThrows(AccessDeniedException.class,()->service.resolveUser(null));Authentication a=mock(Authentication.class);assertThrows(AccessDeniedException.class,()->service.resolveUser(a));verifyNoInteractions(users);}
    @Test void courseAndInstructorAreRequiredForAccess(){assertThrows(ResourceNotFoundException.class,()->ReflectionTestUtils.invokeMethod(service,"assertInstructorAccess",null,admin()));assertThrows(AccessDeniedException.class,()->ReflectionTestUtils.invokeMethod(service,"assertInstructorAccess",new Course(),null));}

}
