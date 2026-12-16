package com.advising.planner.controller;

import com.advising.planner.dto.NotificationDTO;
import com.advising.planner.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controller allowing authenticated users to open, read, and acknowledge in-app notifications.
 */
@Controller
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public String notificationHistory(Model model) {
        model.addAttribute("currentUser", notificationService.getCurrentUserDto());
        model.addAttribute("notifications", notificationService.getAllNotificationsForCurrentUser());
        model.addAttribute("pageTitle", "Notification History");
        model.addAttribute("activePage", "notifications");
        return "notifications/history";
    }

    @GetMapping("/notifications/{id}/open")
    public String openAndMarkAsRead(
            @PathVariable Long id,
            HttpServletRequest request,
            Authentication authentication) {

        NotificationDTO dto = notificationService.markAsReadAndGet(id);
        return "redirect:" + resolveSafeRedirect(dto.getLinkUrl(), request, authentication);
    }

    @PostMapping("/notifications/{id}/read")
    public String markAsRead(
            @PathVariable Long id,
            @RequestParam(value = "redirectTo", required = false) String redirectTo,
            HttpServletRequest request,
            Authentication authentication) {

        notificationService.markAsRead(id);
        return "redirect:" + resolveSafeRedirect(redirectTo, request, authentication);
    }

    @PostMapping("/notifications/read-all")
    public String markAllAsRead(
            HttpServletRequest request,
            Authentication authentication) {

        notificationService.markAllAsRead();
        return "redirect:" + resolveSafeRedirect(null, request, authentication);
    }

    @PostMapping("/api/notifications/{id}/read")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> markAsReadApi(@PathVariable Long id) {
        NotificationDTO dto = notificationService.markAsReadAndGet(id);
        long unreadCount = notificationService.getUnreadCountForCurrentUser();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", dto.getId());
        payload.put("title", dto.getTitle());
        payload.put("message", dto.getMessage());
        payload.put("linkUrl", dto.getLinkUrl());
        payload.put("readFlag", dto.isReadFlag());
        payload.put("createdAt", dto.getCreatedAt());
        payload.put("unreadCount", unreadCount);
        return ResponseEntity.ok(payload);
    }

    @PostMapping("/api/notifications/mark-all-read")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> markAllReadApi() {
        notificationService.markAllAsRead();
        return ResponseEntity.ok(Map.of("markedAllRead", true, "unreadCount", 0L));
    }

    @PostMapping("/api/notifications/{id}/delete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteNotificationApi(@PathVariable Long id) {
        notificationService.deleteNotification(id);
        long unreadCount = notificationService.getUnreadCountForCurrentUser();
        return ResponseEntity.ok(Map.of("deletedId", id, "unreadCount", unreadCount));
    }

    @PostMapping("/api/notifications/clear")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> clearAllNotificationsApi() {
        notificationService.clearAllNotificationsForCurrentUser();
        return ResponseEntity.ok(Map.of("cleared", true, "unreadCount", 0L));
    }

    @PostMapping("/notifications/{id}/delete")
    public String deleteNotificationFromHistory(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            notificationService.deleteNotification(id);
            redirectAttributes.addFlashAttribute("successMessage", "Notification deleted.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/clear")
    public String clearAllFromHistory(RedirectAttributes redirectAttributes) {
        notificationService.clearAllNotificationsForCurrentUser();
        redirectAttributes.addFlashAttribute("successMessage", "All notifications cleared.");
        return "redirect:/notifications";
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
