package com.olp.service;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
class PaymentMaintenanceJobsCoverageTest {
    @Test void scheduledMethodsDelegateToServices() {
        PaymentMaintenanceService maintenance = mock(PaymentMaintenanceService.class);
        PaymentSubscriptionService subscriptions = mock(PaymentSubscriptionService.class);
        PaymentMaintenanceJobs jobs = new PaymentMaintenanceJobs(maintenance, subscriptions);
        jobs.notices(); verify(subscriptions).prepareNotices(); verifyNoInteractions(maintenance);
        jobs.reconcile(); verify(maintenance).reconcileDaily();
    }
}
