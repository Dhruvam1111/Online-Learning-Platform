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
class SupplementaryMaterialServiceBatch171Test {

    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);final LectureRepository lectures=mock(LectureRepository.class);final MaterialStorageService storage=mock(MaterialStorageService.class);final VirusScanner scanner=mock(VirusScanner.class);final LessonRepository lessons=mock(LessonRepository.class);
    final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,lessons,mock(CourseModuleRepository.class),lectures,mock(CourseInstructorRepository.class),mock(UserRepository.class),storage,scanner,mock(ContentDeclarationService.class));
    User admin(){User u=new User();u.setId(31);u.setRole("admin");return u;}
    void lecture(){Course c=new Course();c.setId(32);Lecture l=new Lecture();l.setId(33);l.setCourse(c);when(lectures.findById(33)).thenReturn(Optional.of(l));}
    @Test void unreadableLectureMaterialFailsBeforeStorage() throws Exception {lecture();org.springframework.web.multipart.MultipartFile f=mock(org.springframework.web.multipart.MultipartFile.class);when(f.getInputStream()).thenThrow(new java.io.IOException("read failure"));var ex=assertThrows(RuntimeException.class,()->service.uploadMaterial(admin(),null,null,33,"Notes",f));assertEquals("Could not read file stream for virus scan",ex.getMessage());verify(storage,never()).storeMaterial(any());verifyNoInteractions(scanner,materials);}
    @Test void storageFailureAfterCleanScanDoesNotPersistMaterial() throws Exception {lecture();MockMultipartFile f=new MockMultipartFile("file","notes.pdf","application/pdf",new byte[]{1});when(scanner.scan(any(java.io.InputStream.class),eq("notes.pdf"))).thenReturn(VirusScanner.ScanResult.clean());when(storage.storeMaterial(f)).thenThrow(new java.io.IOException("disk full"));var ex=assertThrows(RuntimeException.class,()->service.uploadMaterial(admin(),null,null,33,"Notes",f));assertEquals("Failed to persist material file to storage",ex.getMessage());verifyNoInteractions(materials);}
    @Test void deletedMaterialCannotChangeDownloadPermissions(){LectureMaterial m=new LectureMaterial();m.setDeletedAt(LocalDateTime.of(2026,1,1,0,0));when(materials.findById(33)).thenReturn(Optional.of(m));assertEquals("Material not found with id: 33",assertThrows(ResourceNotFoundException.class,()->service.updateDownloadableStatus(admin(),33,true)).getMessage());verify(materials,never()).save(any());}

}
