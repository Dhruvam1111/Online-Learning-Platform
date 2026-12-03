package com.olp.service.storage;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ByteArrayResource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class S3ObjectStorageServiceBatch195Test {
    final LocalStorageService local=mock(LocalStorageService.class);
    final HttpClient client=mock(HttpClient.class);
    S3ObjectStorageService service(){try{HttpRequest.newBuilder(URI.create("http://localhost:1")).header("Host","localhost:1");}catch(IllegalArgumentException ex){Assumptions.assumeTrue(false,"JVM disallows explicit Host header");}S3ObjectStorageService s=new S3ObjectStorageService("bucket","us-east-1","http://localhost:1","test-key","test-secret","",true,local);org.springframework.test.util.ReflectionTestUtils.setField(s,"httpClient",client);return s;}
    @SuppressWarnings({"rawtypes","unchecked"}) void respond(int status,Object body) throws Exception {HttpResponse response=mock(HttpResponse.class);when(response.statusCode()).thenReturn(status);when(response.body()).thenReturn(body);doReturn(response).when(client).send(any(HttpRequest.class),any(HttpResponse.BodyHandler.class));}
    @Test void successfulUploadReturnsNormalizedKey() throws Exception {var s=service();respond(200,"OK");assertEquals("docs/file.txt",s.upload("docs/file.txt",new ByteArrayInputStream(new byte[]{1}),1,"text/plain"));verify(client).send(argThat(r->r.method().equals("PUT")&&r.headers().firstValue("Authorization").isPresent()),any());verifyNoInteractions(local);}
    @Test void failedUploadUsesFreshBytesInFallback() throws Exception {var s=service();respond(503,"Unavailable");when(local.upload(eq("docs/file.txt"),any(InputStream.class),eq(2L),isNull())).thenAnswer(i->{assertArrayEquals(new byte[]{1,2},((InputStream)i.getArgument(1)).readAllBytes());return "local-key";});assertEquals("local-key",s.upload("docs/file.txt",new ByteArrayInputStream(new byte[]{1,2}),2,null));}
    @Test void successfulDownloadReturnsCloudBytes() throws Exception {var s=service();respond(200,new byte[]{7,8});assertArrayEquals(new byte[]{7,8},s.loadAsResource("docs/file.txt").getInputStream().readAllBytes());verify(local,never()).loadAsResource(anyString());}
    @Test void unsuccessfulDownloadFallsBackToLocal() throws Exception {var s=service();respond(404,new byte[0]);ByteArrayResource fallback=new ByteArrayResource(new byte[]{9});when(local.loadAsResource("docs/file.txt")).thenReturn(fallback);assertSame(fallback,s.loadAsResource("docs/file.txt"));}
    @Test void existenceChecksBothCloudAndLocal() throws Exception {var s=service();respond(200,null);assertTrue(s.exists("docs/file.txt"));respond(404,null);when(local.exists("docs/file.txt")).thenReturn(true);assertTrue(s.exists("docs/file.txt"));verify(local).exists("docs/file.txt");}
    @Test void deletionAlsoRemovesLocalCopy() throws Exception {var s=service();respond(204,null);s.delete("docs/file.txt");verify(client).send(argThat(r->r.method().equals("DELETE")),any());verify(local).delete("docs/file.txt");}
}
