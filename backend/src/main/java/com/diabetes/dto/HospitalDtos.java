package com.diabetes.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class HospitalDtos {

    public record ServiceDto(
            Integer serviceId,
            String serviceName,
            boolean verified,
            LocalDateTime verifiedAt
    ) {}

    public record HospitalResponse(
            Integer hospitalId,
            String hospitalName,
            String address,
            String phone,
            BigDecimal latitude,
            BigDecimal longitude,
            String website,
            String source,
            String verificationStatus,
            boolean hasVerifiedDiabetesSpecialist,
            Double distanceKm,
            String googleMapsUrl,
            List<ServiceDto> services
    ) {}

    public record HospitalCreateRequest(
            @NotBlank(message = "Hospital name is required")
            String hospitalName,

            String address,
            String phone,

            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0")
            @DecimalMax(value = "90.0")
            BigDecimal latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0")
            @DecimalMax(value = "180.0")
            BigDecimal longitude,

            String website,
            String source,
            String verificationStatus
    ) {}

    public record ServiceCreateRequest(
            @NotBlank(message = "Service name is required")
            String serviceName,
            Boolean verified
    ) {}
}
