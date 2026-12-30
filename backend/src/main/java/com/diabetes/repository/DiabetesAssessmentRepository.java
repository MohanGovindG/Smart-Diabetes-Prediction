package com.diabetes.repository;

import com.diabetes.entity.DiabetesAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DiabetesAssessmentRepository extends JpaRepository<DiabetesAssessment, Integer> {
    List<DiabetesAssessment> findByUserUserIdOrderByAssessmentDateDesc(Integer userId);
    List<DiabetesAssessment> findByUserUserIdOrderByAssessmentDateAsc(Integer userId);
    long countByUserUserId(Integer userId);
}
