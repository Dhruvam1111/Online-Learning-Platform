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

class ReconciliationControllerAdditionalTest {
    @Test void returnsGeneratedReport() {
        var service = mock(ReconciliationService.class);
        var user = mock(User.class);
        var report = new ReconciliationReportResponse();
        report.setTotalOrdersCount(5);
        when(service.generateReconciliationReport(user)).thenReturn(report);
        var response = new ReconciliationController(service).getReconciliationReport(user);
        assertEquals(200, response.getStatusCode().value());
        assertSame(report, response.getBody());
        verify(service).generateReconciliationReport(user);
    }
    @Test void propagatesServiceRejection() {
        var service = mock(ReconciliationService.class);
        var user = mock(User.class);
        when(service.generateReconciliationReport(user)).thenThrow(new IllegalArgumentException("Denied"));
        assertThrows(IllegalArgumentException.class, () -> new ReconciliationController(service).getReconciliationReport(user));
    }
}
