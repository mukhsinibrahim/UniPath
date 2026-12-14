package com.advising.planner.repository;

import com.advising.planner.model.Appointment;
import com.advising.planner.model.AppointmentAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentAuditLogRepository extends JpaRepository<AppointmentAuditLog, Long> {

    List<AppointmentAuditLog> findByAppointmentOrderByChangedAtAsc(Appointment appointment);

    List<AppointmentAuditLog> findByAppointment_IdOrderByChangedAtAsc(Long appointmentId);
}
