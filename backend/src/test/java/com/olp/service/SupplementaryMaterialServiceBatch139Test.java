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
class SupplementaryMaterialServiceBatch139Test {

    final LectureRepository lectures=mock(LectureRepository.class);
    final LectureMaterialRepository materials=mock(LectureMaterialRepository.class);
    final MaterialStorageService storage=mock(MaterialStorageService.class);
    final SupplementaryMaterialService service=new SupplementaryMaterialService(materials,mock(LessonRepository.class),mock(CourseModuleRepository.class),lectures,mock(CourseInstructorRepository.class),mock(UserRepository.class),storage,mock(VirusScanner.class),mock(ContentDeclarationService.class));
    @Test void missingLectureCannotReceiveMaterial(){User admin=new User();admin.setId(1);admin.setRole("admin");when(lectures.findById(9)).thenReturn(Optional.empty());var file=new MockMultipartFile("file","notes.txt","text/plain",new byte[]{1});assertEquals("Lecture not found with id: 9",assertThrows(ResourceNotFoundException.class,()->service.uploadMaterial(admin,null,null,9,"Notes",file)).getMessage());verify(lectures).findById(9);verifyNoInteractions(storage,materials);}

}
