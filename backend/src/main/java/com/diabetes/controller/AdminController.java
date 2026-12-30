package com.diabetes.controller;

import com.diabetes.dto.AdminDtos.AdminStatsResponse;
import com.diabetes.dto.AdminDtos.AdminUserItem;
import com.diabetes.dto.HospitalDtos.HospitalCreateRequest;
import com.diabetes.dto.HospitalDtos.HospitalResponse;
import com.diabetes.dto.HospitalDtos.ServiceCreateRequest;
import com.diabetes.dto.HospitalDtos.ServiceDto;
import com.diabetes.service.AdminService;
import com.diabetes.service.HospitalLookupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final HospitalLookupService hospitalLookupService;

    public AdminController(AdminService adminService, HospitalLookupService hospitalLookupService) {
        this.adminService = adminService;
        this.hospitalLookupService = hospitalLookupService;
    }

    @GetMapping("/stats")
    public ResponseEntity<AdminStatsResponse> stats() {
        return ResponseEntity.ok(adminService.getStats());
    }

    @GetMapping("/users")
    public ResponseEntity<List<AdminUserItem>> users() {
        return ResponseEntity.ok(adminService.getUsers());
    }

    @GetMapping("/hospitals")
    public ResponseEntity<List<HospitalResponse>> allHospitals() {
        return ResponseEntity.ok(hospitalLookupService.getAllHospitals());
    }

    @PostMapping("/hospitals")
    public ResponseEntity<HospitalResponse> createHospital(@Valid @RequestBody HospitalCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hospitalLookupService.createHospital(request));
    }

    @PutMapping("/hospitals/{id}")
    public ResponseEntity<HospitalResponse> updateHospital(
            @PathVariable Integer id,
            @Valid @RequestBody HospitalCreateRequest request
    ) {
        return ResponseEntity.ok(hospitalLookupService.updateHospital(id, request));
    }

    @DeleteMapping("/hospitals/{id}")
    public ResponseEntity<Void> deleteHospital(@PathVariable Integer id) {
        hospitalLookupService.deleteHospital(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/hospitals/{id}/services")
    public ResponseEntity<ServiceDto> addService(
            @PathVariable Integer id,
            @Valid @RequestBody ServiceCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hospitalLookupService.addService(id, request));
    }

    @PatchMapping("/services/{serviceId}/verify")
    public ResponseEntity<ServiceDto> verifyService(
            @PathVariable Integer serviceId,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean verified = Boolean.TRUE.equals(body.get("verified"));
        return ResponseEntity.ok(hospitalLookupService.toggleServiceVerification(serviceId, verified));
    }
}
