package com.example.kyari_backend.controller;
import com.example.kyari_backend.dto.AppDtos;
import com.example.kyari_backend.repository.OrderRepository;
import com.example.kyari_backend.repository.UserRepository;
import com.example.kyari_backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/delivery")
public class DeliveryController {
    private final OrderRepository orderRepo;
    private final UserRepository userRepo;
    private final OrderService orderService;

    public DeliveryController(OrderRepository orderRepo, UserRepository userRepo, OrderService orderService) {
        this.orderRepo = orderRepo;
        this.userRepo = userRepo;
        this.orderService = orderService;
    }

    @GetMapping("/orders")
    public List<AppDtos.OrderResponse> assignedOrders(Authentication auth) {
        Long boyId = userRepo.findByEmail(auth.getName()).orElseThrow().getId();
        return orderRepo.findByDeliveryBoyIdOrderByCreatedAtDesc(boyId).stream()
                .map(orderService::toResponse).toList();
    }

    @PatchMapping("/orders/{id}/status")
    public AppDtos.OrderResponse updateStatus(Authentication auth, @PathVariable Long id, @Valid @RequestBody AppDtos.UpdateStatusRequest req) {
        return orderService.updateDeliveryStatus(auth.getName(), id, req.status(), req.remarks());
    }

    @PostMapping("/orders/{id}/verify-delivery")
    public AppDtos.OrderResponse verifyDelivery(Authentication auth, @PathVariable Long id, @Valid @RequestBody AppDtos.VerifyOtpRequest req) {
        return orderService.verifyOtpAndDeliver(auth.getName(), id, req.otp());
    }

    @PostMapping("/orders/{id}/resend-otp")
    public AppDtos.OrderResponse resendOtp(Authentication auth, @PathVariable Long id) {
        return orderService.resendDeliveryOtp(auth.getName(), id);
    }
}
