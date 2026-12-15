package com.example.kyari_backend.service;

import com.example.kyari_backend.entity.Notification;
import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.repository.NotificationRepository;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    private final NotificationRepository repo;

    public NotificationService(NotificationRepository repo) {
        this.repo = repo;
    }

    public void notifyUser(User user, String title, String message, String type, String referenceId) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setReferenceId(referenceId);
        repo.save(n);
    }
}
