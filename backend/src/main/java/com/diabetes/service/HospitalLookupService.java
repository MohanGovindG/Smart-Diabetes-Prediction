package com.diabetes.service;

import com.diabetes.dto.HospitalDtos.*;
import com.diabetes.entity.Hospital;
import com.diabetes.entity.HospitalService;
import com.diabetes.repository.HospitalRepository;
import com.diabetes.repository.HospitalServiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Module 7: Nearby Hospital & Verified Diabetes Specialist Directory Service.
 * Uses the Haversine formula to compute distances without storing user coordinates.
 */
@Service
public class HospitalLookupService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final HospitalRepository hospitalRepository;
    private final HospitalServiceRepository serviceRepository;

    public HospitalLookupService(
            HospitalRepository hospitalRepository,
            HospitalServiceRepository serviceRepository
    ) {
        this.hospitalRepository = hospitalRepository;
        this.serviceRepository = serviceRepository;
    }

    public List<HospitalResponse> findNearby(
            Double lat,
            Double lon,
            double radiusKm,
            boolean verifiedSpecialistOnly
    ) {
        List<Hospital> all = hospitalRepository.findAllByOrderByHospitalNameAsc();

        return all.stream()
                .map(h -> {
                    Double dist = (lat != null && lon != null)
                            ? round2(haversineKm(lat, lon, h.getLatitude().doubleValue(), h.getLongitude().doubleValue()))
                            : null;
                    return toResponse(h, dist);
                })
                .filter(h -> lat == null || lon == null || h.distanceKm() <= radiusKm)
                .filter(h -> !verifiedSpecialistOnly || h.hasVerifiedDiabetesSpecialist())
                .sorted(Comparator.comparing(
                        h -> h.distanceKm() != null ? h.distanceKm() : Double.MAX_VALUE
                ))
                .toList();
    }

    public List<HospitalResponse> getAllHospitals() {
        return hospitalRepository.findAllByOrderByHospitalNameAsc()
                .stream()
                .map(h -> toResponse(h, null))
                .toList();
    }

    public HospitalResponse getById(Integer id) {
        Hospital h = hospitalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Hospital not found with id: " + id));
        return toResponse(h, null);
    }

    @Transactional
    public HospitalResponse createHospital(HospitalCreateRequest req) {
        Hospital h = new Hospital();
        applyFields(h, req);
        h = hospitalRepository.save(h);
        return toResponse(h, null);
    }

    @Transactional
    public HospitalResponse updateHospital(Integer id, HospitalCreateRequest req) {
        Hospital h = hospitalRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Hospital not found with id: " + id));
        applyFields(h, req);
        h = hospitalRepository.save(h);
        return toResponse(h, null);
    }

    @Transactional
    public void deleteHospital(Integer id) {
        if (!hospitalRepository.existsById(id)) {
            throw new IllegalArgumentException("Hospital not found with id: " + id);
        }
        hospitalRepository.deleteById(id);
    }

    @Transactional
    public ServiceDto addService(Integer hospitalId, ServiceCreateRequest req) {
        Hospital h = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new IllegalArgumentException("Hospital not found with id: " + hospitalId));

        HospitalService s = new HospitalService();
        s.setHospital(h);
        s.setServiceName(req.serviceName().trim());
        boolean verified = Boolean.TRUE.equals(req.verified());
        s.setVerified(verified);
        s.setVerifiedAt(verified ? LocalDateTime.now() : null);
        s = serviceRepository.save(s);
        h.getServices().add(s);

        updateHospitalVerificationSummary(h);
        return new ServiceDto(s.getServiceId(), s.getServiceName(), s.getVerified(), s.getVerifiedAt());
    }

    @Transactional
    public ServiceDto toggleServiceVerification(Integer serviceId, boolean verified) {
        HospitalService s = serviceRepository.findById(serviceId)
                .orElseThrow(() -> new IllegalArgumentException("Hospital service not found with id: " + serviceId));
        s.setVerified(verified);
        s.setVerifiedAt(verified ? LocalDateTime.now() : null);
        s = serviceRepository.save(s);
        updateHospitalVerificationSummary(s.getHospital());
        return new ServiceDto(s.getServiceId(), s.getServiceName(), s.getVerified(), s.getVerifiedAt());
    }

    private void updateHospitalVerificationSummary(Hospital h) {
        boolean hasVerifiedSpecialist = h.getServices().stream()
                .anyMatch(s -> Boolean.TRUE.equals(s.getVerified()) && isDiabetesSpecialistName(s.getServiceName()));
        if (hasVerifiedSpecialist) {
            h.setVerificationStatus("VERIFIED_SPECIALIST");
            hospitalRepository.save(h);
        }
    }

    private void applyFields(Hospital h, HospitalCreateRequest req) {
        h.setHospitalName(req.hospitalName().trim());
        h.setAddress(req.address() != null ? req.address().trim() : null);
        h.setPhone(req.phone() != null ? req.phone().trim() : null);
        h.setLatitude(req.latitude());
        h.setLongitude(req.longitude());
        h.setWebsite(req.website() != null ? req.website().trim() : null);
        h.setSource(req.source() != null && !req.source().isBlank() ? req.source().trim() : "ADMIN_ENTRY");
        h.setVerificationStatus(
                req.verificationStatus() != null && !req.verificationStatus().isBlank()
                        ? req.verificationStatus().trim().toUpperCase()
                        : "UNVERIFIED"
        );
    }

    public HospitalResponse toResponse(Hospital h, Double distanceKm) {
        List<ServiceDto> services = h.getServices().stream()
                .map(s -> new ServiceDto(s.getServiceId(), s.getServiceName(), Boolean.TRUE.equals(s.getVerified()), s.getVerifiedAt()))
                .toList();

        boolean hasVerifiedSpecialist = services.stream()
                .anyMatch(s -> s.verified() && isDiabetesSpecialistName(s.serviceName()));

        String mapsUrl = String.format(
                "https://www.google.com/maps/dir/?api=1&destination=%s,%s",
                h.getLatitude().toPlainString(),
                h.getLongitude().toPlainString()
        );

        return new HospitalResponse(
                h.getHospitalId(),
                h.getHospitalName(),
                h.getAddress(),
                h.getPhone(),
                h.getLatitude(),
                h.getLongitude(),
                h.getWebsite(),
                h.getSource(),
                h.getVerificationStatus(),
                hasVerifiedSpecialist,
                distanceKm,
                mapsUrl,
                services
        );
    }

    public static boolean isDiabetesSpecialistName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.contains("diabetes") || lower.contains("diabetolog") || lower.contains("endocrin");
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
