package com.olp.controller;

import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.*;
import com.olp.service.*;
import com.olp.repository.CourseRepository;
import com.olp.exception.InvalidCredentialsException;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FinancialDocumentControllerAdditionalTest {
    private final FinancialDocumentService service = mock(FinancialDocumentService.class);
    private final User user = mock(User.class);
    private final FinancialDocumentController controller = new FinancialDocumentController(service);
    @Test void downloadsStatement() {
        when(service.payoutStatement(user, "p1")).thenReturn("<html>statement</html>");
        var response = controller.statement(user, "p1");
        assertEquals(200, response.getStatusCode().value());
        assertEquals("<html>statement</html>", response.getBody());
        assertEquals("attachment; filename=\"payout-statement.html\"", response.getHeaders().getFirst("Content-Disposition"));
        verify(service).payoutStatement(user, "p1");
    }
    @Test void downloadsCommission() {
        when(service.commissionInvoice(user, "o1")).thenReturn("<html>invoice</html>");
        var response = controller.commission(user, "o1");
        assertEquals(200, response.getStatusCode().value());
        assertEquals("<html>invoice</html>", response.getBody());
        assertEquals("attachment; filename=\"commission-invoice.html\"", response.getHeaders().getFirst("Content-Disposition"));
        verify(service).commissionInvoice(user, "o1");
    }
}
