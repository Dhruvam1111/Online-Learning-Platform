package com.olp.service.storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.io.*;
import java.time.Duration;
import org.springframework.web.multipart.MultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class S3ObjectStorageServiceBatch141Test {

    @Test void defaultBucketAndBlankRegionAreUsedForSignedUrl(){
        var storage=new S3ObjectStorageService(null,"  ",null,"key","secret",null,true,mock(LocalStorageService.class));
        assertTrue(storage.isConfigured());assertEquals("https://olp-storage.s3.us-east-1.amazonaws.com/folder/file",storage.getPublicUrl("/folder/file"));
        assertTrue(storage.generatePresignedDownloadUrl("folder/file",Duration.ofDays(10)).contains("X-Amz-Expires=604800"));
    }
    @Test void presignedUrlsOnExplicitStandardPortsRetainCorrectUri(){
        for(String endpoint:java.util.List.of("http://localhost:80","https://localhost:443","http://localhost:9001")){
            var storage=new S3ObjectStorageService("bucket","us-east-1",endpoint,"key","secret","",true,mock(LocalStorageService.class));
            var uri=java.net.URI.create(storage.generatePresignedUploadUrl("object",null,Duration.ofSeconds(25)));
            assertEquals(java.net.URI.create(endpoint).getPort(),uri.getPort());assertEquals("/bucket/object",uri.getPath());assertTrue(uri.getRawQuery().contains("X-Amz-Expires=25"));assertTrue(uri.getRawQuery().contains("X-Amz-Signature="));
        }
    }
    @Test void failingSourceStreamDelegatesToLocalStorage(){
        var local=mock(LocalStorageService.class);var storage=new S3ObjectStorageService("bucket","us-east-1","http://localhost:9001","key","secret","",true,local);
        InputStream stream=new InputStream(){@Override public int read() throws IOException {throw new IOException("read failed");}};
        when(local.upload("object",stream,5L," ")).thenReturn("local-object");
        assertEquals("local-object",storage.upload("object",stream,5L," "));verify(local).upload("object",stream,5L," ");
    }
    @Test void multipartReadFailurePreservesCause() throws IOException {
        var storage=new S3ObjectStorageService("bucket","us-east-1","","key","secret","",true,mock(LocalStorageService.class));
        MultipartFile file=mock(MultipartFile.class);IOException cause=new IOException("read failed");when(file.getInputStream()).thenThrow(cause);
        assertSame(cause,assertThrows(IllegalStateException.class,()->storage.upload("file",file)).getCause());
    }

}
