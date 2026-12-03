package com.olp.controller;
import com.olp.entity.*;
import com.olp.dto.*;
import com.olp.repository.*;
import com.olp.service.*;
import com.olp.exception.*;
import com.olp.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.ApplicationEventPublisher;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class InstructorProfileControllerBatch101Test {

    final InstructorMediaService media=mock(InstructorMediaService.class);
    final InstructorProfileController controller=new InstructorProfileController(mock(InstructorProfileService.class),media);
    @Test void webpPicturePreservesImageContentType(){org.springframework.core.io.Resource resource=new org.springframework.core.io.ByteArrayResource(new byte[]{1,2}){@Override public String getFilename(){return "avatar.WEBP";}};when(media.getProfilePicture(3)).thenReturn(resource);var response=controller.getInstructorProfilePicture(3);assertEquals(org.springframework.http.MediaType.parseMediaType("image/webp"),response.getHeaders().getContentType());assertSame(resource,response.getBody());}
    @Test void pngPicturePreservesImageContentType(){org.springframework.core.io.Resource resource=new org.springframework.core.io.ByteArrayResource(new byte[]{1,2}){@Override public String getFilename(){return "avatar.PNG";}};when(media.getProfilePicture(3)).thenReturn(resource);var response=controller.getInstructorProfilePicture(3);assertEquals(org.springframework.http.MediaType.IMAGE_PNG,response.getHeaders().getContentType());assertSame(resource,response.getBody());}

}
