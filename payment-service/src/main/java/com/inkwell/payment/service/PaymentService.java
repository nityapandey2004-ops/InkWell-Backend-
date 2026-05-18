package com.inkwell.payment.service;

import com.inkwell.payment.dto.CreateOrderRequestDTO;
import com.inkwell.payment.dto.PaymentRequestDTO;
import com.inkwell.payment.dto.PaymentVerifyDTO;
import com.inkwell.payment.entity.Payment;
import com.razorpay.RazorpayException;

import java.util.List;

public interface PaymentService {
    Payment createPayment(PaymentRequestDTO request);
    Payment getPaymentById(Long paymentId);
    List<Payment> getPaymentsByUser(Long userId);
    List<Payment> getAllPayments();
    Payment updateStatus(Long paymentId, String status);
    Payment refundPayment(Long paymentId);

    // Razorpay integration
    Payment createRazorpayOrder(CreateOrderRequestDTO request) throws RazorpayException;
    Payment verifyAndCompletePayment(PaymentVerifyDTO verifyDTO);
}
