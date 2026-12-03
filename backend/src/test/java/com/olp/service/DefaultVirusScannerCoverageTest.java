package com.olp.service;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class DefaultVirusScannerCoverageTest {
    DefaultVirusScanner scanner=new DefaultVirusScanner();
    private VirusScanner.ScanResult scan(byte[] data){return scanner.scan(new ByteArrayInputStream(data),"test.txt");}
    @Test void cleanInputs(){
        assertTrue(scanner.scan(null,"test.txt").isClean()); assertTrue(scan(new byte[0]).isClean());
        assertTrue(scan(new byte[]{1}).isClean()); assertTrue(scan(new byte[]{'M','X'}).isClean());
        assertTrue(scan(new byte[]{0x7f,'X','L','F'}).isClean());
        assertTrue(scan(new byte[]{0x7f,'E','X','F'}).isClean());
        assertTrue(scan(new byte[]{0x7f,'E','L','X'}).isClean());
        assertNull(scan("ordinary document".getBytes(StandardCharsets.UTF_8)).getThreatName());
    }
    @Test void recognizesDisguisedExecutableHeaders(){
        var mz=scan(new byte[]{'M','Z'}); assertFalse(mz.isClean()); assertEquals("Win32.Executable.Payload.Blocked",mz.getThreatName());
        var elf=scan(new byte[]{0x7f,'E','L','F'}); assertFalse(elf.isClean()); assertEquals("Linux.ELF.Payload.Blocked",elf.getThreatName());
    }
    @Test void recognizesBenignAntivirusTestMarker(){
        var result=scan("EICAR-STANDARD-ANTIVIRUS-TEST-FILE".getBytes(StandardCharsets.UTF_8));
        assertFalse(result.isClean()); assertEquals("EICAR-Test-Signature",result.getThreatName());
        var full=scan("X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!".getBytes(StandardCharsets.UTF_8));
        assertFalse(full.isClean());
    }
    @Test void ioFailureFollowsCurrentFailOpenContract() throws IOException {
        InputStream input=mock(InputStream.class); when(input.read(any(byte[].class))).thenThrow(new IOException("unreadable"));
        assertTrue(scanner.scan(input,"test.txt").isClean());
    }
}
