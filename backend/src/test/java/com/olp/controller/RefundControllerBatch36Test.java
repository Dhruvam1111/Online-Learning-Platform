package com.olp.controller;

import com.olp.dto.RefundRequest;
import com.olp.dto.RefundResponse;
import com.olp.entity.User;
import com.olp.service.RefundService;
import com.olp.service.ExceptionalRefundService;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefundControllerBatch36Test {
    private final RefundService service = mock(RefundService.class);
    private final ExceptionalRefundService exceptions = mock(ExceptionalRefundService.class);
    private final User user = mock(User.class);
    private final RefundController controller = new RefundController(service,exceptions);
    @Test void initiateDelegatesToExceptionalRefundService() {
        var request = mock(RefundRequest.class); var expected = mock(RefundResponse.class);
        when(exceptions.submit(user,request)).thenReturn(expected);
        var response = controller.initiateRefund(user,request);
        assertEquals(200,response.getStatusCode().value()); assertSame(expected,response.getBody()); verify(exceptions).submit(user,request); verifyNoInteractions(service);
    }
    @Test void allRefundsReturnsServiceResult() {
        List<RefundResponse> expected = List.of(mock(RefundResponse.class)); when(service.getAllRefunds(user)).thenReturn(expected);
        var response = controller.getAllRefunds(user); assertEquals(200,response.getStatusCode().value()); assertSame(expected,response.getBody()); verify(service).getAllRefunds(user);
    }
    @Test void pageDelegatesPageAndSize() {
        Map<String,Object> expected = Map.of("total",0); when(service.refundsPage(user,2,10)).thenReturn(expected);
        assertSame(expected,controller.page(user,2,10)); verify(service).refundsPage(user,2,10);
    }
}
