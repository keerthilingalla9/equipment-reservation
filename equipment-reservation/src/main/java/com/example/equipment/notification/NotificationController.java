package com.example.equipment.notification;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.example.equipment.notification.dto.NotificationResponse;
import com.example.equipment.user.UserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('USER', 'MANAGER')")
public class NotificationController {

    private final NotificationService notificationService;

    private final UserRepository userRepository;

    // Get authenticated user's notifications
    @GetMapping("/me")
    public List<NotificationResponse> getMyNotifications(Authentication authentication) {

        UUID userId = getAuthenticatedUserId(authentication);

        return notificationService.getMyNotifications(userId);
    }

    // Get unread notification count
    @GetMapping("/me/unread-count")
    public long getUnreadCount(Authentication authentication) {

        UUID userId = getAuthenticatedUserId(authentication);

        return notificationService.getUnreadCount(userId);
    }

    // Mark notification as read
    @PatchMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@PathVariable UUID notificationId, Authentication authentication) {

        UUID userId = getAuthenticatedUserId(authentication);

        notificationService.markAsRead(notificationId, userId);
    }

    private UUID getAuthenticatedUserId(Authentication authentication) {

        return userRepository.findByUsername(authentication.getName()).map(user -> user.getId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
    }
}
