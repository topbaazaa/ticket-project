package com.ticketing.event.controller;

import com.ticketing.event.config.JwtTokenService;
import com.ticketing.event.dto.ApiErrorResponse.DevTokenRequest;
import com.ticketing.event.dto.ApiErrorResponse.DevTokenResponse;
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
    @Operation(summary = "สร้าง Mock JWT Token สำหรับทดสอบ", description = "นำ accessToken ไปใส่ในปุ่ม Authorize ของ Swagger UI")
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
