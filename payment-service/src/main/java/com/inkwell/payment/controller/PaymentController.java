package com.inkwell.payment.controller;

import com.inkwell.payment.config.RazorpayConfig;
import com.inkwell.payment.dto.*;
import com.inkwell.payment.entity.Payment;
import com.inkwell.payment.security.JwtUtil;
import com.inkwell.payment.service.PaymentService;
import com.razorpay.RazorpayException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final JwtUtil jwtUtil;
    private final RazorpayConfig razorpayConfig;

    private String getRole(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractRole(authHeader.substring(7));
    }

    private Long getUserId(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        return jwtUtil.extractUserId(authHeader.substring(7));
    }

    // ─── Razorpay Endpoints ────────────────────────────────────────────────────

    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(@RequestHeader("Authorization") String authHeader,
                                         @Valid @RequestBody CreateOrderRequestDTO request) {
        Long userId = getUserId(authHeader);
        if (userId == null || !userId.equals(request.getUserId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You can only create orders for your own account", false));
        }
        try {
            Payment payment = paymentService.createRazorpayOrder(request);
            RazorpayOrderResponseDTO response = new RazorpayOrderResponseDTO(
                    payment.getRazorpayOrderId(),
                    payment.getAmount().multiply(BigDecimal.valueOf(100)).longValue(),
                    payment.getCurrency(),
                    razorpayConfig.getKeyId(),
                    payment.getPaymentId()
            );
            return ResponseEntity.ok(new MessageResponseDTO("Order created successfully", true, response));
        } catch (RazorpayException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MessageResponseDTO("Failed to create Razorpay order: " + e.getMessage(), false));
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<MessageResponseDTO> verifyPayment(@RequestHeader("Authorization") String authHeader,
                                                             @Valid @RequestBody PaymentVerifyDTO request) {
        Long userId = getUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Authentication required", false));
        }
        try {
            Payment payment = paymentService.verifyAndCompletePayment(request);
            return ResponseEntity.ok(new MessageResponseDTO("Payment verified successfully", true, payment));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new MessageResponseDTO("Payment verification failed: " + e.getMessage(), false));
        }
    }

    // ─── Original CRUD Endpoints ───────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<MessageResponseDTO> createPayment(@RequestHeader("Authorization") String authHeader,
                                                            @Valid @RequestBody PaymentRequestDTO request) {
        Long userId = getUserId(authHeader);
        if (userId == null || !userId.equals(request.getUserId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You can only create payments for your own account", false));
        }
        Payment payment = paymentService.createPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new MessageResponseDTO("Payment created successfully", true, payment));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<?> getPaymentById(@PathVariable Long paymentId,
                                            @RequestHeader("Authorization") String authHeader) {
        Payment payment = paymentService.getPaymentById(paymentId);
        Long userId = getUserId(authHeader);
        String role = getRole(authHeader);
        if (userId == null || (!payment.getUserId().equals(userId) && !"ADMIN".equals(role))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot view this payment", false));
        }
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getPaymentsByUser(@PathVariable Long userId,
                                               @RequestHeader("Authorization") String authHeader) {
        Long actorId = getUserId(authHeader);
        String role = getRole(authHeader);
        if (actorId == null || (!userId.equals(actorId) && !"ADMIN".equals(role))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("You cannot view these payments", false));
        }
        return ResponseEntity.ok(paymentService.getPaymentsByUser(userId));
    }

    @GetMapping
    public ResponseEntity<?> getAllPayments(@RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can view all payments", false));
        }
        return ResponseEntity.ok(paymentService.getAllPayments());
    }

    @PutMapping("/{paymentId}/status")
    public ResponseEntity<MessageResponseDTO> updateStatus(@PathVariable Long paymentId,
                                                           @RequestHeader("Authorization") String authHeader,
                                                           @Valid @RequestBody PaymentStatusUpdateDTO request) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can update payment status", false));
        }
        Payment payment = paymentService.updateStatus(paymentId, request.getStatus());
        return ResponseEntity.ok(new MessageResponseDTO("Payment status updated successfully", true, payment));
    }

    @PostMapping("/{paymentId}/refund")
    public ResponseEntity<MessageResponseDTO> refundPayment(@PathVariable Long paymentId,
                                                            @RequestHeader("Authorization") String authHeader) {
        if (!"ADMIN".equals(getRole(authHeader))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new MessageResponseDTO("Only admins can refund payments", false));
        }
        Payment payment = paymentService.refundPayment(paymentId);
        return ResponseEntity.ok(new MessageResponseDTO("Payment refunded successfully", true, payment));
    }
}
