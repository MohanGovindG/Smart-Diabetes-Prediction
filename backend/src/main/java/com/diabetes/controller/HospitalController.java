package com.diabetes.controller;

import com.diabetes.dto.HospitalDtos.HospitalResponse;
import com.diabetes.service.HospitalLookupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/hospitals")
public class HospitalController {

    private final HospitalLookupService hospitalLookupService;

    public HospitalController(HospitalLookupService hospitalLookupService) {
        this.hospitalLookupService = hospitalLookupService;
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<HospitalResponse>> findNearby(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(defaultValue = "25") double radiusKm,
            @RequestParam(defaultValue = "false") boolean verifiedOnly
    ) {
        return ResponseEntity.ok(hospitalLookupService.findNearby(lat, lng, radiusKm, verifiedOnly));
    }

    @GetMapping("/{id}")
    public ResponseEntity<HospitalResponse> getById(@PathVariable Integer id) {
        return ResponseEntity.ok(hospitalLookupService.getById(id));
    }
}
