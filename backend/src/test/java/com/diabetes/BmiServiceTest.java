package com.diabetes;

import com.diabetes.dto.BmiDtos.BmiRequest;
import com.diabetes.dto.BmiDtos.BmiResponse;
import com.diabetes.repository.DiabetesAssessmentRepository;
import com.diabetes.service.BmiService;
import com.diabetes.service.HospitalLookupService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class BmiServiceTest {

    private final DiabetesAssessmentRepository repo = Mockito.mock(DiabetesAssessmentRepository.class);
    private final BmiService bmiService = new BmiService(repo);

    @Test
    void calculatesExampleBmiAndDualThresholds() {
        BmiResponse res = bmiService.calculate(
                new BmiRequest(new BigDecimal("170"), new BigDecimal("70"), false),
                null
        );

        assertEquals(new BigDecimal("24.22"), res.bmi());
        assertEquals("Healthy weight (18.5–24.9)", res.category());
        assertEquals("Overweight / At Risk (23.0–24.9)", res.asianIndianCategory());
        assertFalse(res.saved());
    }

    @Test
    void detectsDiabetesSpecialistKeywords() {
        assertTrue(HospitalLookupService.isDiabetesSpecialistName("Diabetes Specialist"));
        assertTrue(HospitalLookupService.isDiabetesSpecialistName("Endocrinology OPD"));
        assertFalse(HospitalLookupService.isDiabetesSpecialistName("General Internal Medicine"));
    }

    @Test
    void rejectsNonPositiveHeight() {
        assertThrows(IllegalArgumentException.class, () ->
                bmiService.computeBmiValue(BigDecimal.ZERO, new BigDecimal("70"))
        );
    }
}
