package com.example.kyari_backend.controller;

import com.example.kyari_backend.entity.Notification;
import com.example.kyari_backend.repository.NotificationRepository;
import com.example.kyari_backend.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository repo;
    private final UserRepository userRepo;

    public NotificationController(NotificationRepository repo, UserRepository userRepo) {
        this.repo = repo;
        this.userRepo = userRepo;
    }

    @GetMapping
    public List<Notification> myNotifications(Authentication auth) {
        Long userId = userRepo.findByEmail(auth.getName()).orElseThrow().getId();
        return repo.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @PatchMapping("/{id}/read")
    public void markRead(@PathVariable Long id) {
        Notification n = repo.findById(id).orElseThrow();
        n.setRead(true);
        repo.save(n);
    }
}
