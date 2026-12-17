package com.ticketing.notification.controller;

import com.ticketing.notification.config.JwtTokenService;
import com.ticketing.notification.dto.NotificationDtos.DevTokenRequest;
import com.ticketing.notification.dto.NotificationDtos.DevTokenResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth (Dev Helper)", description = "สร้าง JWT Bearer Token สำหรับทดลองยิง API บน Swagger UI")
public class AuthDevController {

    private final JwtTokenService jwtTokenService;

    public AuthDevController(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/dev-token")
    @Operation(summary = "สร้าง Mock JWT Token")
    public DevTokenResponse issueDevToken(@Valid @RequestBody DevTokenRequest request) {
        String token = jwtTokenService.generateToken(request.userId().trim(), request.role().trim());
        return new DevTokenResponse(
                "Bearer",
                token,
                request.userId().trim(),
                request.role().trim().toUpperCase(),
                jwtTokenService.getExpirationSeconds()
        );
    }
}
