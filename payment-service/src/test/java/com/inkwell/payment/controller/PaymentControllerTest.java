package com.inkwell.payment.controller;

import com.inkwell.payment.config.RazorpayConfig;
import com.inkwell.payment.dto.CreateOrderRequestDTO;
import com.inkwell.payment.dto.PaymentRequestDTO;
import com.inkwell.payment.dto.PaymentStatusUpdateDTO;
import com.inkwell.payment.dto.PaymentVerifyDTO;
import com.inkwell.payment.entity.Payment;
import com.inkwell.payment.entity.PaymentStatus;
import com.inkwell.payment.security.JwtUtil;
import com.inkwell.payment.service.PaymentService;
import com.razorpay.RazorpayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private RazorpayConfig razorpayConfig;

    @InjectMocks
    private PaymentController paymentController;

    @Test
    void createOrder_Success_ShouldReturnOk() throws RazorpayException {
        String authHeader = "Bearer token";
        CreateOrderRequestDTO request = new CreateOrderRequestDTO();
        request.setUserId(1L);
        request.setAmount(BigDecimal.valueOf(100));
        request.setCurrency("INR");
        
        Payment payment = new Payment();
        payment.setRazorpayOrderId("order_123");
        payment.setAmount(BigDecimal.valueOf(100));
        payment.setCurrency("INR");

        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(paymentService.createRazorpayOrder(any())).thenReturn(payment);
        when(razorpayConfig.getKeyId()).thenReturn("key_id");

        ResponseEntity<?> response = paymentController.createOrder(authHeader, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void verifyPayment_Success_ShouldReturnOk() {
        String authHeader = "Bearer token";
        PaymentVerifyDTO request = new PaymentVerifyDTO();
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(paymentService.verifyAndCompletePayment(any())).thenReturn(new Payment());

        ResponseEntity<?> response = paymentController.verifyPayment(authHeader, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void createPayment_Success_ShouldReturnCreated() {
        String authHeader = "Bearer token";
        PaymentRequestDTO request = new PaymentRequestDTO();
        request.setUserId(1L);
        
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(paymentService.createPayment(any())).thenReturn(new Payment());

        ResponseEntity<?> response = paymentController.createPayment(authHeader, request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
    }

    @Test
    void getPaymentById_Owner_ShouldReturnOk() {
        String authHeader = "Bearer token";
        Payment payment = new Payment();
        payment.setUserId(1L);
        
        when(paymentService.getPaymentById(1L)).thenReturn(payment);
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        ResponseEntity<?> response = paymentController.getPaymentById(1L, authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void updateStatus_Admin_ShouldReturnOk() {
        String authHeader = "Bearer token";
        PaymentStatusUpdateDTO request = new PaymentStatusUpdateDTO();
        request.setStatus("SUCCESS");
        
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(paymentService.updateStatus(eq(1L), anyString())).thenReturn(new Payment());

        ResponseEntity<?> response = paymentController.updateStatus(1L, authHeader, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getAllPayments_Admin_ShouldReturnList() {
        String authHeader = "Bearer token";
        when(jwtUtil.extractRole(anyString())).thenReturn("ADMIN");
        when(paymentService.getAllPayments()).thenReturn(Arrays.asList(new Payment()));

        ResponseEntity<?> response = paymentController.getAllPayments(authHeader);

        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void paymentEndpoints_ShouldRejectWrongUserOrMissingAuth() {
        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setUserId(2L);
        CreateOrderRequestDTO orderRequest = new CreateOrderRequestDTO();
        orderRequest.setUserId(2L);
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);

        assertEquals(HttpStatus.FORBIDDEN, paymentController.createPayment("Bearer token", paymentRequest).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, paymentController.createOrder("Bearer token", orderRequest).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, paymentController.verifyPayment(null, new PaymentVerifyDTO()).getStatusCode());
    }

    @Test
    void verifyAndOrder_ShouldReturnErrorResponsesOnServiceFailures() throws RazorpayException {
        CreateOrderRequestDTO orderRequest = new CreateOrderRequestDTO();
        orderRequest.setUserId(1L);
        PaymentVerifyDTO verifyDTO = new PaymentVerifyDTO();
        when(jwtUtil.extractUserId(anyString())).thenReturn(1L);
        when(paymentService.createRazorpayOrder(orderRequest)).thenThrow(new RazorpayException("down"));
        when(paymentService.verifyAndCompletePayment(verifyDTO)).thenThrow(new IllegalArgumentException("bad"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, paymentController.createOrder("Bearer token", orderRequest).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, paymentController.verifyPayment("Bearer token", verifyDTO).getStatusCode());
    }

    @Test
    void getPaymentByIdAndUserPayments_ShouldAllowOwnerOrAdminOnly() {
        Payment payment = new Payment();
        payment.setUserId(2L);
        when(paymentService.getPaymentById(1L)).thenReturn(payment);
        when(jwtUtil.extractUserId("token")).thenReturn(1L);
        when(jwtUtil.extractRole("token")).thenReturn("READER");
        when(jwtUtil.extractUserId("admin")).thenReturn(9L);
        when(jwtUtil.extractRole("admin")).thenReturn("ADMIN");
        when(paymentService.getPaymentsByUser(2L)).thenReturn(List.of(payment));

        assertEquals(HttpStatus.FORBIDDEN, paymentController.getPaymentById(1L, "Bearer token").getStatusCode());
        assertEquals(HttpStatus.OK, paymentController.getPaymentById(1L, "Bearer admin").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, paymentController.getPaymentsByUser(2L, "Bearer token").getStatusCode());
        assertEquals(HttpStatus.OK, paymentController.getPaymentsByUser(2L, "Bearer admin").getStatusCode());
    }

    @Test
    void adminOnlyPaymentActions_ShouldRejectReadersAndAllowAdmins() {
        PaymentStatusUpdateDTO status = new PaymentStatusUpdateDTO();
        status.setStatus("SUCCESS");
        when(jwtUtil.extractRole("reader")).thenReturn("READER");
        when(jwtUtil.extractRole("admin")).thenReturn("ADMIN");
        when(paymentService.updateStatus(1L, "SUCCESS")).thenReturn(new Payment());
        when(paymentService.refundPayment(1L)).thenReturn(new Payment());

        assertEquals(HttpStatus.FORBIDDEN, paymentController.getAllPayments("Bearer reader").getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, paymentController.updateStatus(1L, "Bearer reader", status).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, paymentController.refundPayment(1L, "Bearer reader").getStatusCode());
        assertEquals(HttpStatus.OK, paymentController.updateStatus(1L, "Bearer admin", status).getStatusCode());
        assertEquals(HttpStatus.OK, paymentController.refundPayment(1L, "Bearer admin").getStatusCode());
    }
}
