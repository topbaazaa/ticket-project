package com.ticketing.notification.controller;

import com.ticketing.notification.config.OpenApiConfig;
import com.ticketing.notification.dto.NotificationDtos.NotificationResponse;
import com.ticketing.notification.dto.NotificationDtos.SendTestNotificationRequest;
import com.ticketing.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME_NAME)
@Tag(name = "Notifications", description = "ดูประวัติการแจ้งเตือนที่เกิดจาก Kafka Fan-out (notification-group) และทดสอบการส่งแจ้งเตือน")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    @Operation(summary = "ดูประวัติการแจ้งเตือนของตนเอง (ดึง userId จาก JWT)")
    public List<NotificationResponse> listMyNotifications(Authentication authentication) {
        return notificationService.listForUser(authentication.getName());
    }

    @GetMapping("/{notificationId}")
    @Operation(summary = "ดูรายละเอียดการแจ้งเตือนตาม ID (ป้องกัน IDOR)")
    public NotificationResponse getNotificationById(@PathVariable UUID notificationId, Authentication authentication) {
        return notificationService.getByIdForUser(authentication.getName(), notificationId);
    }

    @PostMapping("/test")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "ทดสอบส่ง Notification แบบกำหนดเองสำหรับผู้ใช้ปัจจุบัน")
    public NotificationResponse sendTestNotification(
            @Valid @RequestBody SendTestNotificationRequest request,
            Authentication authentication) {
        return notificationService.sendTestNotification(authentication.getName(), request);
    }
}
