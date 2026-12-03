package com.olp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.file.Path;
import java.net.URI;
import java.net.MalformedURLException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MaterialStorageServiceBatch261Test {
    @TempDir Path dir;

    @Test void malformedResourceUriIsWrapped() {
        var service = new MaterialStorageService(dir.toString(), null);
        Path root = mock(Path.class);
        Path resolved = mock(Path.class);
        // Production resolves a Path, not a String.
        when(root.resolve(Path.of("file.txt"))).thenReturn(resolved);
        when(root.toAbsolutePath()).thenReturn(root);
        when(resolved.normalize()).thenReturn(resolved);
        when(resolved.toAbsolutePath()).thenReturn(resolved);
        when(resolved.startsWith(root)).thenReturn(true);
        when(resolved.toUri()).thenReturn(URI.create("unknown-storage-protocol:/file.txt"));
        ReflectionTestUtils.setField(service, "materialsLocation", root);
        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.loadMaterialAsResource("file.txt"));
        assertEquals("Invalid file path URI: file.txt", ex.getMessage());
        assertInstanceOf(MalformedURLException.class, ex.getCause());
    }
}
