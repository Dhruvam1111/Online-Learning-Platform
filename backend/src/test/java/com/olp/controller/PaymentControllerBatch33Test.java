package com.olp.controller;
import com.olp.dto.*;
import com.olp.dto.PaymentSimulationDtos.*;
import com.olp.entity.User;
import com.olp.service.*;
import java.util.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentControllerBatch33Test {
    final PaymentService service = mock(PaymentService.class);
    final PaymentController controller = new PaymentController(service);
    final User user = mock(User.class);
    final PaymentTransactionResponse transaction = mock(PaymentTransactionResponse.class);

    @Test void confirmationWithoutMethod() {
        when(service.confirmPayment("o1")).thenReturn(transaction);
        assertSame(transaction,controller.confirmPayment("o1").getBody());
        assertSame(transaction,controller.confirmPayment("o1",Map.of()," ").getBody());
        verify(service,times(2)).confirmPayment("o1");
    }
    @Test void methodFromBody() {
        when(service.confirmPayment("o1","upi")).thenReturn(transaction);
        assertSame(transaction,controller.confirmPayment("o1",Map.of("paymentMethod","upi"),null).getBody());
    }
    @Test void queryMethodTakesPrecedence() {
        when(service.confirmPayment("o1","card")).thenReturn(transaction);
        assertSame(transaction,controller.confirmPayment("o1",Map.of("paymentMethod","upi"),"card").getBody());
        verify(service,never()).confirmPayment("o1","upi");
    }
    @Test void verifyWithAndWithoutMethod() {
        when(service.confirmPayment("o1")).thenReturn(transaction);
        when(service.confirmPayment("o1","card")).thenReturn(transaction);
        assertSame(transaction,controller.verifyPayment(user,Map.of("orderId","o1")).getBody());
        assertSame(transaction,controller.verifyPayment(user,Map.of("orderId","o1","paymentMethod"," ")).getBody());
        assertSame(transaction,controller.verifyPayment(user,Map.of("orderId","o1","paymentMethod","card")).getBody());
    }
    @Test void cancelAndSimulate() {
        when(service.cancelPayment("o1")).thenReturn(transaction);
        when(service.simulatePaymentSuccess("o1")).thenReturn(transaction);
        assertSame(transaction,controller.cancelPayment("o1").getBody());
        assertSame(transaction,controller.simulatePaymentCapture("o1").getBody());
    }
    @Test void orderStatusAndAdminPage() {
        Map<String,Object> expected = Map.of("status","paid");
        when(service.getOrderStatus("o1")).thenReturn(expected);
        when(service.transactionsPage(user,1,20)).thenReturn(expected);
        assertSame(expected,controller.getOrderStatus("o1").getBody());
        assertSame(expected,controller.page(user,1,20));
    }
    @Test void transactionLists() {
        var expected = List.of(transaction);
        when(service.getStudentTransactions(user)).thenReturn(expected);
        when(service.getAllTransactions(user)).thenReturn(expected);
        assertSame(expected,controller.getMyTransactions(user).getBody());
        assertSame(expected,controller.getAllTransactions(user).getBody());
    }

}
