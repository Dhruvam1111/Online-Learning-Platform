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
class FileStorageServiceBatch147Test {

    @org.junit.jupiter.api.io.TempDir java.nio.file.Path root;
    @Test void nullFilenameUsesSafeDefault(){var s=new FileStorageService(root.toString());assertEquals("file",org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"sanitizeFileName",(Object)null));}
    @Test void destinationOutsideRootIsRejected(){var s=new FileStorageService(root.toString());var file=new MockMultipartFile("file","report.pdf","application/pdf",new byte[]{1});assertEquals("Invalid destination file path",assertThrows(IllegalArgumentException.class,()->org.springframework.test.util.ReflectionTestUtils.invokeMethod(s,"saveFileToDisk",file,root,"../outside.pdf","outside.pdf")).getMessage());assertFalse(java.nio.file.Files.exists(root.resolve("../outside.pdf").normalize()));}

}
