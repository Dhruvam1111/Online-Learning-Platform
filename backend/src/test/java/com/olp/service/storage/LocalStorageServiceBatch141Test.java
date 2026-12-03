package com.olp.service.storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import java.time.Duration;
import org.springframework.web.multipart.MultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class LocalStorageServiceBatch141Test {

    @TempDir Path temp;
    @Test void failedRootCreationDoesNotHideUploadFailure() throws IOException {
        Path file=Files.writeString(temp.resolve("not-directory"),"existing");var storage=new LocalStorageService(file.toString());
        var error=assertThrows(IllegalStateException.class,()->storage.upload("child",new ByteArrayInputStream(new byte[]{1}),1,"text/plain"));assertInstanceOf(IOException.class,error.getCause());assertEquals("existing",Files.readString(file));
    }
    @Test void deletingNonEmptyDirectoryPreservesChildren() throws IOException {
        Path dir=Files.createDirectory(temp.resolve("folder"));Path child=Files.writeString(dir.resolve("child"),"data");var storage=new LocalStorageService(temp.toString());
        assertDoesNotThrow(()->storage.delete("folder"));assertEquals("data",Files.readString(child));
    }
    @Test void nullPublicBaseInPropertiesUsesDefault(){StorageProperties properties=new StorageProperties();properties.setUploadDir(temp.toString());properties.setPublicBaseUrl(null);var storage=new LocalStorageService(properties);assertEquals("http://localhost:8080/api/storage/files/test",storage.getPublicUrl("test"));}

}
