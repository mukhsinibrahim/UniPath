package com.advising.planner.repository;

import com.advising.planner.model.Notification;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop10ByRecipientOrderByCreatedAtDesc(User recipient);

    List<Notification> findByRecipientOrderByCreatedAtDesc(User recipient);

    long countByRecipientAndReadFlagFalse(User recipient);

    Optional<Notification> findByIdAndRecipient(Long id, User recipient);

    List<Notification> findByRecipientAndReadFlagFalse(User recipient);
}
