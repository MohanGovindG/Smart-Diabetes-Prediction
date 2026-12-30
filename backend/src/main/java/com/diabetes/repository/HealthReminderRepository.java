package com.diabetes.repository;

import com.diabetes.entity.HealthReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HealthReminderRepository extends JpaRepository<HealthReminder, Integer> {
    List<HealthReminder> findByUserUserIdOrderByReminderDateAsc(Integer userId);
    Optional<HealthReminder> findByReminderIdAndUserUserId(Integer reminderId, Integer userId);
    long countByStatusIgnoreCase(String status);
}
