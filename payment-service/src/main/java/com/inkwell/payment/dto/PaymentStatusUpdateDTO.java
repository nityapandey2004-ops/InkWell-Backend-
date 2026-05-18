package com.inkwell.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaymentStatusUpdateDTO {

    @NotBlank(message = "Payment status is required")
    private String status;
}
