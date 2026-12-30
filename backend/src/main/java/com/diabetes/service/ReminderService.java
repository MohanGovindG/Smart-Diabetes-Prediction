package com.diabetes.service;

import com.diabetes.dto.ReminderDtos.ReminderRequest;
import com.diabetes.dto.ReminderDtos.ReminderResponse;
import com.diabetes.entity.HealthReminder;
import com.diabetes.entity.User;
import com.diabetes.repository.HealthReminderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReminderService {

    private final HealthReminderRepository reminderRepository;

    public ReminderService(HealthReminderRepository reminderRepository) {
        this.reminderRepository = reminderRepository;
    }

    public List<ReminderResponse> getReminders(User user) {
        return reminderRepository.findByUserUserIdOrderByReminderDateAsc(user.getUserId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ReminderResponse create(User user, ReminderRequest req) {
        HealthReminder r = new HealthReminder();
        r.setUser(user);
        r.setReminderType(req.reminderType().trim());
        r.setNotes(req.notes() != null ? req.notes().trim() : null);
        r.setReminderDate(req.reminderDate());
        r.setStatus("PENDING");
        r = reminderRepository.save(r);
        return toResponse(r);
    }

    @Transactional
    public ReminderResponse updateStatus(User user, Integer reminderId, String status) {
        HealthReminder r = reminderRepository.findByReminderIdAndUserUserId(reminderId, user.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Reminder not found."));
        String normalized = status.trim().toUpperCase();
        if (!normalized.equals("PENDING") && !normalized.equals("DONE") && !normalized.equals("CANCELLED")) {
            throw new IllegalArgumentException("Status must be PENDING, DONE, or CANCELLED.");
        }
        r.setStatus(normalized);
        r = reminderRepository.save(r);
        return toResponse(r);
    }

    @Transactional
    public void delete(User user, Integer reminderId) {
        HealthReminder r = reminderRepository.findByReminderIdAndUserUserId(reminderId, user.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("Reminder not found."));
        reminderRepository.delete(r);
    }

    private ReminderResponse toResponse(HealthReminder r) {
        return new ReminderResponse(
                r.getReminderId(),
                r.getReminderType(),
                r.getNotes(),
                r.getReminderDate(),
                r.getStatus(),
                r.getCreatedAt()
        );
    }
}
