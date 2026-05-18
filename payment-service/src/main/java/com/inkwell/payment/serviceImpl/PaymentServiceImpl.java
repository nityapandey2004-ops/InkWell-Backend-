package com.inkwell.payment.serviceImpl;

import com.inkwell.payment.client.AuthClient;
import com.inkwell.payment.config.RazorpayConfig;
import com.inkwell.payment.dto.CreateOrderRequestDTO;
import com.inkwell.payment.dto.PaymentRequestDTO;
import com.inkwell.payment.dto.PaymentVerifyDTO;
import com.inkwell.payment.entity.Payment;
import com.inkwell.payment.entity.PaymentStatus;
import com.inkwell.payment.exception.ResourceNotFoundException;
import com.inkwell.payment.repository.PaymentRepository;
import com.inkwell.payment.service.PaymentService;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final PaymentRepository paymentRepository;
    private final RazorpayConfig razorpayConfig;
    private final AuthClient authClient;

    @Value("${app.internal.service-token:inkwell-internal-token}")
    private String internalServiceToken;

    @Override
    public Payment createPayment(PaymentRequestDTO request) {
        Payment payment = new Payment();
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency().toUpperCase(Locale.ROOT));
        payment.setPurpose(request.getPurpose());
        payment.setReferenceId(UUID.randomUUID().toString());
        payment.setStatus(PaymentStatus.PENDING);
        logger.info("Creating payment for user {}", request.getUserId());
        return paymentRepository.save(payment);
    }

    @Override
    public Payment getPaymentById(Long paymentId) {
        return paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id " + paymentId));
    }

    @Override
    public List<Payment> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Override
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @Override
    public Payment updateStatus(Long paymentId, String status) {
        Payment payment = getPaymentById(paymentId);
        payment.setStatus(PaymentStatus.valueOf(status.toUpperCase(Locale.ROOT)));
        payment.setUpdatedAt(LocalDateTime.now());
        logger.info("Updated payment {} status to {}", paymentId, payment.getStatus());
        return paymentRepository.save(payment);
    }

    @Override
    public Payment refundPayment(Long paymentId) {
        Payment payment = getPaymentById(paymentId);
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalArgumentException("Only successful payments can be refunded");
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setUpdatedAt(LocalDateTime.now());
        logger.info("Refunded payment {}", paymentId);
        return paymentRepository.save(payment);
    }

    // ─── Razorpay Integration ──────────────────────────────────────────────────

    @Override
    public Payment createRazorpayOrder(CreateOrderRequestDTO request) throws RazorpayException {
        // 0. Prevent duplicate/downgrade upgrades
        try {
            Map<String, Object> userSummary = authClient.getUserById(request.getUserId());
            String currentRole = (String) userSummary.get("role");
            String requestedPlan = request.getPlanType().toUpperCase(Locale.ROOT);

            if (isExistingOrHigherRole(currentRole, requestedPlan)) {
                throw new IllegalArgumentException("You already have this plan or a higher tier membership.");
            }
        } catch (Exception e) {
            if (e instanceof IllegalArgumentException) throw (IllegalArgumentException) e;
            logger.warn("Could not verify current user role for user {}: {}", request.getUserId(), e.getMessage());
        }

        RazorpayClient razorpay = new RazorpayClient(razorpayConfig.getKeyId(), razorpayConfig.getKeySecret());

        // Razorpay expects amount in smallest currency unit (paise for INR, cents for USD)
        long amountInSmallestUnit = request.getAmount().multiply(BigDecimal.valueOf(100)).longValue();

        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", amountInSmallestUnit);
        orderRequest.put("currency", request.getCurrency().toUpperCase(Locale.ROOT));
        orderRequest.put("receipt", "inkwell_" + System.currentTimeMillis());
        orderRequest.put("payment_capture", 1); // auto-capture

        Order razorpayOrder = razorpay.orders.create(orderRequest);
        String razorpayOrderId = razorpayOrder.get("id");

        logger.info("Created Razorpay order {} for user {} — {} {} (plan: {}, cycle: {})",
                razorpayOrderId, request.getUserId(), request.getAmount(),
                request.getCurrency(), request.getPlanType(), request.getBillingCycle());

        // Persist payment record
        Payment payment = new Payment();
        payment.setUserId(request.getUserId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(request.getCurrency().toUpperCase(Locale.ROOT));
        payment.setPurpose("SUBSCRIPTION");
        payment.setPlanType(request.getPlanType().toUpperCase(Locale.ROOT));
        payment.setBillingCycle(request.getBillingCycle().toUpperCase(Locale.ROOT));
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setReferenceId(razorpayOrderId);
        payment.setStatus(PaymentStatus.PENDING);

        return paymentRepository.save(payment);
    }

    @Override
    public Payment verifyAndCompletePayment(PaymentVerifyDTO verifyDTO) {
        // 1. Verify Razorpay signature
        try {
            JSONObject attributes = new JSONObject();
            attributes.put("razorpay_order_id", verifyDTO.getRazorpayOrderId());
            attributes.put("razorpay_payment_id", verifyDTO.getRazorpayPaymentId());
            attributes.put("razorpay_signature", verifyDTO.getRazorpaySignature());

            boolean isValid = Utils.verifyPaymentSignature(attributes, razorpayConfig.getKeySecret());
            if (!isValid) {
                throw new IllegalArgumentException("Invalid payment signature — possible tampering detected");
            }
        } catch (RazorpayException e) {
            logger.warn("Razorpay signature verification failed for order {}: {}",
                    verifyDTO.getRazorpayOrderId(), e.getMessage());
            throw new IllegalArgumentException("Payment verification failed: " + e.getMessage());
        }

        // 2. Update internal payment record
        Payment payment = paymentRepository.findByRazorpayOrderId(verifyDTO.getRazorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No payment found for Razorpay order " + verifyDTO.getRazorpayOrderId()));

        payment.setRazorpayPaymentId(verifyDTO.getRazorpayPaymentId());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setUpdatedAt(LocalDateTime.now());

        logger.info("Payment {} verified and completed — Razorpay payment ID: {}",
                payment.getPaymentId(), verifyDTO.getRazorpayPaymentId());

        Payment savedPayment = paymentRepository.save(payment);

        // 3. Update user role in Auth Service if plan is AUTHOR or PRO
        String newRole = null;
        if ("AUTHOR".equalsIgnoreCase(savedPayment.getPlanType())) {
            newRole = "AUTHOR";
        } else if ("PRO".equalsIgnoreCase(savedPayment.getPlanType())) {
            newRole = "PRO";
        }

        if (newRole != null) {
            Map<String, String> roleRequest = new HashMap<>();
            roleRequest.put("newRole", newRole);
            authClient.changeUserRole(savedPayment.getUserId(), internalServiceToken, roleRequest);
            logger.info("Successfully updated user {} role to {}", savedPayment.getUserId(), newRole);
        }

        return savedPayment;
    }

    private boolean isExistingOrHigherRole(String currentRole, String requestedPlan) {
        if (currentRole == null) return false;
        
        Map<String, Integer> roleWeights = new HashMap<>();
        roleWeights.put("READER", 1);
        roleWeights.put("PRO", 2);
        roleWeights.put("AUTHOR", 3);
        roleWeights.put("ADMIN", 4);

        int currentWeight = roleWeights.getOrDefault(currentRole.toUpperCase(), 1);
        int requestedWeight = roleWeights.getOrDefault(requestedPlan.toUpperCase(), 0);

        return currentWeight >= requestedWeight;
    }
}
