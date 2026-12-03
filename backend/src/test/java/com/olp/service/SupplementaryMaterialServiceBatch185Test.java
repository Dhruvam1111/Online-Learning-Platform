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
class SupplementaryMaterialServiceBatch185Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);final LectureRepository lectures=mock(LectureRepository.class);final LessonRepository lessons=mock(LessonRepository.class);final MaterialStorageService storage=mock(MaterialStorageService.class);final VirusScanner scanner=mock(VirusScanner.class);final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,lessons,mock(CourseModuleRepository.class),lectures,mock(CourseInstructorRepository.class),mock(UserRepository.class),storage,scanner,mock(ContentDeclarationService.class));
    User admin(){User u=new User();u.setId(184);u.setRole("admin");return u;}
    void setup(){Course c=new Course();c.setId(185);Lecture l=new Lecture();l.setId(186);l.setCourse(c);LectureMaterial m=new LectureMaterial();m.setId(187);m.setLectureId(186);m.setFileUrl("old.pdf");when(lectures.findById(186)).thenReturn(Optional.of(l));when(materials.findById(187)).thenReturn(Optional.of(m));CourseModule mod=new CourseModule();mod.setCourse(c);CourseSection section=new CourseSection();section.setModule(mod);Lesson lesson=new Lesson();lesson.setId(188);lesson.setSection(section);when(lessons.findById(188)).thenReturn(Optional.of(lesson));}
    @Test void unreadableReplacementLeavesOriginalFileIntact() throws Exception {setup();var file=mock(org.springframework.web.multipart.MultipartFile.class);when(file.getInputStream()).thenThrow(new java.io.IOException("read failure"));assertEquals("Could not read file stream for virus scan",assertThrows(RuntimeException.class,()->service.replaceMaterialFile(admin(),187,file)).getMessage());verify(storage,never()).deleteMaterialFile(any());verify(materials,never()).save(any());}
    @Test void replacementStorageFailureDoesNotSaveMetadata() throws Exception {setup();var file=new MockMultipartFile("file","replacement.pdf","application/pdf",new byte[]{1});when(scanner.scan(any(java.io.InputStream.class),eq("replacement.pdf"))).thenReturn(VirusScanner.ScanResult.clean());when(storage.storeMaterial(file)).thenThrow(new java.io.IOException("disk failure"));assertEquals("Failed to persist replacement material file to storage",assertThrows(RuntimeException.class,()->service.replaceMaterialFile(admin(),187,file)).getMessage());verify(storage).deleteMaterialFile("old.pdf");verify(materials,never()).save(any());}
    @Test void reorderRejectsNullMaterialId(){setup();assertEquals("Material ID in reorder list cannot be null",assertThrows(IllegalArgumentException.class,()->service.reorderMaterialsInLesson(admin(),188,Arrays.asList(187,null))).getMessage());verify(materials,never()).save(any());}

}
