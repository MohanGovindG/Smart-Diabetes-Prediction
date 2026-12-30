package com.diabetes.service;

import com.diabetes.dto.ProfileDtos.ProfileRequest;
import com.diabetes.dto.ProfileDtos.ProfileResponse;
import com.diabetes.entity.HealthProfile;
import com.diabetes.entity.User;
import com.diabetes.repository.HealthProfileRepository;
import com.diabetes.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final HealthProfileRepository healthProfileRepository;
    private final BmiService bmiService;

    public ProfileService(
            UserRepository userRepository,
            HealthProfileRepository healthProfileRepository,
            BmiService bmiService
    ) {
        this.userRepository = userRepository;
        this.healthProfileRepository = healthProfileRepository;
        this.bmiService = bmiService;
    }

    public ProfileResponse getProfile(User user) {
        HealthProfile profile = healthProfileRepository.findByUserUserId(user.getUserId()).orElse(null);
        return toResponse(user, profile);
    }

    @Transactional
    public ProfileResponse updateProfile(User user, ProfileRequest req) {
        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.phone() != null) {
            user.setPhone(req.phone().trim());
        }
        if (req.dateOfBirth() != null) {
            user.setDateOfBirth(req.dateOfBirth());
        }
        userRepository.save(user);

        String activity = req.activityLevel().trim().toUpperCase();
        if (!activity.equals("LOW") && !activity.equals("MODERATE") && !activity.equals("HIGH")) {
            throw new IllegalArgumentException("Activity level must be LOW, MODERATE, or HIGH.");
        }

        HealthProfile profile = healthProfileRepository.findByUserUserId(user.getUserId())
                .orElseGet(() -> {
                    HealthProfile hp = new HealthProfile();
                    hp.setUser(user);
                    return hp;
                });

        profile.setAge(req.age());
        profile.setGender(req.gender() != null ? req.gender().trim() : null);
        profile.setHeightCm(req.heightCm());
        profile.setWeightKg(req.weightKg());
        profile.setFamilyHistory(req.familyHistory());
        profile.setActivityLevel(activity);
        profile = healthProfileRepository.save(profile);

        return toResponse(user, profile);
    }

    private ProfileResponse toResponse(User user, HealthProfile profile) {
        BigDecimal bmi = null;
        String whoCat = null;
        String asianCat = null;
        if (profile != null && profile.getHeightCm() != null && profile.getWeightKg() != null) {
            bmi = bmiService.computeBmiValue(profile.getHeightCm(), profile.getWeightKg());
            whoCat = bmiService.classifyConventionalWho(bmi);
            asianCat = bmiService.classifyAsianIndian(bmi);
        }

        return new ProfileResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getDateOfBirth(),
                user.getRole(),
                profile != null ? profile.getAge() : null,
                profile != null ? profile.getGender() : null,
                profile != null ? profile.getHeightCm() : null,
                profile != null ? profile.getWeightKg() : null,
                profile != null ? profile.getFamilyHistory() : false,
                profile != null ? profile.getActivityLevel() : "MODERATE",
                bmi,
                whoCat,
                asianCat,
                profile != null ? profile.getUpdatedAt() : null
        );
    }
}
