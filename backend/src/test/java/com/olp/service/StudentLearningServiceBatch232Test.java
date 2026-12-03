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
class StudentLearningServiceBatch232Test {

    @Test void legacyMaterialWithoutFilenameUsesTitleForViewAndDownload(){LectureMaterialRepository materials=mock(LectureMaterialRepository.class);EnrollmentCheckRepository enrollments=mock(EnrollmentCheckRepository.class);MaterialStorageService storage=mock(MaterialStorageService.class);JdbcTemplate jdbc=mock(JdbcTemplate.class);var s=new StudentLearningService(null,materials,null,enrollments,storage,jdbc);LectureMaterial m=new LectureMaterial();m.setLectureId(12);m.setTitle("Routing notes");m.setOriginalFilename(null);m.setFileUrl("notes.pdf");m.setIsDownloadable(true);when(materials.findById(13)).thenReturn(Optional.of(m));when(jdbc.query(eq("SELECT course_id FROM lectures WHERE id = ?"),org.mockito.ArgumentMatchers.<RowMapper<Integer>>any(),eq(12))).thenReturn(List.of(14));when(enrollments.isStudentEnrolled(1,14)).thenReturn(true);var resource=new org.springframework.core.io.ByteArrayResource(new byte[]{1});when(storage.loadMaterialAsResource("notes.pdf")).thenReturn(resource);assertEquals("Routing notes",s.downloadMaterial(1,13).getFilename());assertEquals("Routing notes",s.viewMaterial(1,13).getFilename());assertSame(resource,s.viewMaterial(1,13).getResource());}

}
