package com.advising.planner.service;

import com.advising.planner.dto.AcademicProgramDTO;
import com.advising.planner.dto.ProgramRequestDTO;
import com.advising.planner.model.AcademicLevel;
import com.advising.planner.model.AcademicProgram;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.Course;
import com.advising.planner.model.Opportunity;
import com.advising.planner.model.ProgramRequest;
import com.advising.planner.model.ProgramRequestStatus;
import com.advising.planner.model.User;
import com.advising.planner.repository.AcademicProgramRepository;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.CourseRepository;
import com.advising.planner.repository.OpportunityRepository;
import com.advising.planner.repository.ProgramRequestRepository;
import com.advising.planner.repository.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Admin-only service for Academic Program CRUD, archiving, safe deletion,
 * curriculum linking (Courses, Career Paths, Opportunities), and resolving unlisted ProgramRequests.
 */
@Service
@PreAuthorize("hasRole('ADMIN')")
@Transactional
public class AcademicProgramService {

    private final AcademicProgramRepository academicProgramRepository;
    private final ProgramRequestRepository programRequestRepository;
    private final CourseRepository courseRepository;
    private final CareerPathRepository careerPathRepository;
    private final OpportunityRepository opportunityRepository;
    private final UserRepository userRepository;
    private final InAppNotificationChannel inAppNotificationChannel;

    public AcademicProgramService(
            AcademicProgramRepository academicProgramRepository,
            ProgramRequestRepository programRequestRepository,
            CourseRepository courseRepository,
            CareerPathRepository careerPathRepository,
            OpportunityRepository opportunityRepository,
            UserRepository userRepository,
            InAppNotificationChannel inAppNotificationChannel) {
        this.academicProgramRepository = academicProgramRepository;
        this.programRequestRepository = programRequestRepository;
        this.courseRepository = courseRepository;
        this.careerPathRepository = careerPathRepository;
        this.opportunityRepository = opportunityRepository;
        this.userRepository = userRepository;
        this.inAppNotificationChannel = inAppNotificationChannel;
    }

