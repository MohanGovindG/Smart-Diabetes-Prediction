package com.diabetes.config;

import com.diabetes.entity.HealthProfile;
import com.diabetes.entity.Hospital;
import com.diabetes.entity.HospitalService;
import com.diabetes.entity.User;
import com.diabetes.repository.HealthProfileRepository;
import com.diabetes.repository.HospitalRepository;
import com.diabetes.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Seeds default demo accounts (with BCrypt password hashes) and sample hospital
 * listings if the database is empty. Safe to run repeatedly.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final HealthProfileRepository healthProfileRepository;
    private final HospitalRepository hospitalRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            HealthProfileRepository healthProfileRepository,
            HospitalRepository hospitalRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.healthProfileRepository = healthProfileRepository;
        this.hospitalRepository = hospitalRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        seedHospitals();
    }

    private void seedUsers() {
        if (!userRepository.existsByEmailIgnoreCase("admin@smartdiabetes.local")) {
            User admin = new User();
            admin.setFullName("System Administrator");
            admin.setEmail("admin@smartdiabetes.local");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
            admin.setPhone("+91-44-0000-0000");
            admin.setRole("ADMIN");
            userRepository.save(admin);
            log.info("Seeded default ADMIN account: admin@smartdiabetes.local (change password before deployment)");
        }

        if (!userRepository.existsByEmailIgnoreCase("demo@smartdiabetes.local")) {
            User demo = new User();
            demo.setFullName("Demo Patient");
            demo.setEmail("demo@smartdiabetes.local");
            demo.setPasswordHash(passwordEncoder.encode("Demo@123"));
            demo.setPhone("+91-90000-12345");
            demo.setDateOfBirth(LocalDate.of(1992, 5, 14));
            demo.setRole("USER");
            demo = userRepository.save(demo);

            HealthProfile profile = new HealthProfile();
            profile.setUser(demo);
            profile.setAge(34);
            profile.setGender("Male");
            profile.setHeightCm(new BigDecimal("170.00"));
            profile.setWeightKg(new BigDecimal("70.00"));
            profile.setFamilyHistory(true);
            profile.setActivityLevel("MODERATE");
            healthProfileRepository.save(profile);
            log.info("Seeded default USER account: demo@smartdiabetes.local");
        }
    }

    private void seedHospitals() {
        if (hospitalRepository.count() > 0) {
            return;
        }
        List<Hospital> samples = List.of(
                createHospital(
                        "Apollo Sugar Clinic - Greams Road",
                        "21 Greams Lane, Off Greams Road, Chennai, TN 600006",
                        "+91-44-2829-3333",
                        "13.0630000", "80.2518000",
                        "https://www.apollosugar.com",
                        "DEMO_SEEDED",
                        List.of(
                                new ServiceSeed("Diabetes Specialist", true),
                                new ServiceSeed("Endocrinology", true),
                                new ServiceSeed("HbA1c Screening Lab", true)
                        )
                ),
                createHospital(
                        "Dr. Mohan's Diabetes Specialities Centre",
                        "6 Conran Smith Road, Gopalapuram, Chennai, TN 600086",
                        "+91-44-4396-8888",
                        "13.0504000", "80.2564000",
                        "https://drmohans.com",
                        "DEMO_SEEDED",
                        List.of(
                                new ServiceSeed("Diabetes Specialist", true),
                                new ServiceSeed("Diabetic Foot Care", true),
                                new ServiceSeed("Retinopathy Screening", true)
                        )
                ),
                createHospital(
                        "MIOT International Hospital",
                        "4/112 Mount Poonamallee Road, Manapakkam, Chennai, TN 600089",
                        "+91-44-4200-2288",
                        "13.0213000", "80.1856000",
                        "https://www.miotinternational.com",
                        "GENERAL_LISTING",
                        List.of(
                                new ServiceSeed("General Internal Medicine", false),
                                new ServiceSeed("Emergency Care", true)
                        )
                ),
                createHospital(
                        "MV Hospital for Diabetes",
                        "No. 4 West Madha Church Street, Royapuram, Chennai, TN 600013",
                        "+91-44-2595-4913",
                        "13.1135000", "80.2952000",
                        "https://www.mvdiabetes.com",
                        "DEMO_SEEDED",
                        List.of(
                                new ServiceSeed("Diabetes Specialist", true),
                                new ServiceSeed("Diabetes Education & Dietetics", true)
                        )
                ),
                createHospital(
                        "Fortis Malar Hospital",
                        "52 1st Main Road, Gandhi Nagar, Adyar, Chennai, TN 600020",
                        "+91-44-4289-2222",
                        "13.0102000", "80.2576000",
                        "https://www.fortishealthcare.com",
                        "GENERAL_LISTING",
                        List.of(
                                new ServiceSeed("General Internal Medicine", false),
                                new ServiceSeed("Cardiology", true)
                        )
                ),
                createHospital(
                        "Manipal Hospital - Old Airport Road",
                        "98 HAL Old Airport Road, Bengaluru, KA 560017",
                        "+91-80-2502-4444",
                        "12.9592000", "77.6480000",
                        "https://www.manipalhospitals.com",
                        "GENERAL_LISTING",
                        List.of(
                                new ServiceSeed("Endocrinology", false),
                                new ServiceSeed("Emergency Care", true)
                        )
                ),
                createHospital(
                        "St. Johns Medical College Hospital",
                        "Sarjapur Road, Koramangala, Bengaluru, KA 560034",
                        "+91-80-2206-5000",
                        "12.9298000", "77.6203000",
                        "https://www.stjohns.in",
                        "DEMO_SEEDED",
                        List.of(
                                new ServiceSeed("Diabetes Specialist", true),
                                new ServiceSeed("General Internal Medicine", true)
                        )
                ),
                createHospital(
                        "AIIMS - Endocrinology OPD",
                        "Sri Aurobindo Marg, Ansari Nagar, New Delhi, DL 110029",
                        "+91-11-2658-8500",
                        "28.5672000", "77.2100000",
                        "https://www.aiims.edu",
                        "DEMO_SEEDED",
                        List.of(
                                new ServiceSeed("Diabetes Specialist", true),
                                new ServiceSeed("Endocrinology", true)
                        )
                )
        );
        hospitalRepository.saveAll(samples);
        log.info("Seeded {} sample hospital directory records.", samples.size());
    }

    private record ServiceSeed(String name, boolean verified) {}

    private Hospital createHospital(
            String name, String address, String phone,
            String lat, String lon, String website,
            String verificationStatus, List<ServiceSeed> serviceSeeds
    ) {
        Hospital h = new Hospital();
        h.setHospitalName(name);
        h.setAddress(address);
        h.setPhone(phone);
        h.setLatitude(new BigDecimal(lat));
        h.setLongitude(new BigDecimal(lon));
        h.setWebsite(website);
        h.setSource("SEED_DEMO_DIRECTORY");
        h.setVerificationStatus(verificationStatus);

        for (ServiceSeed s : serviceSeeds) {
            HospitalService hs = new HospitalService();
            hs.setHospital(h);
            hs.setServiceName(s.name());
            hs.setVerified(s.verified());
            hs.setVerifiedAt(s.verified() ? LocalDateTime.now() : null);
            h.getServices().add(hs);
        }
        return h;
    }
}
