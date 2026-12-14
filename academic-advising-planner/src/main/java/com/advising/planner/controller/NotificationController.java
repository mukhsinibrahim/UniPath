package com.advising.planner.controller;

import com.advising.planner.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

/**
 * Controller allowing authenticated users to mark in-app notifications as read from the header bell.
 */
@Controller
@RequestMapping("/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping("/{id}/read")
    public String markAsRead(
            @PathVariable Long id,
            @RequestParam(value = "redirectTo", required = false) String redirectTo,
            HttpServletRequest request,
            Authentication authentication) {

        notificationService.markAsRead(id);
        return "redirect:" + resolveSafeRedirect(redirectTo, request, authentication);
    }

    @PostMapping("/read-all")
    public String markAllAsRead(
            HttpServletRequest request,
            Authentication authentication) {

        notificationService.markAllAsRead();
        return "redirect:" + resolveSafeRedirect(null, request, authentication);
    }

    private String resolveSafeRedirect(String redirectTo, HttpServletRequest request, Authentication authentication) {
        if (isSafeLocalPath(redirectTo)) {
            return redirectTo;
        }
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            try {
                URI uri = URI.create(referer);
                if (isSafeLocalPath(uri.getPath())) {
                    return uri.getRawQuery() != null ? uri.getPath() + "?" + uri.getRawQuery() : uri.getPath();
                }
            } catch (IllegalArgumentException ignored) {
                // Fall back to role dashboard
            }
        }
        if (authentication != null) {
            boolean isAdvisor = authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADVISOR".equals(a.getAuthority()));
            if (isAdvisor) {
                return "/advisor/dashboard";
            }
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
            if (isAdmin) {
                return "/admin/dashboard";
            }
        }
        return "/student/dashboard";
    }

    private boolean isSafeLocalPath(String path) {
        return path != null
                && path.startsWith("/")
                && !path.startsWith("//")
                && !path.contains("://");
    }
}
