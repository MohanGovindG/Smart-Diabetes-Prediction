package com.diabetes.controller;

import com.diabetes.dto.ReminderDtos.ReminderRequest;
import com.diabetes.dto.ReminderDtos.ReminderResponse;
import com.diabetes.dto.ReminderDtos.ReminderStatusRequest;
import com.diabetes.entity.User;
import com.diabetes.service.AuthService;
import com.diabetes.service.ReminderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final AuthService authService;
    private final ReminderService reminderService;

    public ReminderController(AuthService authService, ReminderService reminderService) {
        this.authService = authService;
        this.reminderService = reminderService;
    }

    @GetMapping
    public ResponseEntity<List<ReminderResponse>> list(Authentication auth) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(reminderService.getReminders(user));
    }

    @PostMapping
    public ResponseEntity<ReminderResponse> create(
            Authentication auth,
            @Valid @RequestBody ReminderRequest request
    ) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(reminderService.create(user, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ReminderResponse> updateStatus(
            Authentication auth,
            @PathVariable Integer id,
            @Valid @RequestBody ReminderStatusRequest request
    ) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        return ResponseEntity.ok(reminderService.updateStatus(user, id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(Authentication auth, @PathVariable Integer id) {
        User user = authService.getRequiredUserByEmail(auth.getName());
        reminderService.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
