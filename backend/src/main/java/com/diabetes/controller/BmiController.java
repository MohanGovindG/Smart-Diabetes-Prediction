package com.diabetes.controller;

import com.diabetes.dto.BmiDtos.BmiRequest;
import com.diabetes.dto.BmiDtos.BmiResponse;
import com.diabetes.entity.User;
import com.diabetes.service.AuthService;
import com.diabetes.service.BmiService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bmi")
public class BmiController {

    private final BmiService bmiService;
    private final AuthService authService;

    public BmiController(BmiService bmiService, AuthService authService) {
        this.bmiService = bmiService;
        this.authService = authService;
    }

    @PostMapping("/calculate")
    public ResponseEntity<BmiResponse> calculate(
            @Valid @RequestBody BmiRequest request,
            Authentication auth
    ) {
        User user = null;
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getName())) {
            user = authService.getRequiredUserByEmail(auth.getName());
        }
        return ResponseEntity.ok(bmiService.calculate(request, user));
    }
}
