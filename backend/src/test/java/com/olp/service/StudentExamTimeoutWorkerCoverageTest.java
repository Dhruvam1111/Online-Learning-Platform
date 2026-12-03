package com.olp.service;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
class StudentExamTimeoutWorkerCoverageTest {
    @Test void scheduledWorkerFinalizesExpiredAttempts() {
        StudentExamLifecycleService service = mock(StudentExamLifecycleService.class);
        StudentExamTimeoutWorker worker = new StudentExamTimeoutWorker(service);
        worker.finalizeExpired(); verify(service).expireAllDue();
    }
}
