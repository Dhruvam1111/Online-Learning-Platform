package com.olp.controller;
import com.olp.entity.User;
import com.olp.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class InstructorCertificateControllerBatch246Test {
    final CourseCompletionService certificates=mock(CourseCompletionService.class);
    final InstructorCourseService courses=mock(InstructorCourseService.class);
    final InstructorCertificateController controller=new InstructorCertificateController(certificates,courses);
    final Authentication auth=mock(Authentication.class);
    final User user=new User();
    void setup(){when(courses.resolveUser(auth)).thenReturn(user);}
    @Test void onlyPageSuppliedUsesDefaultSize(){setup();assertEquals(200,controller.getIssuedCertificates(auth,1,null,null,null,null,3,null).getStatusCode().value());verify(certificates).getIssuedCertificates(user,1,null,null,3,10);}
    @Test void onlySizeSuppliedUsesDefaultPage(){setup();controller.getIssuedCertificates(auth,1,null,null,null,null,null,25);verify(certificates).getIssuedCertificates(user,1,null,null,0,25);}
    @Test void explicitDateParametersOverrideAliases(){setup();controller.getIssuedCertificatesPaged(auth,1,"2026-01-01","2025-01-01","2026-12-31","2025-12-31",0,10);verify(certificates).getIssuedCertificates(user,1,"2026-01-01","2026-12-31",0,10);controller.getIssuedCertificatesAll(auth,1,"2026-01-01","2025-01-01","2026-12-31","2025-12-31");verify(certificates).getIssuedCertificatesList(user,1,"2026-01-01","2026-12-31");}
}