    @Transactional(readOnly = true)
    public List<AcademicProgramDTO> listPrograms(String searchQuery, String statusFilter) {
        List<AcademicProgram> base;
        if ("active".equalsIgnoreCase(statusFilter)) {
            base = academicProgramRepository.findByActiveTrueOrderByNameAsc();
        } else if ("archived".equalsIgnoreCase(statusFilter)) {
            base = academicProgramRepository.findByActiveFalseOrderByNameAsc();
        } else {
            base = academicProgramRepository.findAllByOrderByNameAsc();
        }

        String trimmed = (searchQuery != null && !searchQuery.isBlank())
                ? searchQuery.trim().toLowerCase(Locale.ROOT)
                : null;

        return base.stream()
                .filter(p -> trimmed == null
                        || (p.getCode() != null && p.getCode().toLowerCase(Locale.ROOT).contains(trimmed))
                        || (p.getName() != null && p.getName().toLowerCase(Locale.ROOT).contains(trimmed))
                        || (p.getDepartment() != null && p.getDepartment().toLowerCase(Locale.ROOT).contains(trimmed)))
                .map(p -> toDto(p, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AcademicProgramDTO> listActivePrograms() {
        return academicProgramRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(p -> toDto(p, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public AcademicProgramDTO getProgramDetail(Long id) {
        AcademicProgram program = academicProgramRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + id));
        return toDto(program, true);
    }

    public AcademicProgramDTO createProgram(AcademicProgramDTO dto) {
        String normalizedCode = normalizeCode(dto.getCode());
        String trimmedName = dto.getName().trim();

        if (academicProgramRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new IllegalArgumentException("Program code '" + normalizedCode + "' already exists.");
        }
        if (academicProgramRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new IllegalArgumentException("Program name '" + trimmedName + "' already exists.");
        }

        AcademicProgram program = new AcademicProgram();
        applyFields(program, dto, normalizedCode, trimmedName);
        program.setActive(true);
        AcademicProgram saved = academicProgramRepository.save(program);

        if (dto.getResolveRequestId() != null) {
            resolvePendingRequestsForCreatedProgram(dto.getResolveRequestId(), saved);
        }

        return toDto(saved, true);
    }

    public AcademicProgramDTO updateProgram(Long id, AcademicProgramDTO dto) {
        AcademicProgram program = academicProgramRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + id));

        String normalizedCode = normalizeCode(dto.getCode());
        String trimmedName = dto.getName().trim();

        if (academicProgramRepository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id)) {
            throw new IllegalArgumentException("Another program with code '" + normalizedCode + "' already exists.");
        }
        if (academicProgramRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new IllegalArgumentException("Another program named '" + trimmedName + "' already exists.");
        }

        applyFields(program, dto, normalizedCode, trimmedName);
        AcademicProgram saved = academicProgramRepository.save(program);

        List<User> enrolledStudents = userRepository.findByAcademicProgram_Id(saved.getId());
        for (User student : enrolledStudents) {
            student.setProgram(saved.getName());
            student.setAcademicLevel(saved.getLevel());
            userRepository.save(student);
        }

        return toDto(saved, true);
    }

    public AcademicProgramDTO toggleActive(Long id) {
        AcademicProgram program = academicProgramRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + id));
        program.setActive(!program.isActive());
        AcademicProgram saved = academicProgramRepository.save(program);
        return toDto(saved, false);
    }

    public void deleteProgram(Long id) {
        AcademicProgram program = academicProgramRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + id));

        long enrolled = userRepository.countByAcademicProgram_Id(id);
        int linkedRecords = program.getCourses().size()
                + program.getCareerPaths().size()
                + program.getOpportunities().size();
        boolean referencedByRequest = programRequestRepository.existsByResolvedProgram_Id(id);

        if (enrolled > 0 || linkedRecords > 0 || referencedByRequest) {
            throw new IllegalStateException(
                    "Cannot delete program " + program.getCode()
                            + " because it has " + enrolled + " enrolled student(s), "
                            + linkedRecords + " linked curriculum record(s)"
                            + (referencedByRequest ? ", and resolved program request history" : "")
                            + ". Archive it instead to safely deactivate without losing records.");
        }

        academicProgramRepository.delete(program);
    }

    public void updateProgramCourses(Long programId, List<Long> courseIds) {
        AcademicProgram program = academicProgramRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + programId));

        Set<Course> updated = new LinkedHashSet<>();
        if (courseIds != null) {
            for (Long courseId : courseIds) {
                if (courseId == null) {
                    continue;
                }
                Course course = courseRepository.findById(courseId)
                        .orElseThrow(() -> new IllegalArgumentException("Course not found with ID: " + courseId));
                updated.add(course);
            }
        }
        program.setCourses(updated);
        academicProgramRepository.save(program);
    }

    public void updateProgramCareers(Long programId, List<Long> careerIds) {
        AcademicProgram program = academicProgramRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + programId));

        Set<CareerPath> updated = new LinkedHashSet<>();
        if (careerIds != null) {
            for (Long careerId : careerIds) {
                if (careerId == null) {
                    continue;
                }
                CareerPath career = careerPathRepository.findById(careerId)
                        .orElseThrow(() -> new IllegalArgumentException("Career path not found with ID: " + careerId));
                updated.add(career);
            }
        }
        program.setCareerPaths(updated);
        academicProgramRepository.save(program);
    }

    public void updateProgramOpportunities(Long programId, List<Long> opportunityIds) {
        AcademicProgram program = academicProgramRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + programId));

        Set<Opportunity> updated = new LinkedHashSet<>();
        if (opportunityIds != null) {
            for (Long opportunityId : opportunityIds) {
                if (opportunityId == null) {
                    continue;
                }
                Opportunity opp = opportunityRepository.findById(opportunityId)
                        .orElseThrow(() -> new IllegalArgumentException("Opportunity not found with ID: " + opportunityId));
                updated.add(opp);
            }
        }
        program.setOpportunities(updated);
        academicProgramRepository.save(program);
    }

    @Transactional(readOnly = true)
    public List<ProgramRequestDTO> listPendingProgramRequests() {
        return programRequestRepository.findByStatusOrderByCreatedAtDesc(ProgramRequestStatus.PENDING).stream()
                .map(this::toRequestDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgramRequestDTO getPendingRequestById(Long requestId) {
        ProgramRequest request = programRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Program request not found with ID: " + requestId));
        if (request.getStatus() != ProgramRequestStatus.PENDING) {
            throw new IllegalArgumentException("Program request has already been resolved.");
        }
        return toRequestDto(request);
    }

    public ProgramRequestDTO mapRequestToExistingProgram(Long requestId, Long programId) {
        if (programId == null) {
            throw new IllegalArgumentException("Please select an active academic program to map this request to.");
        }
        ProgramRequest request = programRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Program request not found with ID: " + requestId));
        if (request.getStatus() != ProgramRequestStatus.PENDING) {
            throw new IllegalStateException("This program request has already been resolved.");
        }

        AcademicProgram targetProgram = academicProgramRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Academic program not found with ID: " + programId));
        if (!targetProgram.isActive()) {
            throw new IllegalArgumentException("Cannot map a student request to an archived program.");
        }

        User student = request.getRequestedBy();
        assignProgramToStudent(student, targetProgram);

        request.setStatus(ProgramRequestStatus.MAPPED);
        request.setResolvedProgram(targetProgram);
        request.setResolvedAt(ZonedDateTime.now(ZoneOffset.UTC));
        ProgramRequest saved = programRequestRepository.save(request);

        String title = "Academic Program Assigned";
        String body = "Your request for '" + request.getRequestedName()
                + "' has been mapped to " + targetProgram.getCode() + " — " + targetProgram.getName()
                + ". Your planner and curriculum recommendations are now ready.";
        inAppNotificationChannel.dispatch(student, title, body, student.getEmail(), "/student/planner");

        return toRequestDto(saved);
    }

    public ProgramRequestDTO dismissProgramRequest(Long requestId, String adminNote) {
        ProgramRequest request = programRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Program request not found with ID: " + requestId));
        if (request.getStatus() != ProgramRequestStatus.PENDING) {
            throw new IllegalStateException("This program request has already been resolved.");
        }

        String trimmedNote = (adminNote != null && !adminNote.isBlank()) ? adminNote.trim() : null;
        request.setStatus(ProgramRequestStatus.DISMISSED);
        request.setAdminNote(trimmedNote);
        request.setResolvedAt(ZonedDateTime.now(ZoneOffset.UTC));
        ProgramRequest saved = programRequestRepository.save(request);

        User student = request.getRequestedBy();
        String title = "Program Request Update";
        String body = "Your request for '" + request.getRequestedName() + "' was dismissed by the Administrator"
                + (trimmedNote != null ? ": " + trimmedNote : ".")
                + " Please choose an active program on your Profile page to unlock full program-scoped planning.";
        inAppNotificationChannel.dispatch(student, title, body, student.getEmail(), "/student/profile");

        return toRequestDto(saved);
    }

    public static AcademicLevel parseAcademicLevel(String rawLevel) {
        if (rawLevel == null || rawLevel.isBlank()) {
            return AcademicLevel.BACHELOR_DEGREE;
        }
        String normalized = rawLevel.trim();
        for (AcademicLevel level : AcademicLevel.values()) {
            if (level.name().equalsIgnoreCase(normalized)
                    || level.getDisplayLabel().equalsIgnoreCase(normalized)) {
                return level;
            }
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (lower.contains("ordinary diploma") || lower.contains("nta 6") || lower.contains("nta level 6")) {
            return AcademicLevel.ORDINARY_DIPLOMA;
        }
        if (lower.contains("higher diploma") || lower.contains("nta 7") || lower.contains("nta level 7")) {
            return AcademicLevel.HIGHER_DIPLOMA;
        }
        if (lower.contains("certificate") || lower.contains("nta 4") || lower.contains("nta 5") || lower.contains("nta level 4")) {
            return AcademicLevel.CERTIFICATE;
        }
        if (lower.contains("postgraduate diploma") || lower.contains("postgraduate certificate")) {
            return AcademicLevel.POSTGRADUATE_DIPLOMA;
        }
        if (lower.contains("master") || lower.contains("postgraduate") || lower.contains("uqf level 9")) {
            return AcademicLevel.MASTERS_DEGREE;
        }
        if (lower.contains("doctor") || lower.contains("phd") || lower.contains("uqf level 10")) {
            return AcademicLevel.DOCTORATE;
        }
        return AcademicLevel.BACHELOR_DEGREE;
    }

    private void resolvePendingRequestsForCreatedProgram(Long primaryRequestId, AcademicProgram createdProgram) {
        ProgramRequest primary = programRequestRepository.findById(primaryRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Program request not found with ID: " + primaryRequestId));
        if (primary.getStatus() != ProgramRequestStatus.PENDING) {
            return;
        }

        Set<ProgramRequest> matchingRequests = new LinkedHashSet<>();
        matchingRequests.add(primary);
        if (primary.getRequestedName() != null && !primary.getRequestedName().isBlank()) {
            matchingRequests.addAll(programRequestRepository.findByStatusAndRequestedNameIgnoreCase(
                    ProgramRequestStatus.PENDING, primary.getRequestedName().trim()));
        }

        ZonedDateTime now = ZonedDateTime.now(ZoneOffset.UTC);
        for (ProgramRequest req : matchingRequests) {
            User student = req.getRequestedBy();
            assignProgramToStudent(student, createdProgram);

            req.setStatus(ProgramRequestStatus.CREATED);
            req.setResolvedProgram(createdProgram);
            req.setResolvedAt(now);
            programRequestRepository.save(req);

            String title = "Academic Program Created & Assigned";
            String body = "Good news! Your requested program '" + req.getRequestedName()
                    + "' has been created as " + createdProgram.getCode() + " — " + createdProgram.getName()
                    + " and assigned to your account. Open your Degree Planner to get started.";
            inAppNotificationChannel.dispatch(student, title, body, student.getEmail(), "/student/planner");
        }
    }

    private void assignProgramToStudent(User student, AcademicProgram program) {
        student.setAcademicProgram(program);
        student.setProgram(program.getName());
        student.setAcademicLevel(program.getLevel());
        if (program.getRequiredCredits() != null) {
            student.setRequiredCredits(program.getRequiredCredits());
        }
        userRepository.save(student);
    }

    private void applyFields(
            AcademicProgram program,
            AcademicProgramDTO dto,
            String normalizedCode,
            String trimmedName) {
        program.setCode(normalizedCode);
        program.setName(trimmedName);
        program.setDepartment(dto.getDepartment() != null && !dto.getDepartment().isBlank()
                ? dto.getDepartment().trim()
                : null);
        program.setLevel(dto.getLevel());
        program.setDurationSemesters(dto.getDurationSemesters() != null
                ? dto.getDurationSemesters()
                : AcademicProgram.defaultDurationForLevel(dto.getLevel()));
        program.setRequiredCredits(dto.getRequiredCredits() != null
                ? dto.getRequiredCredits()
                : (dto.getLevel() != null ? dto.getLevel().getDefaultRequiredCredits() : 360));
        program.setDescription(dto.getDescription() != null && !dto.getDescription().isBlank()
                ? dto.getDescription().trim()
                : null);
    }

    private String normalizeCode(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private AcademicProgramDTO toDto(AcademicProgram program, boolean includeLinkedIds) {
        AcademicProgramDTO dto = new AcademicProgramDTO();
        dto.setId(program.getId());
        dto.setCode(program.getCode());
        dto.setName(program.getName());
        dto.setDepartment(program.getDepartment());
        dto.setLevel(program.getLevel());
        dto.setQualificationLevel(program.getQualificationLevel());
        dto.setDurationSemesters(program.getDurationSemesters());
        dto.setRequiredCredits(program.getRequiredCredits());
        dto.setDescription(program.getDescription());
        dto.setActive(program.isActive());
        dto.setEnrolledStudentCount(program.getId() != null ? userRepository.countByAcademicProgram_Id(program.getId()) : 0L);
        dto.setCourseCount(program.getCourses().size());
        dto.setCareerCount(program.getCareerPaths().size());
        dto.setOpportunityCount(program.getOpportunities().size());

        if (includeLinkedIds) {
            dto.setLinkedCourseIds(program.getCourses().stream().map(Course::getId).toList());
            dto.setLinkedCareerIds(program.getCareerPaths().stream().map(CareerPath::getId).toList());
            dto.setLinkedOpportunityIds(program.getOpportunities().stream().map(Opportunity::getId).toList());
        }
        return dto;
    }

    private ProgramRequestDTO toRequestDto(ProgramRequest request) {
        ProgramRequestDTO dto = new ProgramRequestDTO();
        dto.setId(request.getId());
        dto.setRequestedName(request.getRequestedName());
        dto.setRequestedLevel(request.getRequestedLevel());
        dto.setSuggestedLevel(parseAcademicLevel(request.getRequestedLevel()));
        dto.setRequestedDepartment(request.getRequestedDepartment());
        if (request.getRequestedBy() != null) {
            dto.setStudentId(request.getRequestedBy().getId());
            dto.setStudentName(request.getRequestedBy().getFullName());
            dto.setStudentEmail(request.getRequestedBy().getEmail());
        }
        dto.setStatus(request.getStatus());
        dto.setStatusLabel(request.getStatus().getDisplayLabel());
        if (request.getResolvedProgram() != null) {
            dto.setResolvedProgramId(request.getResolvedProgram().getId());
            dto.setResolvedProgramCode(request.getResolvedProgram().getCode());
            dto.setResolvedProgramName(request.getResolvedProgram().getName());
        }
        dto.setAdminNote(request.getAdminNote());
        dto.setCreatedAt(request.getCreatedAt());
        dto.setResolvedAt(request.getResolvedAt());
        return dto;
    }
}
