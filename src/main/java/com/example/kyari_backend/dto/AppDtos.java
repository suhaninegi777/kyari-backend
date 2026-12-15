package com.example.kyari_backend.dto;

import com.example.kyari_backend.enums.OrderStatus;
import com.example.kyari_backend.enums.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class AppDtos {
    public record RegisterRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @Pattern(regexp = "^[6-9]\\d{9}$") String mobileNumber,
            @Size(min = 6) String password,
            String address
    ) {}

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    public record AuthResponse(String token, String role, String fullName, Long userId, String mobileNumber, String address) {}

    public record ProductRequest(
            @NotBlank String name,
            @NotBlank String category,
            @NotNull @Positive BigDecimal priceInr,
            BigDecimal mrpInr,
            Integer offerPercent,
            @NotBlank String unitLabel,
            String description,
            String imageUrl,
            @NotNull @Min(0) Integer stockQty,
            Integer lowStockThreshold,
            boolean available
    ) {}

    public record CartItemRequest(@NotNull Long productId, @Min(1) int quantity) {}

    public record PlaceOrderRequest(
            @NotBlank String deliveryAddress,
            @Pattern(regexp = "^[6-9]\\d{9}$") String customerMobile,
            PaymentMethod paymentMethod,
            @NotEmpty List<CartItemRequest> items
    ) {}

    public record AssignDeliveryRequest(@NotNull Long deliveryBoyId) {}
    public record UpdateStatusRequest(@NotNull OrderStatus status, String remarks) {}
    public record VerifyOtpRequest(@NotBlank String otp) {}
    public record CancelOrderRequest(@NotBlank String reason) {}

    public record OrderItemResponse(String productName, String unitLabel, BigDecimal unitPriceInr, int quantity) {}

    public record OrderResponse(
            Long id,
            String orderCode,
            String customerName,
            String customerMobile,
            String deliveryAddress,
            String deliveryBoyName,
            BigDecimal subtotalInr,
            BigDecimal deliveryFeeInr,
            BigDecimal totalInr,
            OrderStatus status,
            String paymentMethod,
            String paymentStatus,
            String deliveryOtp,
            LocalDateTime createdAt,
            List<OrderItemResponse> items
    ) {}

    public record DeliveryBoyResponse(Long id, String fullName, String email, String mobileNumber) {}
}
