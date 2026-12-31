package com.advising.planner.repository;

import com.advising.planner.model.AcademicPlanStatus;
import com.advising.planner.model.Role;
import com.advising.planner.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    List<User> findAllByOrderByIdAsc();

    List<User> findByRoleOrderByFullNameAsc(Role role);

    List<User> findByRoleAndEnabledTrueAndAccountStatusIgnoreCase(Role role, String accountStatus);

    long countByAcademicProgram_Id(Long programId);

    List<User> findByAcademicProgram_Id(Long programId);

    long countByAssignedAdvisor_Id(Long advisorId);

    List<User> findByTargetCareer_Id(Long careerPathId);

    List<User> findByAssignedAdvisorOrderByFullNameAsc(User advisor);

    long countByAssignedAdvisorAndPlanStatus(User advisor, AcademicPlanStatus status);
}
