package com.diabetes.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "diabetes_assessments")
public class DiabetesAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assessment_id")
    private Integer assessmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "age")
    private Integer age;

    @Column(name = "height_cm", precision = 5, scale = 2)
    private BigDecimal heightCm;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "bmi", nullable = false, precision = 5, scale = 2)
    private BigDecimal bmi;

    @Column(name = "bmi_category", length = 60)
    private String bmiCategory;

    @Column(name = "asian_indian_bmi_category", length = 60)
    private String asianIndianBmiCategory;

    @Column(name = "family_history")
    private Boolean familyHistory;

    @Column(name = "activity_level", length = 30)
    private String activityLevel;

    @Column(name = "systolic_bp")
    private Integer systolicBp;

    @Column(name = "diastolic_bp")
    private Integer diastolicBp;

    @Column(name = "glucose", precision = 6, scale = 2)
    private BigDecimal glucose;

    @Column(name = "hba1c", precision = 4, scale = 2)
    private BigDecimal hba1c;

    @Column(name = "risk_probability", precision = 6, scale = 5)
    private BigDecimal riskProbability;

    @Column(name = "result", length = 80)
    private String result;

    @Column(name = "model_version", length = 60)
    private String modelVersion;

    @Column(name = "contributing_factors", columnDefinition = "TEXT")
    private String contributingFactors;

    @Column(name = "assessment_date", nullable = false, updatable = false)
    private LocalDateTime assessmentDate;

    @PrePersist
    protected void onCreate() {
        if (this.assessmentDate == null) {
            this.assessmentDate = LocalDateTime.now();
        }
    }

    public Integer getAssessmentId() { return assessmentId; }
    public void setAssessmentId(Integer assessmentId) { this.assessmentId = assessmentId; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }

    public BigDecimal getHeightCm() { return heightCm; }
    public void setHeightCm(BigDecimal heightCm) { this.heightCm = heightCm; }

    public BigDecimal getWeightKg() { return weightKg; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }

    public BigDecimal getBmi() { return bmi; }
    public void setBmi(BigDecimal bmi) { this.bmi = bmi; }

    public String getBmiCategory() { return bmiCategory; }
    public void setBmiCategory(String bmiCategory) { this.bmiCategory = bmiCategory; }

    public String getAsianIndianBmiCategory() { return asianIndianBmiCategory; }
    public void setAsianIndianBmiCategory(String asianIndianBmiCategory) { this.asianIndianBmiCategory = asianIndianBmiCategory; }

    public Boolean getFamilyHistory() { return familyHistory; }
    public void setFamilyHistory(Boolean familyHistory) { this.familyHistory = familyHistory; }

    public String getActivityLevel() { return activityLevel; }
    public void setActivityLevel(String activityLevel) { this.activityLevel = activityLevel; }

    public Integer getSystolicBp() { return systolicBp; }
    public void setSystolicBp(Integer systolicBp) { this.systolicBp = systolicBp; }

    public Integer getDiastolicBp() { return diastolicBp; }
    public void setDiastolicBp(Integer diastolicBp) { this.diastolicBp = diastolicBp; }

    public BigDecimal getGlucose() { return glucose; }
    public void setGlucose(BigDecimal glucose) { this.glucose = glucose; }

    public BigDecimal getHba1c() { return hba1c; }
    public void setHba1c(BigDecimal hba1c) { this.hba1c = hba1c; }

    public BigDecimal getRiskProbability() { return riskProbability; }
    public void setRiskProbability(BigDecimal riskProbability) { this.riskProbability = riskProbability; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

    public String getContributingFactors() { return contributingFactors; }
    public void setContributingFactors(String contributingFactors) { this.contributingFactors = contributingFactors; }

    public LocalDateTime getAssessmentDate() { return assessmentDate; }
    public void setAssessmentDate(LocalDateTime assessmentDate) { this.assessmentDate = assessmentDate; }
}
