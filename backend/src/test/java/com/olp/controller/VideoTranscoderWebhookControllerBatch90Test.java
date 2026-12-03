package com.olp.controller;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.exception.*;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VideoTranscoderWebhookControllerBatch90Test {

    private final VideoUploadService service=mock(VideoUploadService.class);
    private final VideoTranscoderWebhookController controller=new VideoTranscoderWebhookController(service);
    @Test void blankCustomHeaderFallsBackToBearerSecret() {
        TranscoderWebhookRequest request=new TranscoderWebhookRequest();
        assertEquals(HttpStatus.OK,controller.handleWebhook(" ","Bearer test-secret",request).getStatusCode());
        verify(service).processTranscoderWebhook("test-secret",request);
    }
    @Test void missingHeadersPassNullForServiceValidation() {
        TranscoderWebhookRequest request=new TranscoderWebhookRequest();
        controller.handleWebhook(null,null,request);
        verify(service).processTranscoderWebhook(null,request);
    }

}
