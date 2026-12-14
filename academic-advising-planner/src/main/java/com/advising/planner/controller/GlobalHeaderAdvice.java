package com.advising.planner.controller;

import com.advising.planner.dto.NotificationDTO;
import com.advising.planner.service.NotificationService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Populates unread notification badge count and recent alerts for the shared top header fragment.
 */
@ControllerAdvice
public class GlobalHeaderAdvice {

    private final NotificationService notificationService;

    public GlobalHeaderAdvice(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @ModelAttribute("unreadNotificationCount")
    public long unreadNotificationCount() {
        if (!isAuthenticatedUser()) {
            return 0L;
        }
        return notificationService.getUnreadCountForCurrentUser();
    }

    @ModelAttribute("recentNotifications")
    public List<NotificationDTO> recentNotifications() {
        if (!isAuthenticatedUser()) {
            return List.of();
        }
        return notificationService.getRecentNotificationsForCurrentUser();
    }

    private boolean isAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null
                && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken)
                && !"anonymousUser".equals(auth.getName());
    }
}
