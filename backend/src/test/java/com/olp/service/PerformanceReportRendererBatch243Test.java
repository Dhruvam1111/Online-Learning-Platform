package com.olp.service;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.time.*;
import java.sql.ResultSet;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PerformanceReportRendererBatch243Test {

    @Test void blankPdfLineAdvancesLayoutWithoutWritingText() throws Exception {try(var doc=new org.apache.pdfbox.pdmodel.PDDocument()){Class<?> type=Class.forName("com.olp.service.PerformanceReportRenderer$PdfPageWriter");var ctor=type.getDeclaredConstructor(org.apache.pdfbox.pdmodel.PDDocument.class,org.apache.pdfbox.pdmodel.font.PDType1Font.class,org.apache.pdfbox.pdmodel.font.PDType1Font.class);ctor.setAccessible(true);Object writer=ctor.newInstance(doc,null,null);try{float before=(Float)org.springframework.test.util.ReflectionTestUtils.getField(writer,"currentY");org.springframework.test.util.ReflectionTestUtils.invokeMethod(writer,"writeLine","  ",false);assertEquals(before-14f,(Float)org.springframework.test.util.ReflectionTestUtils.getField(writer,"currentY"),0.001f);assertEquals(1,doc.getNumberOfPages());}finally{((org.apache.pdfbox.pdmodel.PDPageContentStream)org.springframework.test.util.ReflectionTestUtils.getField(writer,"currentStream")).close();}}}

}
