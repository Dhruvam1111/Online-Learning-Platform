package com.olp.service;

import com.olp.dto.*;
import com.olp.entity.*;
import com.olp.exception.*;
import com.olp.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.context.ApplicationEventPublisher;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.ByteArrayResource;
import java.nio.file.*;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

class FileStorageServiceBatch49CoverageTest {
    @TempDir Path root;
    @Test void localCredentialRoundTrip() throws Exception {
        var service = new FileStorageService(root.toString(), null);
        byte[] bytes = {1,2,3};
        String key = service.storeCredential(7, new MockMultipartFile("file", "../my file.pdf", "application/pdf", bytes));
        assertTrue(key.startsWith("credentials/7/"));
        assertTrue(key.endsWith("my_file.pdf"));
        try (var in = service.loadFileAsResource(key).getInputStream()) { assertArrayEquals(bytes,in.readAllBytes()); }
        service.deleteFile(key);
        assertFalse(Files.exists(root.resolve(key)));
        assertThrows(IllegalArgumentException.class, () -> service.loadFileAsResource(key));
    }
    @Test void localProfileImageRoundTrip() throws Exception {
        var service = new FileStorageService(root.toString(), null);
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2,2,BufferedImage.TYPE_INT_RGB), "png", bytes);
        String key = service.storeProfilePicture(3, new MockMultipartFile("file", "photo.png", "image/png", bytes.toByteArray()));
        assertTrue(key.startsWith("profile-pictures/3/"));
        assertArrayEquals(bytes.toByteArray(), Files.readAllBytes(root.resolve(key)));
    }
    @Test void invalidCredentialMimeAndMissingExtensionRejected() {
        var service = new FileStorageService(root.toString(), null);
        assertThrows(IllegalArgumentException.class, () -> service.validateCredentialFile(new MockMultipartFile("file","a.pdf","text/plain",new byte[]{1})));
        assertThrows(IllegalArgumentException.class, () -> service.validateCredentialFile(new MockMultipartFile("file","file","application/pdf",new byte[]{1})));
    }
    @Test void imageReadFailureIsReported() throws Exception {
        var service = new FileStorageService(root.toString(), null);
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("a.png");
        when(file.getContentType()).thenReturn("image/png");
        when(file.getInputStream()).thenThrow(new IOException("broken"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.validateProfilePicture(file)).getMessage().contains("Failed to read"));
    }
    @Test void pathOutsideRootIsRejectedAndNotDeleted() throws Exception {
        Path upload = root.resolve("uploads");
        var service = new FileStorageService(upload.toString(), null);
        Path outside = Files.writeString(root.resolve("outside.txt"), "keep");
        assertThrows(IllegalArgumentException.class, () -> service.loadFileAsResource("../outside.txt"));
        service.deleteFile("../outside.txt");
        assertEquals("keep", Files.readString(outside));
        assertDoesNotThrow(() -> service.deleteFile(null));
        assertDoesNotThrow(() -> service.deleteFile(" "));
    }
    @Test void diskWriteFailureIsReported() throws Exception {
        var service = new FileStorageService(root.toString(), null);
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("a.pdf");
        when(file.getContentType()).thenReturn("application/pdf");
        when(file.getInputStream()).thenThrow(new IOException("broken"));
        assertThrows(IllegalStateException.class, () -> service.storeCredential(7,file));
    }
    @Test void missingLocalFileFallsBackToObjectStorage() {
        var storage = mock(ObjectStorageService.class);
        var service = new FileStorageService(root.toString(), storage);
        var resource = new ByteArrayResource(new byte[]{1});
        when(storage.loadAsResource("remote.pdf")).thenReturn(resource);
        assertSame(resource, service.loadFileAsResource("remote.pdf"));
        verify(storage).loadAsResource("remote.pdf");
    }

}
