package com.inkwell.payment.serviceImpl;

import com.inkwell.payment.client.AuthClient;
import com.inkwell.payment.config.RazorpayConfig;
import com.inkwell.payment.dto.PaymentRequestDTO;
import com.inkwell.payment.dto.PaymentVerifyDTO;
import com.inkwell.payment.entity.Payment;
import com.inkwell.payment.entity.PaymentStatus;
import com.inkwell.payment.exception.ResourceNotFoundException;
import com.inkwell.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private RazorpayConfig razorpayConfig;

    @Mock
    private AuthClient authClient;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Payment payment;

    @BeforeEach
    void setUp() {
        payment = new Payment();
        payment.setPaymentId(1L);
        payment.setUserId(1L);
        payment.setAmount(BigDecimal.valueOf(100));
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.PENDING);
    }

    @Test
    void createPayment_ShouldSaveAndReturn() {
        PaymentRequestDTO request = new PaymentRequestDTO();
        request.setUserId(1L);
        request.setAmount(BigDecimal.valueOf(100));
        request.setCurrency("INR");
        request.setPurpose("TEST");

        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment result = paymentService.createPayment(request);

        assertNotNull(result);
        assertEquals(PaymentStatus.PENDING, result.getStatus());
        verify(paymentRepository).save(any());
    }

    @Test
    void getPaymentById_Found_ShouldReturnPayment() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        Payment result = paymentService.getPaymentById(1L);
        assertEquals(1L, result.getPaymentId());
    }

    @Test
    void updateStatus_Valid_ShouldUpdate() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Payment result = paymentService.updateStatus(1L, "SUCCESS");

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
    }

    @Test
    void refundPayment_SuccessPayment_ShouldRefund() {
        payment.setStatus(PaymentStatus.SUCCESS);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Payment result = paymentService.refundPayment(1L);

        assertEquals(PaymentStatus.REFUNDED, result.getStatus());
    }

    @Test
    void refundPayment_PendingPayment_ShouldThrowException() {
        payment.setStatus(PaymentStatus.PENDING);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class, () -> paymentService.refundPayment(1L));
    }

    @Test
    void getPaymentsByUser_ShouldReturnList() {
        when(paymentRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(Arrays.asList(payment));
        List<Payment> result = paymentService.getPaymentsByUser(1L);
        assertEquals(1, result.size());
    }

    @Test
    void getPaymentById_NotFound_ShouldThrowException() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> paymentService.getPaymentById(1L));
    }

    @Test
    void getAllPayments_ShouldReturnRepositoryResults() {
        when(paymentRepository.findAll()).thenReturn(List.of(payment));

        assertEquals(1, paymentService.getAllPayments().size());
    }

    @Test
    void verifyPayment_MissingOrder_ShouldThrowException() {
        PaymentVerifyDTO dto = new PaymentVerifyDTO();
        dto.setRazorpayOrderId("order_123");
        dto.setRazorpayPaymentId("pay_123");
        dto.setRazorpaySignature("invalid");

        assertThrows(IllegalArgumentException.class, () -> paymentService.verifyAndCompletePayment(dto));
    }
}
