package com.advising.planner.repository;

import com.advising.planner.model.ContactType;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentContactMethodRepository extends JpaRepository<StudentContactMethod, Long> {

    List<StudentContactMethod> findByStudentOrderByTypeAsc(User student);

    Optional<StudentContactMethod> findByIdAndStudent(Long id, User student);

    Optional<StudentContactMethod> findByStudentAndTypeAndValueIgnoreCase(User student, ContactType type, String value);

    long countByStudent(User student);
}
