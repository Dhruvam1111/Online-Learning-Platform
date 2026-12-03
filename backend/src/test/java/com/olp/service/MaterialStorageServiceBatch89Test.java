package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.core.io.Resource;
import java.nio.file.*;

class MaterialStorageServiceBatch89Test {

    @TempDir Path temp;
    @Test void blankMimeTypeAcceptedForValidExtension() {
        MaterialStorageService service=new MaterialStorageService(temp.toString(),null);
        MockMultipartFile file=new MockMultipartFile("file","notes.pdf"," ",new byte[]{1});
        assertDoesNotThrow(() -> service.validateMaterial(file));
    }
    @Test void readableMaterialOnDiskIsReturned() throws Exception {
        MaterialStorageService service=new MaterialStorageService(temp.toString(),null);
        Path file=temp.resolve("materials").resolve("notes.pdf");
        Files.write(file,new byte[]{1,2,3});
        Resource resource=service.loadMaterialAsResource("notes.pdf");
        try (var input=resource.getInputStream()) { assertArrayEquals(new byte[]{1,2,3},input.readAllBytes()); }
    }

}
