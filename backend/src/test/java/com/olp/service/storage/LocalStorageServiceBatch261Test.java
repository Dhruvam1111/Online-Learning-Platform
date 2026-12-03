package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.file.Path;
import java.net.URI;
import java.net.MalformedURLException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LocalStorageServiceBatch261Test {

@TempDir Path dir;
@Test void malformedResourceUriIsWrapped() {
    var service = new LocalStorageService(dir.toString());
    Path root = mock(Path.class);
    Path resolved = mock(Path.class);
    when(root.resolve("file.txt")).thenReturn(resolved);
    when(root.toAbsolutePath()).thenReturn(root);
    when(resolved.normalize()).thenReturn(resolved);
    when(resolved.toAbsolutePath()).thenReturn(resolved);
    when(resolved.startsWith(root)).thenReturn(true);
    when(resolved.toUri()).thenReturn(URI.create("unknown-storage-protocol:/file.txt"));
    ReflectionTestUtils.setField(service, "rootLocation", root);
    var ex = assertThrows(IllegalArgumentException.class, () -> service.loadAsResource("file.txt"));
    assertInstanceOf(MalformedURLException.class, ex.getCause());
}

}
