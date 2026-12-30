package com.diabetes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class ReminderDtos {

    public record ReminderRequest(
            @NotBlank(message = "Reminder type is required")
            String reminderType,
            String notes,
            @NotNull(message = "Reminder date is required")
            LocalDateTime reminderDate
    ) {}

    public record ReminderStatusRequest(
            @NotBlank(message = "Status is required")
            String status
    ) {}

    public record ReminderResponse(
            Integer reminderId,
            String reminderType,
            String notes,
            LocalDateTime reminderDate,
            String status,
            LocalDateTime createdAt
    ) {}
}
