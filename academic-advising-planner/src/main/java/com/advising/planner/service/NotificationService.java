package com.advising.planner.service;

import com.advising.planner.dto.DeliveryLogDTO;
import com.advising.planner.dto.NotificationDTO;
import com.advising.planner.dto.UserResponseDTO;
import com.advising.planner.model.Notification;
import com.advising.planner.model.NotificationDeliveryLog;
import com.advising.planner.model.User;
import com.advising.planner.repository.NotificationDeliveryLogRepository;
import com.advising.planner.repository.NotificationRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Service for reading and acknowledging in-app notifications and viewing the Advisor Delivery Outbox.
 */
@Service
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository deliveryLogRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationDeliveryLogRepository deliveryLogRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.userRepository = userRepository;
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public long getUnreadCountForCurrentUser() {
        User currentUser = resolveCurrentUserOrNull();
        if (currentUser == null) {
            return 0L;
        }
        return notificationRepository.countByRecipientAndReadFlagFalse(currentUser);
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<NotificationDTO> getRecentNotificationsForCurrentUser() {
        User currentUser = resolveCurrentUserOrNull();
        if (currentUser == null) {
            return List.of();
        }
        return notificationRepository.findTop10ByRecipientOrderByCreatedAtDesc(currentUser).stream()
                .map(this::toNotificationDto)
                .toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public List<NotificationDTO> getAllNotificationsForCurrentUser() {
        User currentUser = resolveCurrentUserOrNull();
        if (currentUser == null) {
            return List.of();
        }
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(currentUser).stream()
                .map(this::toNotificationDto)
                .toList();
    }

    @PreAuthorize("isAuthenticated()")
    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentUserDto() {
        User user = resolveCurrentUserOrThrow();
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setDepartment(user.getDepartment());
        dto.setProgram(user.getProgram());
        dto.setRegistrationNumber(user.getRegistrationNumber());
        return dto;
    }
    @PreAuthorize("isAuthenticated()")
    public void markAsRead(Long notificationId) {
        markAsReadAndGet(notificationId);
    }

    @PreAuthorize("isAuthenticated()")
    public NotificationDTO markAsReadAndGet(Long notificationId) {
        User currentUser = resolveCurrentUserOrThrow();
        Notification notification = notificationRepository.findByIdAndRecipient(notificationId, currentUser)
                .orElseThrow(() -> {
                    if (notificationRepository.existsById(notificationId)) {
                        return new AccessDeniedException("You cannot modify another user's notification.");
                    }
                    return new IllegalArgumentException("Notification not found.");
                });
        if (!notification.isReadFlag()) {
            notification.setReadFlag(true);
            notification = notificationRepository.saveAndFlush(notification);
        }
        return toNotificationDto(notification);
    }

    @PreAuthorize("isAuthenticated()")
    public void markAllAsRead() {
        User currentUser = resolveCurrentUserOrThrow();
        List<Notification> unread = notificationRepository.findByRecipientAndReadFlagFalse(currentUser);
        if (!unread.isEmpty()) {
            unread.forEach(n -> n.setReadFlag(true));
            notificationRepository.saveAllAndFlush(unread);
        }
    }

    @PreAuthorize("isAuthenticated()")
    public void deleteNotification(Long notificationId) {
        User currentUser = resolveCurrentUserOrThrow();
        Notification notification = notificationRepository.findByIdAndRecipient(notificationId, currentUser)
                .orElseThrow(() -> {
                    if (notificationRepository.existsById(notificationId)) {
                        return new AccessDeniedException("You cannot delete another user's notification.");
                    }
                    return new IllegalArgumentException("Notification not found.");
                });
        notificationRepository.delete(notification);
        notificationRepository.flush();
    }

    @PreAuthorize("isAuthenticated()")
    public void clearAllNotificationsForCurrentUser() {
        User currentUser = resolveCurrentUserOrThrow();
        List<Notification> all = notificationRepository.findByRecipientOrderByCreatedAtDesc(currentUser);
        if (!all.isEmpty()) {
            notificationRepository.deleteAll(all);
            notificationRepository.flush();
        }
    }

    @PreAuthorize("hasRole('ADVISOR')")
    @Transactional(readOnly = true)
    public List<DeliveryLogDTO> getRecentDeliveryLogs() {
        return deliveryLogRepository.findTop25ByOrderBySentAtDesc().stream()
                .map(this::toDeliveryLogDto)
                .toList();
    }

    @PreAuthorize("hasRole('ADVISOR')")
    @Transactional(readOnly = true)
    public long countTotalDeliveryLogs() {
        return deliveryLogRepository.count();
    }

    private User resolveCurrentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        return userRepository.findByEmail(auth.getName().trim().toLowerCase(Locale.ROOT)).orElse(null);
    }

    private User resolveCurrentUserOrThrow() {
        User user = resolveCurrentUserOrNull();
        if (user == null) {
            throw new AccessDeniedException("Authenticated account not found.");
        }
        return user;
    }

    private NotificationDTO toNotificationDto(Notification notification) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId(notification.getId());
        dto.setTitle(notification.getTitle());
        dto.setMessage(notification.getMessage());
        dto.setLinkUrl(notification.getLinkUrl());
        dto.setReadFlag(notification.isReadFlag());
        dto.setCreatedAt(notification.getCreatedAt());
        return dto;
    }

    private DeliveryLogDTO toDeliveryLogDto(NotificationDeliveryLog logEntry) {
        DeliveryLogDTO dto = new DeliveryLogDTO();
        dto.setId(logEntry.getId());
        dto.setRecipientEmail(logEntry.getRecipientEmail());
        dto.setChannelType(logEntry.getChannelType());
        dto.setDestination(logEntry.getDestination());
        dto.setSubject(logEntry.getSubject());
        dto.setPayload(logEntry.getPayload());
        dto.setDeliveryStatus(logEntry.getDeliveryStatus());
        dto.setSentAt(logEntry.getSentAt());
        return dto;
    }
}
