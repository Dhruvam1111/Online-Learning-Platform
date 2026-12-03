package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class StorageBranchBatch265Test {

@TempDir Path dir;
@Test void filenameExtensionRejectsNullAndExtensionlessNames() {
    var service = new FileStorageService(dir.toString(), null);
    assertThrows(IllegalArgumentException.class, () -> service.validateProfilePicture(
            new MockMultipartFile("file", "avatar", "image/png", new byte[]{1})));
}
@Test void missingMimeTypeAllowsValidMaterialExtension() {
    var service = new MaterialStorageService(dir.toString(), null);
    assertDoesNotThrow(() -> service.validateMaterial(
            new MockMultipartFile("file", "notes.txt", null, new byte[]{1})));
}

}
