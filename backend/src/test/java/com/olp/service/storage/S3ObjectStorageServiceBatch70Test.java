package com.olp.service.storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class S3ObjectStorageServiceBatch70Test {
    private final LocalStorageService local=mock(LocalStorageService.class);
    private final HttpClient client=mock(HttpClient.class);
    private S3ObjectStorageService service;
    @BeforeEach void setup() throws Exception {
        service=new S3ObjectStorageService("bucket","us-east-1","http://127.0.0.1:9000","test-key","test-secret","",true,local);
        ReflectionTestUtils.setField(service,"httpClient",client);
        when(client.send(any(HttpRequest.class),any())).thenThrow(new IOException("offline"));
    }
    @Test void uploadReadFailureFallsBackWithoutNetwork(){InputStream stream=new InputStream(){@Override public int read() throws IOException {throw new IOException("read failed");}};when(local.upload("file",stream,3L,null)).thenReturn("local-file");assertEquals("local-file",service.upload("file",stream,3L,null));verify(local).upload("file",stream,3L,null);}
    @Test void cloudUploadFailureFallsBack(){byte[] bytes={1,2,3};when(local.upload(eq("file"),any(InputStream.class),eq(3L),eq("text/plain"))).thenReturn("local-file");assertEquals("local-file",service.upload("file",new ByteArrayInputStream(bytes),3L,"text/plain"));verify(local).upload(eq("file"),any(InputStream.class),eq(3L),eq("text/plain"));}
    @Test void cloudDownloadFailureFallsBack(){ByteArrayResource resource=new ByteArrayResource(new byte[]{1});when(local.exists("file")).thenReturn(false);when(local.loadAsResource("file")).thenReturn(resource);assertSame(resource,service.loadAsResource("file"));}
    @Test void deleteStillRemovesLocalCopyAfterCloudFailure(){service.delete("file");verify(local).delete("file");}
    @Test void existenceCheckFallsBackAfterCloudFailure(){when(local.exists("file")).thenReturn(true);assertTrue(service.exists("file"));verify(local).exists("file");}
    @Test void authorizationSignatureIncludesQueryAndSignedHeaders(){ZonedDateTime now=ZonedDateTime.of(2026,1,1,0,0,0,0,ZoneOffset.UTC);String hash="00";String a=ReflectionTestUtils.invokeMethod(service,"buildAuthorizationHeader","GET",URI.create("http://127.0.0.1:9000/bucket/file"),"host","host:127.0.0.1:9000\n",hash,now);String b=ReflectionTestUtils.invokeMethod(service,"buildAuthorizationHeader","GET",URI.create("http://127.0.0.1:9000/bucket/file?x=1"),"host","host:127.0.0.1:9000\n",hash,now);assertTrue(a.matches("AWS4-HMAC-SHA256 Credential=test-key/20260101/us-east-1/s3/aws4_request, SignedHeaders=host, Signature=[0-9a-f]{64}"));assertNotEquals(a,b);}
    @Test void invalidHmacKeyIsReported(){assertThrows(IllegalStateException.class,()->ReflectionTestUtils.invokeMethod(service,"hmac",new byte[0],"data"));}
}
