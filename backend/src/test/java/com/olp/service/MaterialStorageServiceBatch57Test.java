package com.olp.service;

import com.olp.exception.ResourceNotFoundException;
import com.olp.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaterialStorageServiceBatch57Test {
    @TempDir Path root;

    @Test void missingFilenameAndExtensionAreRejected() {
        MaterialStorageService service = new MaterialStorageService(root.toString(), null);
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(null, "README");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.validateMaterial(file)).getMessage().contains("filename"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> service.validateMaterial(file)).getMessage().contains("extension"));
    }
    @Test void blankContentTypeIsAcceptedForAllowedExtension() {
        MaterialStorageService service = new MaterialStorageService(root.toString(), null);
        assertDoesNotThrow(() -> service.validateMaterial(new MockMultipartFile("file", "notes.TXT", " ", new byte[]{1})));
    }
    @Test void localOnlyStorageCanReadRelativePathAndDelete() throws Exception {
        MaterialStorageService service = new MaterialStorageService(root.toString(), null);
        byte[] data = {1,2,3};
        String path = service.storeMaterial(new MockMultipartFile("file", "my notes.txt", "text/plain", data));
        assertTrue(Path.of(path).getFileName().toString().endsWith("_my_notes.txt"));
        try (InputStream in = service.loadMaterialAsResource(Path.of(path).getFileName().toString()).getInputStream()) {
            assertArrayEquals(data, in.readAllBytes());
        }
        service.deleteMaterialFile(path);
        assertFalse(Files.exists(Path.of(path)));
        assertThrows(ResourceNotFoundException.class, () -> service.loadMaterialAsResource(path));
    }
    @Test void cloudFailureDoesNotLoseLocalCopy() throws Exception {
        ObjectStorageService storage = mock(ObjectStorageService.class);
        when(storage.upload(anyString(), any(InputStream.class), anyLong(), anyString())).thenThrow(new IllegalStateException("offline"));
        MaterialStorageService service = new MaterialStorageService(root.toString(), storage);
        String path = service.storeMaterial(new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{5}));
        assertArrayEquals(new byte[]{5}, Files.readAllBytes(Path.of(path)));
    }
    @Test void missingLocalFileCanBeLoadedFromCloudFallback() {
        ObjectStorageService storage = mock(ObjectStorageService.class);
        ByteArrayResource resource = new ByteArrayResource(new byte[]{2});
        when(storage.loadAsResource("remote.txt")).thenReturn(resource);
        MaterialStorageService service = new MaterialStorageService(root.toString(), storage);
        assertSame(resource, service.loadMaterialAsResource("remote.txt"));
    }
    @Test void initializationFailureAndBlankDeleteAreSafe() throws Exception {
        Path file = Files.createFile(root.resolve("not-directory"));
        ObjectStorageService storage = mock(ObjectStorageService.class);
        MaterialStorageService service = assertDoesNotThrow(() -> new MaterialStorageService(file.toString(), storage));
        service.deleteMaterialFile(" ");
        service.deleteMaterialFile(null);
        verifyNoInteractions(storage);
    }
    @Test void invalidDiskPathDoesNotEscapeDelete() {
        MaterialStorageService service = new MaterialStorageService(root.toString(), null);
        assertDoesNotThrow(() -> service.deleteMaterialFile("bad" + (char) 0 + "path"));
    }
}
