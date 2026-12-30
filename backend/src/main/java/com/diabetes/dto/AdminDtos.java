package com.diabetes.dto;

import java.time.LocalDateTime;

public class AdminDtos {

    public record AdminStatsResponse(
            long totalUsers,
            long totalAssessments,
            long totalHospitals,
            long verifiedSpecialistHospitals,
            long pendingReminders
    ) {}

    public record AdminUserItem(
            Integer userId,
            String fullName,
            String email,
            String phone,
            String role,
            long assessmentCount,
            LocalDateTime createdAt
    ) {}
}
