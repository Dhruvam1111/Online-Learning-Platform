package com.olp.service;
import com.olp.dto.ReconciliationReportResponse;
import com.olp.entity.User;
import com.olp.repository.PaymentRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PaymentMaintenanceServiceCoverageTest {
    EntityManager em=mock(EntityManager.class);Query query=mock(Query.class);
    PaymentAuditService audit=mock(PaymentAuditService.class);
    ReconciliationService reconciliation=mock(ReconciliationService.class);
    PaymentRepository orders=mock(PaymentRepository.class);PaymentService payments=mock(PaymentService.class);
    PaymentMaintenanceService service=new PaymentMaintenanceService(em,audit,reconciliation,orders,payments);
    @BeforeEach void setup(){when(em.createNativeQuery("select pg_try_advisory_xact_lock(713140012)")).thenReturn(query);}
    @Test void doesNotReconcileWithoutLock(){when(query.getSingleResult()).thenReturn(false);service.reconcileDaily();verifyNoInteractions(audit,reconciliation);}
    @Test void existingDailyReportIsNotRepeated(){when(query.getSingleResult()).thenReturn(true);when(audit.exists(startsWith("daily-reconciliation-"))).thenReturn(true);service.reconcileDaily();verifyNoInteractions(reconciliation);verify(audit,never()).record(anyString(),anyString(),anyMap());}
    @Test void recordsNewDailyReportAsAdmin(){
        when(query.getSingleResult()).thenReturn(true);
        var report=mock(ReconciliationReportResponse.class);when(reconciliation.generateReconciliationReport(any(User.class))).thenReturn(report);
        service.reconcileDaily();
        verify(reconciliation).generateReconciliationReport(argThat(u->"admin".equals(u.getRole())));
        verify(audit).record(startsWith("daily-reconciliation-"),eq("reconciliation.daily"),eq(Map.of("report",report,"mode","simulation")));
    }
    @Test void recoversEveryExpiredOrder(){when(orders.findExpiredOrderIds(any(LocalDateTime.class))).thenReturn(List.of("one","two"));service.recoverExpired();verify(payments).getOrderStatus("one");verify(payments).getOrderStatus("two");}
    @Test void noExpiredOrdersMeansNoRecovery(){when(orders.findExpiredOrderIds(any(LocalDateTime.class))).thenReturn(List.of());service.recoverExpired();verifyNoInteractions(payments);}
}
