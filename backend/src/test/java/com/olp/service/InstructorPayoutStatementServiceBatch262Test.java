package com.olp.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;

class InstructorPayoutStatementServiceBatch262Test {
    @Test void sha256MatchesKnownVectors() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                ReflectionTestUtils.<String>invokeMethod(InstructorPayoutStatementService.class, "sha256Hex", "abc"));
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                ReflectionTestUtils.<String>invokeMethod(InstructorPayoutStatementService.class, "sha256Hex", ""));
        assertEquals("d8c3e87cd7f5b7d388f9dc1e35ccee09640ef3dca63d449d9ef59fc323a87a20",
                ReflectionTestUtils.<String>invokeMethod(InstructorPayoutStatementService.class, "sha256Hex", "\u20b9"));
    }
}
