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
class PaymentServiceBatch140Test {

    @Test void registeredNotificationsRunInOrderEvenWhenFirstFails(){
        List<String> delivered=new ArrayList<>();
        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            PaymentService.afterCommit(()->{delivered.add("first");throw new IllegalStateException("mail failed");});
            PaymentService.afterCommit(()->delivered.add("second"));
            assertTrue(delivered.isEmpty());
            var callbacks=org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations();
            assertEquals(2,callbacks.size());
            for(var callback:callbacks) assertDoesNotThrow(callback::afterCommit);
            assertEquals(List.of("first","second"),delivered);
        } finally {org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();}
    }

}
