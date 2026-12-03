package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StoragePropertiesBatch36Test {
    @Test void outerPropertiesRoundTrip() {
        StorageProperties p = new StorageProperties();
        assertEquals("local",p.getProvider()); assertEquals("uploads",p.getUploadDir()); assertEquals("",p.getPublicBaseUrl()); assertNotNull(p.getS3());
        p.setProvider("r2"); p.setUploadDir("test-dir"); p.setPublicBaseUrl("https://example.test");
        var s3 = new StorageProperties.S3Properties(); p.setS3(s3);
        assertEquals("r2",p.getProvider()); assertEquals("test-dir",p.getUploadDir()); assertEquals("https://example.test",p.getPublicBaseUrl()); assertSame(s3,p.getS3());
    }
    @Test void s3PropertiesRoundTrip() {
        var p = new StorageProperties.S3Properties();
        assertEquals("us-east-1",p.getRegion()); assertTrue(p.isPathStyleAccess());
        p.setBucketName("bucket"); p.setRegion("eu-west-1"); p.setEndpoint("https://storage.example.test"); p.setAccessKey("test-key"); p.setSecretKey("test-secret"); p.setPathStyleAccess(false); p.setPublicBaseUrl("https://cdn.example.test");
        assertEquals("bucket",p.getBucketName()); assertEquals("eu-west-1",p.getRegion()); assertEquals("https://storage.example.test",p.getEndpoint()); assertEquals("test-key",p.getAccessKey()); assertEquals("test-secret",p.getSecretKey()); assertFalse(p.isPathStyleAccess()); assertEquals("https://cdn.example.test",p.getPublicBaseUrl()); assertTrue(p.isConfigured());
    }
    @Test void rejectsMissingAndBlankCredentials() {
        var p = new StorageProperties.S3Properties();
        assertFalse(p.isConfigured()); p.setBucketName(null); assertFalse(p.isConfigured()); p.setBucketName(" "); assertFalse(p.isConfigured()); p.setBucketName("bucket");
        p.setAccessKey(null); assertFalse(p.isConfigured()); p.setAccessKey(" "); assertFalse(p.isConfigured()); p.setAccessKey("key");
        p.setSecretKey(null); assertFalse(p.isConfigured()); p.setSecretKey(" "); assertFalse(p.isConfigured()); p.setSecretKey("secret"); assertTrue(p.isConfigured());
    }
}
