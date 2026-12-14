package com.advising.planner.repository;

import com.advising.planner.model.Appointment;
import com.advising.planner.model.AppointmentStatus;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByStudentOrderBySlot_StartTimeUtcDesc(User student);

    List<Appointment> findByAdvisorOrderBySlot_StartTimeUtcDesc(User advisor);

    List<Appointment> findByAdvisorAndStatusInAndSlot_StartTimeUtcAfterOrderBySlot_StartTimeUtcAsc(
            User advisor, Collection<AppointmentStatus> statuses, ZonedDateTime now);

    long countByAdvisorAndStatusInAndSlot_StartTimeUtcAfter(
            User advisor, Collection<AppointmentStatus> statuses, ZonedDateTime now);

    long countByAdvisor(User advisor);

    Optional<Appointment> findByIdAndStudent(Long id, User student);

    Optional<Appointment> findByIdAndAdvisor(Long id, User advisor);
}
