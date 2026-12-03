package com.olp.service.storage;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;

class S3ObjectStorageServiceBatch263Test {

@Test void invalidDigestInputIsWrapped() {
    var service = new S3ObjectStorageService("bucket", "us-east-1", "", "", "", "", true, null);
    var ex = assertThrows(IllegalStateException.class, () ->
            ReflectionTestUtils.invokeMethod(service, "hexHash", (Object) null));
    assertEquals("Failed computing SHA-256", ex.getMessage());
    assertInstanceOf(NullPointerException.class, ex.getCause());
}

}
