package com.hospital.booking.controller;

import com.hospital.booking.dto.NotificationView;
import com.hospital.booking.security.AppUserPrincipal;
import com.hospital.booking.service.NotificationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationView> notifications(@AuthenticationPrincipal AppUserPrincipal principal) {
        return notificationService.findForUser(principal.id());
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal AppUserPrincipal principal) {
        return Map.of("count", notificationService.unreadCount(principal.id()));
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationView markRead(@AuthenticationPrincipal AppUserPrincipal principal,
                                     @PathVariable Long notificationId) {
        return notificationService.markRead(principal.id(), notificationId);
    }
}
