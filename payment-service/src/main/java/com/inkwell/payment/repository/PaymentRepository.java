package com.inkwell.payment.repository;

import com.inkwell.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<Payment> findByReferenceId(String referenceId);
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
}
