package com.example.kyari_backend.service;

import com.example.kyari_backend.entity.ActivityLog;
import com.example.kyari_backend.entity.User;
import com.example.kyari_backend.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;

@Service
public class ActivityLogService {  //(Audit log save karne ka helper)
    private final ActivityLogRepository repo;

    public ActivityLogService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    public void log(User actor, String action, String targetType, String targetId, String details) {
        ActivityLog entry = new ActivityLog();
        entry.setActorId(actor.getId());
        entry.setActorEmail(actor.getEmail());
        entry.setActorRole(actor.getRole().name());
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetails(details);
        repo.save(entry);
    }
}
