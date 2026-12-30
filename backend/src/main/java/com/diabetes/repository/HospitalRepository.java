package com.diabetes.repository;

import com.diabetes.entity.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HospitalRepository extends JpaRepository<Hospital, Integer> {
    List<Hospital> findAllByOrderByHospitalNameAsc();
}
