package com.example.kyari_backend.controller;


import com.example.kyari_backend.dto.AppDtos;
import com.example.kyari_backend.entity.OrderStatusHistory;
import com.example.kyari_backend.repository.OrderRepository;
import com.example.kyari_backend.repository.OrderStatusHistoryRepository;
import com.example.kyari_backend.repository.UserRepository;
import com.example.kyari_backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class CustomerOrderController {
    private final OrderService orderService;
    private final OrderRepository orderRepo;
    private final UserRepository userRepo;
    private final OrderStatusHistoryRepository historyRepo;

    public CustomerOrderController(OrderService orderService, OrderRepository orderRepo,
                                   UserRepository userRepo, OrderStatusHistoryRepository historyRepo) {
        this.orderService = orderService;
        this.orderRepo = orderRepo;
        this.userRepo = userRepo;
        this.historyRepo = historyRepo;
    }

    @PostMapping
    public AppDtos.OrderResponse placeOrder(Authentication auth, @Valid @RequestBody AppDtos.PlaceOrderRequest req) {
        return orderService.placeOrder(auth.getName(), req);
        //return orderService.toCustomerResponse(orderService.placeOrder(auth.getName(), req));
    }

    @GetMapping("/my")
    public List<AppDtos.OrderResponse> myOrders(Authentication auth) {
        Long customerId = userRepo.findByEmail(auth.getName()).orElseThrow().getId();
        return orderRepo.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(orderService::toResponse).toList();
    }

    @GetMapping("/{id}/timeline")
    public List<OrderStatusHistory> timeline(@PathVariable Long id) {
        return historyRepo.findByOrderIdOrderByChangedAtAsc(id);
    }

    @PostMapping("/{id}/cancel")
    public AppDtos.OrderResponse cancel(Authentication auth, @PathVariable Long id, @Valid @RequestBody AppDtos.CancelOrderRequest req) {
        return orderService.cancelOrder(auth.getName(), id, req.reason());
    }
}