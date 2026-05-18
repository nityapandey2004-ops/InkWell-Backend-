package com.inkwell.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RazorpayOrderResponseDTO {
    private String orderId;
    private long amount; // in smallest currency unit (paise for INR)
    private String currency;
    private String keyId; // Razorpay public key for frontend checkout
    private Long paymentId; // internal payment record ID
}
