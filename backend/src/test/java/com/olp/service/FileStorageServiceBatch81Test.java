package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FileStorageServiceBatch81Test {
    @TempDir java.nio.file.Path root;
    @Test void existingFilePreventsDirectoryInitializationWithoutThrowing() throws Exception {
        java.nio.file.Path file = java.nio.file.Files.createFile(root.resolve("not-directory"));
        assertDoesNotThrow(() -> new FileStorageService(file.toString(),null));
    }
    @Test void missingContentTypeRejected() {
        FileStorageService service = new FileStorageService(root.toString(),null);
        var image = new org.springframework.mock.web.MockMultipartFile("file","image.png",null,new byte[]{1});
        var pdf = new org.springframework.mock.web.MockMultipartFile("file","document.pdf",null,new byte[]{1});
        assertThrows(IllegalArgumentException.class, () -> service.validateProfilePicture(image));
        assertThrows(IllegalArgumentException.class, () -> service.validateCredentialFile(pdf));
        assertThrows(IllegalArgumentException.class, () -> service.validateProfilePicture(null));
        assertThrows(IllegalArgumentException.class, () -> service.validateCredentialFile(null));
    }
    @Test void nonemptyDirectoryDeletionFailureIsHandled() throws Exception {
        FileStorageService service = new FileStorageService(root.toString(),null);
        java.nio.file.Path dir = java.nio.file.Files.createDirectory(root.resolve("keep"));
        java.nio.file.Files.writeString(dir.resolve("file"),"data");
        assertDoesNotThrow(() -> service.deleteFile("keep"));
        assertTrue(java.nio.file.Files.exists(dir.resolve("file")));
    }
}
