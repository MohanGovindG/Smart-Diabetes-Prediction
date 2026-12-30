package com.diabetes.repository;

import com.diabetes.entity.HospitalService;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HospitalServiceRepository extends JpaRepository<HospitalService, Integer> {
    List<HospitalService> findByHospitalHospitalId(Integer hospitalId);
}
