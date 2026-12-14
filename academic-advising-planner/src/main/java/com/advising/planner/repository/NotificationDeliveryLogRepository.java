package com.advising.planner.repository;

import com.advising.planner.model.NotificationDeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationDeliveryLogRepository extends JpaRepository<NotificationDeliveryLog, Long> {

    List<NotificationDeliveryLog> findTop25ByOrderBySentAtDesc();

    List<NotificationDeliveryLog> findByRecipientEmailOrderBySentAtDesc(String recipientEmail);
}
