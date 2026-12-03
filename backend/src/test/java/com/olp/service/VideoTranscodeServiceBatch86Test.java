package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoTranscodeServiceBatch86Test {

    @org.junit.jupiter.api.io.TempDir java.nio.file.Path temp;
    private final VideoTranscodeService service=new VideoTranscodeService(null,null,null,null);
    @Test void temporaryDirectoryAndNestedFilesAreRemoved() throws Exception {
        var directory=java.nio.file.Files.createDirectory(temp.resolve("transcode"));
        var nested=java.nio.file.Files.createDirectory(directory.resolve("nested"));
        java.nio.file.Files.writeString(nested.resolve("segment.ts"),"segment");
        ReflectionTestUtils.invokeMethod(service,"deleteTempDir",directory);
        assertFalse(java.nio.file.Files.exists(directory));
        assertTrue(java.nio.file.Files.exists(temp));
    }
    @Test void missingTemporaryDirectoryIsSafe(){var path=temp.resolve("missing");assertDoesNotThrow(()->ReflectionTestUtils.invokeMethod(service,"deleteTempDir",path));assertFalse(java.nio.file.Files.exists(path));}
}
