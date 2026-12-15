package com.example.kyari_backend.service;

import com.example.kyari_backend.dto.AppDtos;
import com.example.kyari_backend.entity.*;
import com.example.kyari_backend.enums.OrderStatus;
import com.example.kyari_backend.enums.PaymentMethod;
import com.example.kyari_backend.enums.PaymentStatus;
import com.example.kyari_backend.enums.Role;
import com.example.kyari_backend.repository.*;
import jakarta.transaction.Transactional; // Ya toh poora kaam hoga ya sab undo (safe transaction)
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final OrderStatusHistoryRepository historyRepo;
    private final OrderCancellationRepository cancelRepo;
    private final ActivityLogService logService;
    private final NotificationService notifyService;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    public OrderService(
            OrderRepository orderRepo, ProductRepository productRepo, UserRepository userRepo,
            OrderStatusHistoryRepository historyRepo, OrderCancellationRepository cancelRepo,
            ActivityLogService logService, NotificationService notifyService, PasswordEncoder encoder
    ) {
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.historyRepo = historyRepo;
        this.cancelRepo = cancelRepo;
        this.logService = logService;
        this.notifyService = notifyService;
        this.encoder = encoder;
    }

    private void recordHistory(OrderData order, OrderStatus status, User actor, String remarks) {
        OrderStatusHistory h = new OrderStatusHistory();
        h.setOrder(order);
        h.setStatus(status);
        h.setChangedByEmail(actor.getEmail());
        h.setChangedByRole(actor.getRole().name());
        h.setRemarks(remarks);
        historyRepo.save(h);
    }

    @Transactional
    public AppDtos.OrderResponse placeOrder(String customerEmail, AppDtos.PlaceOrderRequest req) {
        User customer = userRepo.findByEmail(customerEmail).orElseThrow();

        OrderData order = new OrderData();
        order.setOrderCode("KY-" + (1000 + random.nextInt(9000)));
        order.setCustomer(customer);
        order.setDeliveryAddress(req.deliveryAddress());
        order.setCustomerMobile(req.customerMobile());
        order.setStatus(OrderStatus.PLACED);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (AppDtos.CartItemRequest itemReq : req.items()) {
            Product product = productRepo.findById(itemReq.productId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found"));

            int updated = productRepo.deductStock(product.getId(), itemReq.quantity());
            if (updated == 0) {
                throw new IllegalStateException(product.getName() + " is out of stock");
            }

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(product);
            oi.setProductNameSnapshot(product.getName());
            oi.setUnitLabelSnapshot(product.getUnitLabel());
            oi.setUnitPriceInr(product.getPriceInr());
            oi.setQuantity(itemReq.quantity());
            order.getItems().add(oi);

            subtotal = subtotal.add(product.getPriceInr().multiply(BigDecimal.valueOf(itemReq.quantity())));
        }

        BigDecimal deliveryFee = subtotal.compareTo(BigDecimal.valueOf(499)) >= 0
                ? BigDecimal.ZERO : BigDecimal.valueOf(30);
        BigDecimal total = subtotal.add(deliveryFee);

        order.setSubtotalInr(subtotal);
        order.setDeliveryFeeInr(deliveryFee);
        order.setTotalInr(total);

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(req.paymentMethod() != null ? req.paymentMethod() : PaymentMethod.COD);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmountInr(total);
        order.setPayment(payment);

        OrderData saved = orderRepo.save(order);
        recordHistory(saved, OrderStatus.PLACED, customer, "Order placed via COD");
        logService.log(customer, "ORDER_PLACED", "ORDER", saved.getOrderCode(), "Total Rs " + total);
        notifyService.notifyUser(customer, "Order Confirmed",
                "Your order " + saved.getOrderCode() + " has been placed.", "ORDER_UPDATE", saved.getOrderCode());

        return toResponse(saved);
    }

    @Transactional
    public AppDtos.OrderResponse assignDeliveryBoy(String adminEmail, Long orderId, Long deliveryBoyId) {
        User admin = userRepo.findByEmail(adminEmail).orElseThrow();
        OrderData order = orderRepo.findById(orderId).orElseThrow();
        User boy = userRepo.findById(deliveryBoyId).orElseThrow();
        if (boy.getRole() != Role.DELIVERY_BOY) {
            throw new IllegalArgumentException("Selected user is not a Delivery Boy");
        }

        order.setDeliveryBoy(boy);
        order.setStatus(OrderStatus.ASSIGNED);
        orderRepo.save(order);

        recordHistory(order, OrderStatus.ASSIGNED, admin, "Assigned to " + boy.getFullName());
        logService.log(admin, "ORDER_ASSIGNED", "ORDER", order.getOrderCode(), "Assigned to " + boy.getEmail());
        notifyService.notifyUser(boy, "New Delivery Assigned",
                "Order " + order.getOrderCode() + " assigned to you.", "ORDER_UPDATE", order.getOrderCode());
        notifyService.notifyUser(order.getCustomer(), "Delivery Partner Assigned",
                boy.getFullName() + " will deliver your order " + order.getOrderCode(), "ORDER_UPDATE", order.getOrderCode());

        return toResponse(order);
    }

    @Transactional
    public AppDtos.OrderResponse updateDeliveryStatus(String boyEmail, Long orderId, OrderStatus nextStatus, String remarks) {
        User boy = userRepo.findByEmail(boyEmail).orElseThrow();
        OrderData order = orderRepo.findById(orderId).orElseThrow();
        if (order.getDeliveryBoy() == null || !order.getDeliveryBoy().getId().equals(boy.getId())) {
            throw new IllegalStateException("This order is not assigned to you");
        }
        if (nextStatus == OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Use OTP verification endpoint to mark Delivered");
        }

        order.setStatus(nextStatus);

        // Out for Delivery par customer ke liye 4-digit OTP generate karo
        if (nextStatus == OrderStatus.OUT_FOR_DELIVERY) {
            String otp = String.format("%04d", random.nextInt(10000));
            order.setDeliveryOtp(otp);
            order.setDeliveryOtpHash(encoder.encode(otp));
            notifyService.notifyUser(order.getCustomer(), "Delivery OTP: " + otp,
                    "Share OTP " + otp + " with " + boy.getFullName() + " to confirm delivery.", "OTP", order.getOrderCode());
        }

        orderRepo.save(order);
        recordHistory(order, nextStatus, boy, remarks != null ? remarks : "Status updated");
        logService.log(boy, "DELIVERY_STATUS_" + nextStatus, "ORDER", order.getOrderCode(), "Updated by delivery boy");
        return toResponse(order);
    }

    @Transactional
    public AppDtos.OrderResponse verifyOtpAndDeliver(String boyEmail, Long orderId, String otp) {
        User boy = userRepo.findByEmail(boyEmail).orElseThrow();
        OrderData order = orderRepo.findById(orderId).orElseThrow();
        if (order.getDeliveryBoy() == null || !order.getDeliveryBoy().getId().equals(boy.getId())) {
            throw new IllegalStateException("This order is not assigned to you");
        }
        if (order.getDeliveryOtpHash() == null || !encoder.matches(otp, order.getDeliveryOtpHash())) {
            throw new IllegalArgumentException("Invalid delivery OTP");
        }

        order.setOtpVerified(true);
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveryOtp(null);
        if (order.getPayment().getMethod() == PaymentMethod.COD) {
            order.getPayment().setStatus(PaymentStatus.PAID);
            order.getPayment().setPaidAt(LocalDateTime.now());
        }
        orderRepo.save(order);

        recordHistory(order, OrderStatus.DELIVERED, boy, "Delivered & OTP verified");
        logService.log(boy, "ORDER_DELIVERED", "ORDER", order.getOrderCode(), "OTP verified, payment collected");
        notifyService.notifyUser(order.getCustomer(), "Order Delivered",
                "Order " + order.getOrderCode() + " has been delivered. Thank you!", "ORDER_UPDATE", order.getOrderCode());
        return toResponse(order);
    }

    @Transactional
    public AppDtos.OrderResponse resendDeliveryOtp(String boyEmail, Long orderId) {
        User boy = userRepo.findByEmail(boyEmail).orElseThrow();
        OrderData order = orderRepo.findById(orderId).orElseThrow();
        if (order.getDeliveryBoy() == null || !order.getDeliveryBoy().getId().equals(boy.getId())) {
            throw new IllegalStateException("This order is not assigned to you");
        }
        if (order.getStatus() != OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("OTP can only be resent when order is Out for Delivery");
        }

        String otp = String.format("%04d", random.nextInt(10000));
        order.setDeliveryOtp(otp);
        order.setDeliveryOtpHash(encoder.encode(otp));
        orderRepo.save(order);

        notifyService.notifyUser(
                order.getCustomer(),
                "New Delivery OTP: " + otp,
                "Your new OTP is " + otp + ". Share it with " + boy.getFullName() + " to confirm delivery.",
                "OTP",
                order.getOrderCode()
        );
        logService.log(boy, "OTP_RESENT", "ORDER", order.getOrderCode(), "Delivery OTP resent");
        return toResponse(order);
    }

    private AppDtos.OrderResponse buildResponse(OrderData o, boolean showOtp) {
        List<AppDtos.OrderItemResponse> itemDtos = o.getItems().stream()
                .map(i -> new AppDtos.OrderItemResponse(i.getProductNameSnapshot(), i.getUnitLabelSnapshot(), i.getUnitPriceInr(), i.getQuantity()))
                .toList();
        String otpForCustomer = (showOtp && o.getStatus() == OrderStatus.OUT_FOR_DELIVERY) ? o.getDeliveryOtp() : null;
        return new AppDtos.OrderResponse(
                o.getId(), o.getOrderCode(), o.getCustomer().getFullName(), o.getCustomerMobile(),
                o.getDeliveryAddress(), o.getDeliveryBoy() != null ? o.getDeliveryBoy().getFullName() : null,
                o.getSubtotalInr(), o.getDeliveryFeeInr(), o.getTotalInr(), o.getStatus(),
                o.getPayment().getMethod().name(), o.getPayment().getStatus().name(),
                otpForCustomer, o.getCreatedAt(), itemDtos
        );
    }


    @Transactional
    public AppDtos.OrderResponse cancelOrder(String actorEmail, Long orderId, String reason) {
        User actor = userRepo.findByEmail(actorEmail).orElseThrow();
        OrderData order = orderRepo.findById(orderId).orElseThrow();

        if (actor.getRole() == Role.CUSTOMER && !order.getCustomer().getId().equals(actor.getId())) {
            throw new IllegalStateException("You can only cancel your own orders");
        }
        if (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Order cannot be cancelled now");
        }

        // Stock wapas restore karo
        for (OrderItem item : order.getItems()) {
            productRepo.restoreStock(item.getProduct().getId(), item.getQuantity());
        }

        String refundStatus = "NOT_REQUIRED";
        BigDecimal refundAmount = BigDecimal.ZERO;
        if (order.getPayment().getStatus() == PaymentStatus.PAID) {
            order.getPayment().setStatus(PaymentStatus.REFUND_INITIATED);
            refundStatus = "INITIATED";
            refundAmount = order.getTotalInr();
        } else {
            order.getPayment().setStatus(PaymentStatus.FAILED);
        }

        order.setStatus(OrderStatus.CANCELLED);
        orderRepo.save(order);

        OrderCancellation cancel = new OrderCancellation();
        cancel.setOrder(order);
        cancel.setCancelledByEmail(actor.getEmail());
        cancel.setCancelledByRole(actor.getRole().name());
        cancel.setReason(reason);
        cancel.setRefundAmountInr(refundAmount);
        cancel.setRefundStatus(refundStatus);
        cancelRepo.save(cancel);

        recordHistory(order, OrderStatus.CANCELLED, actor, "Cancelled: " + reason);
        logService.log(actor, "ORDER_CANCELLED", "ORDER", order.getOrderCode(), reason);
        notifyService.notifyUser(order.getCustomer(), "Order Cancelled",
                "Order " + order.getOrderCode() + " cancelled. Refund: " + refundStatus, "CANCELLATION", order.getOrderCode());
        return toResponse(order);
    }


    public AppDtos.OrderResponse toCustomerResponse(OrderData o) {
        return buildResponse(o, true);
    }

    public AppDtos.OrderResponse toResponse(OrderData o) {
        return buildResponse(o, false);
    }

}
