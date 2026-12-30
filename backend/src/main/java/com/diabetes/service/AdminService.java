package com.diabetes.service;

import com.diabetes.dto.AdminDtos.AdminStatsResponse;
import com.diabetes.dto.AdminDtos.AdminUserItem;
import com.diabetes.repository.DiabetesAssessmentRepository;
import com.diabetes.repository.HealthReminderRepository;
import com.diabetes.repository.HospitalRepository;
import com.diabetes.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final DiabetesAssessmentRepository assessmentRepository;
    private final HospitalRepository hospitalRepository;
    private final HealthReminderRepository reminderRepository;

    public AdminService(
            UserRepository userRepository,
            DiabetesAssessmentRepository assessmentRepository,
            HospitalRepository hospitalRepository,
            HealthReminderRepository reminderRepository
    ) {
        this.userRepository = userRepository;
        this.assessmentRepository = assessmentRepository;
        this.hospitalRepository = hospitalRepository;
        this.reminderRepository = reminderRepository;
    }

    public AdminStatsResponse getStats() {
        long verifiedSpecialistHospitals = hospitalRepository.findAll().stream()
                .filter(h -> h.getServices().stream()
                        .anyMatch(s -> Boolean.TRUE.equals(s.getVerified())
                                && HospitalLookupService.isDiabetesSpecialistName(s.getServiceName())))
                .count();

        return new AdminStatsResponse(
                userRepository.count(),
                assessmentRepository.count(),
                hospitalRepository.count(),
                verifiedSpecialistHospitals,
                reminderRepository.countByStatusIgnoreCase("PENDING")
        );
    }

    public List<AdminUserItem> getUsers() {
        return userRepository.findAll().stream()
                .map(u -> new AdminUserItem(
                        u.getUserId(),
                        u.getFullName(),
                        u.getEmail(),
                        u.getPhone(),
                        u.getRole(),
                        assessmentRepository.countByUserUserId(u.getUserId()),
                        u.getCreatedAt()
                ))
                .toList();
    }
}
