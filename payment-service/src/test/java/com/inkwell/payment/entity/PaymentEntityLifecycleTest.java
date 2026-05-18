package com.inkwell.payment.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PaymentEntityLifecycleTest {

    @Test
    void accessorsAndLifecycleCallbacks_ShouldPopulateTimestamps() {
        Payment payment = new Payment();
        payment.setPaymentId(1L);
        payment.setUserId(2L);
        payment.setAmount(BigDecimal.TEN);
        payment.setCurrency("INR");
        payment.setReferenceId("ref");
        payment.setPurpose("premium");
        payment.setPlanType("PRO");
        payment.setBillingCycle("MONTHLY");
        payment.setRazorpayOrderId("order");
        payment.setRazorpayPaymentId("pay");
        payment.setStatus(PaymentStatus.SUCCESS);

        payment.onCreate();
        LocalDateTime created = payment.getCreatedAt();
        payment.onUpdate();

        assertAll(
                () -> assertEquals(1L, payment.getPaymentId()),
                () -> assertEquals(2L, payment.getUserId()),
                () -> assertEquals(BigDecimal.TEN, payment.getAmount()),
                () -> assertEquals("INR", payment.getCurrency()),
                () -> assertEquals("ref", payment.getReferenceId()),
                () -> assertEquals("premium", payment.getPurpose()),
                () -> assertEquals("PRO", payment.getPlanType()),
                () -> assertEquals("MONTHLY", payment.getBillingCycle()),
                () -> assertEquals("order", payment.getRazorpayOrderId()),
                () -> assertEquals("pay", payment.getRazorpayPaymentId()),
                () -> assertEquals(PaymentStatus.SUCCESS, payment.getStatus()),
                () -> assertNotNull(created),
                () -> assertNotNull(payment.getUpdatedAt())
        );
    }

    @Test
    void onCreate_ShouldKeepExistingTimestamps() {
        Payment payment = new Payment();
        LocalDateTime created = LocalDateTime.now().minusDays(1);
        LocalDateTime updated = LocalDateTime.now().minusHours(1);
        payment.setCreatedAt(created);
        payment.setUpdatedAt(updated);

        payment.onCreate();

        assertEquals(created, payment.getCreatedAt());
        assertEquals(updated, payment.getUpdatedAt());
    }
}
