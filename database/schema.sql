-- Smart Diabetes Risk Prediction System
-- MySQL Database Schema & Initial Seed Data
-- Note: Precise live user coordinates are intentionally NOT stored in the database.

CREATE DATABASE IF NOT EXISTS diabetes_health_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE diabetes_health_db;

-- 1. Users table (Module 1: Registration, Login, Admin role)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    date_of_birth DATE,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Health Profiles table (Module 2: Basic Health Parameters)
CREATE TABLE IF NOT EXISTS health_profiles (
    profile_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNIQUE NOT NULL,
    age INT NOT NULL,
    gender VARCHAR(20),
    height_cm DECIMAL(5,2),
    weight_kg DECIMAL(5,2),
    family_history BOOLEAN NOT NULL DEFAULT FALSE,
    activity_level VARCHAR(30) NOT NULL DEFAULT 'MODERATE',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_profile_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Diabetes Assessments table (Modules 3, 4 & 9: BMI & ML Prediction History)
CREATE TABLE IF NOT EXISTS diabetes_assessments (
    assessment_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    age INT,
    height_cm DECIMAL(5,2),
    weight_kg DECIMAL(5,2),
    bmi DECIMAL(5,2) NOT NULL,
    bmi_category VARCHAR(60),
    asian_indian_bmi_category VARCHAR(60),
    family_history BOOLEAN,
    activity_level VARCHAR(30),
    systolic_bp INT,
    diastolic_bp INT,
    glucose DECIMAL(6,2),
    hba1c DECIMAL(4,2),
    risk_probability DECIMAL(6,5),
    result VARCHAR(80),
    model_version VARCHAR(60),
    contributing_factors TEXT,
    assessment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assessment_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 4. Hospitals table (Modules 7, 8 & 10: Nearby Hospital Finder)
CREATE TABLE IF NOT EXISTS hospitals (
    hospital_id INT AUTO_INCREMENT PRIMARY KEY,
    hospital_name VARCHAR(150) NOT NULL,
    address VARCHAR(255),
    phone VARCHAR(30),
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    website VARCHAR(255),
    source VARCHAR(50) NOT NULL DEFAULT 'SEED_DIRECTORY',
    verification_status VARCHAR(30) NOT NULL DEFAULT 'UNVERIFIED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. Hospital Services table (Distinguishes verified specialist services from general listings)
CREATE TABLE IF NOT EXISTS hospital_services (
    service_id INT AUTO_INCREMENT PRIMARY KEY,
    hospital_id INT NOT NULL,
    service_name VARCHAR(100) NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMP NULL,
    CONSTRAINT fk_service_hospital
        FOREIGN KEY (hospital_id) REFERENCES hospitals(hospital_id) ON DELETE CASCADE
);

-- 6. Health Reminders table
CREATE TABLE IF NOT EXISTS health_reminders (
    reminder_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    reminder_type VARCHAR(100) NOT NULL,
    notes VARCHAR(255),
    reminder_date DATETIME NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reminder_user
        FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Helpful indexes for performance
CREATE INDEX idx_assessments_user_date ON diabetes_assessments(user_id, assessment_date);
CREATE INDEX idx_hospitals_coords ON hospitals(latitude, longitude);
CREATE INDEX idx_services_hospital ON hospital_services(hospital_id);
CREATE INDEX idx_reminders_user ON health_reminders(user_id, reminder_date);

-- =====================================================================
-- SAMPLE HOSPITAL DIRECTORY SEED DATA (Illustrative Indian Metro Entries)
-- Note: Replace or verify via Admin Dashboard before any real-world use.
-- Admin & demo user accounts are seeded by Spring Boot DataInitializer
-- using BCrypt hashing (never insert plain-text passwords in SQL).
-- =====================================================================
INSERT INTO hospitals (hospital_name, address, phone, latitude, longitude, website, source, verification_status)
VALUES
    ('Apollo Sugar Clinic - Greams Road', '21 Greams Lane, Off Greams Road, Chennai, TN 600006', '+91-44-2829-3333', 13.0630000, 80.2518000, 'https://www.apollosugar.com', 'SEED_DEMO_DIRECTORY', 'DEMO_SEEDED'),
    ('Dr. Mohan''s Diabetes Specialities Centre', '6 Conran Smith Road, Gopalapuram, Chennai, TN 600086', '+91-44-4396-8888', 13.0504000, 80.2564000, 'https://drmohans.com', 'SEED_DEMO_DIRECTORY', 'DEMO_SEEDED'),
    ('MIOT International Hospital', '4/112 Mount Poonamallee Road, Manapakkam, Chennai, TN 600089', '+91-44-4200-2288', 13.0213000, 80.1856000, 'https://www.miotinternational.com', 'SEED_DEMO_DIRECTORY', 'GENERAL_LISTING'),
    ('MV Hospital for Diabetes', 'No. 4 West Madha Church Street, Royapuram, Chennai, TN 600013', '+91-44-2595-4913', 13.1135000, 80.2952000, 'https://www.mvdiabetes.com', 'SEED_DEMO_DIRECTORY', 'DEMO_SEEDED'),
    ('Fortis Malar Hospital', '52 1st Main Road, Gandhi Nagar, Adyar, Chennai, TN 600020', '+91-44-4289-2222', 13.0102000, 80.2576000, 'https://www.fortishealthcare.com', 'SEED_DEMO_DIRECTORY', 'GENERAL_LISTING'),
    ('Manipal Hospital - Old Airport Road', '98 HAL Old Airport Road, Bengaluru, KA 560017', '+91-80-2502-4444', 12.9592000, 77.6480000, 'https://www.manipalhospitals.com', 'SEED_DEMO_DIRECTORY', 'GENERAL_LISTING'),
    ('AIIMS - Endocrinology OPD', 'Sri Aurobindo Marg, Ansari Nagar, New Delhi, DL 110029', '+91-11-2658-8500', 28.5672000, 77.2100000, 'https://www.aiims.edu', 'SEED_DEMO_DIRECTORY', 'DEMO_SEEDED'),
    ('St. Johns Medical College Hospital', 'Sarjapur Road, Koramangala, Bengaluru, KA 560034', '+91-80-2206-5000', 12.9298000, 77.6203000, 'https://www.stjohns.in', 'SEED_DEMO_DIRECTORY', 'DEMO_SEEDED');

INSERT INTO hospital_services (hospital_id, service_name, verified, verified_at)
VALUES
    (1, 'Diabetes Specialist', TRUE, NOW()),
    (1, 'Endocrinology', TRUE, NOW()),
    (1, 'HbA1c Screening Lab', TRUE, NOW()),
    (2, 'Diabetes Specialist', TRUE, NOW()),
    (2, 'Diabetic Foot Care', TRUE, NOW()),
    (2, 'Retinopathy Screening', TRUE, NOW()),
    (3, 'General Internal Medicine', FALSE, NULL),
    (3, 'Emergency Care', TRUE, NOW()),
    (4, 'Diabetes Specialist', TRUE, NOW()),
    (4, 'Diabetes Education & Dietetics', TRUE, NOW()),
    (5, 'General Internal Medicine', FALSE, NULL),
    (5, 'Cardiology', TRUE, NOW()),
    (6, 'Endocrinology', FALSE, NULL),
    (6, 'Emergency Care', TRUE, NOW()),
    (7, 'Diabetes Specialist', TRUE, NOW()),
    (7, 'Endocrinology', TRUE, NOW()),
    (8, 'Diabetes Specialist', TRUE, NOW()),
    (8, 'General Internal Medicine', TRUE, NOW());
