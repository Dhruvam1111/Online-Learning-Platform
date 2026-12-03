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
class LectureContextPyramidServiceBatch120Test {

    @Test void deletedLessonCannotAssembleContext(){LessonRepository lessons=mock(LessonRepository.class);LectureNotesDocumentRepository notes=mock(LectureNotesDocumentRepository.class);CoursePrerequisiteRepository prerequisites=mock(CoursePrerequisiteRepository.class);LectureContextPyramidService service=new LectureContextPyramidService(lessons,notes,prerequisites);when(lessons.findById(4)).thenReturn(Optional.empty());assertEquals("Lesson not found with id: 4",assertThrows(IllegalArgumentException.class,()->service.assembleContextPyramid(4,null,null,null,5,false)).getMessage());verifyNoInteractions(notes,prerequisites);}

}
