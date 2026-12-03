package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import java.util.*;
import java.time.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalStorageServiceBatch77Test {
    @TempDir java.nio.file.Path temp;
    @Test void missingFileAndNullUploadAreRejected() {
        LocalStorageService storage = new LocalStorageService(temp.toString());
        assertThrows(IllegalArgumentException.class, () -> storage.loadAsResource("missing.txt"));
        assertThrows(IllegalArgumentException.class, () -> storage.upload("x", (org.springframework.web.multipart.MultipartFile)null));
    }
    @Test void emptySigningKeyReportsConfigurationError() {
        LocalStorageService storage = new LocalStorageService(temp.toString(), "http://localhost:8080", "");
        assertThrows(IllegalStateException.class, () -> storage.generatePresignedDownloadUrl("x", Duration.ofMinutes(1)));
    }
    @Test void blockedDirectoryCannotBeUsedForUpload() throws Exception {
        java.nio.file.Files.writeString(temp.resolve("file"), "existing");
        LocalStorageService storage = new LocalStorageService(temp.toString());
        assertThrows(IllegalStateException.class, () -> storage.upload("file/child", new java.io.ByteArrayInputStream(new byte[]{1}),1,"application/octet-stream"));
        assertEquals("existing",java.nio.file.Files.readString(temp.resolve("file")));
    }
    @Test void nullPublicBaseUsesDefault() {
        LocalStorageService storage = new LocalStorageService(temp.toString(),null,"test-secret");
        assertEquals("http://localhost:8080/api/storage/files/doc.txt",storage.getPublicUrl("doc.txt"));
    }
}
