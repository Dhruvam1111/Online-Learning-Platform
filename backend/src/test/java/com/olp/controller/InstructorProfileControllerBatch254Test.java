package com.olp.controller;
import com.olp.service.InstructorMediaService;
import com.olp.service.InstructorProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import java.net.URLConnection;
import java.net.FileNameMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class InstructorProfileControllerBatch254Test {
    @Test void imageExtensionsProvideMimeFallbackWhenJvmMapDoesNotRecognizeThem() {
        InstructorMediaService media=mock(InstructorMediaService.class);
        InstructorProfileController controller=new InstructorProfileController(mock(InstructorProfileService.class),media);
        Resource resource=mock(Resource.class);
        when(media.getProfilePicture(254)).thenReturn(resource);
        // Simulate a JVM whose MIME table does not contain these extensions.
        synchronized (URLConnection.class) {
            FileNameMap original=URLConnection.getFileNameMap();
            try {
                URLConnection.setFileNameMap(name -> null);
                String[][] cases={{"avatar.PNG","image/png"},{"avatar.WEBP","image/webp"},{"avatar.unknown","image/jpeg"}};
                for(String[] c:cases){when(resource.getFilename()).thenReturn(c[0]);var response=controller.getInstructorProfilePicture(254);assertEquals(MediaType.parseMediaType(c[1]),response.getHeaders().getContentType());assertSame(resource,response.getBody());}
            } finally {URLConnection.setFileNameMap(original);}
        }
    }
}
