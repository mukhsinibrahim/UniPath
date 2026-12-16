package com.advising.planner.service;

import com.advising.planner.dto.ContactMethodDTO;
import com.advising.planner.model.ContactType;
import com.advising.planner.model.StudentContactMethod;
import com.advising.planner.model.User;
import com.advising.planner.repository.StudentContactMethodRepository;
import com.advising.planner.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Student-only service for opt-in multi-channel contact preferences, demo OTP verification,
 * and self-service password updates.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional
public class StudentContactService {

    private static final Logger log = LoggerFactory.getLogger(StudentContactService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+[1-9]\\d{8,14}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private final UserRepository userRepository;
    private final StudentContactMethodRepository contactMethodRepository;
    private final DegreeAuditService degreeAuditService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;

    public StudentContactService(
            UserRepository userRepository,
            StudentContactMethodRepository contactMethodRepository,
            DegreeAuditService degreeAuditService,
            FileStorageService fileStorageService,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.contactMethodRepository = contactMethodRepository;
        this.degreeAuditService = degreeAuditService;
        this.fileStorageService = fileStorageService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<ContactMethodDTO> getContactMethods() {
        User student = degreeAuditService.resolveCurrentStudent();
        return contactMethodRepository.findByStudentOrderByTypeAsc(student)
                .stream()
                .map(c -> toDto(c, null))
                .toList();
    }

    /**
     * Adds or updates an opted-in contact method and generates a 6-digit demo OTP code.
     */
    public ContactMethodDTO addOrUpdateContactMethod(ContactMethodDTO dto) {
        User student = degreeAuditService.resolveCurrentStudent();

        if (!dto.isConsentGiven()) {
            throw new IllegalArgumentException(
                    "Explicit opt-in consent is required to receive academic advising & appointment alerts.");
        }

        String normalizedValue = validateAndNormalizeContactValue(dto.getType(), dto.getValue());

        StudentContactMethod contact = contactMethodRepository
                .findByStudentAndTypeAndValueIgnoreCase(student, dto.getType(), normalizedValue)
                .orElseGet(StudentContactMethod::new);

        String otpCode = generateSixDigitOtp();
        contact.setStudent(student);
        contact.setType(dto.getType());
        contact.setValue(normalizedValue);
        contact.setVerified(false);
        contact.setActive(true);
        contact.setConsentGivenAt(LocalDateTime.now());
        contact.setOtpCode(otpCode);

        StudentContactMethod saved = contactMethodRepository.save(contact);
        log.info("Demo OTP generated for student [{}] channel [{} - {}]: {}",
                student.getEmail(), saved.getType(), saved.getValue(), otpCode);

        return toDto(saved, otpCode);
    }

    /**
     * Generates a fresh 6-digit OTP code for an unverified contact method owned by the student.
     */
    public ContactMethodDTO resendOtp(Long contactId) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentContactMethod contact = findOwnedContact(student, contactId);

        String otpCode = generateSixDigitOtp();
        contact.setVerified(false);
        contact.setOtpCode(otpCode);
        StudentContactMethod saved = contactMethodRepository.save(contact);

        log.info("Demo OTP re-generated for student [{}] channel [{} - {}]: {}",
                student.getEmail(), saved.getType(), saved.getValue(), otpCode);

        return toDto(saved, otpCode);
    }

    /**
     * Verifies a contact method's 6-digit OTP code for the supplied student (with ownership enforcement).
     */
    public ContactMethodDTO verifyOtp(User student, Long contactId, String code) {
        degreeAuditService.assertOwnership(student);
        StudentContactMethod contact = findOwnedContact(student, contactId);

        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Please enter the 6-digit verification code.");
        }
        if (contact.getOtpCode() == null || !contact.getOtpCode().equals(code.trim())) {
            throw new IllegalArgumentException("Invalid verification code. Please check the OTP and try again.");
        }

        contact.setVerified(true);
        contact.setOtpCode(null);
        StudentContactMethod saved = contactMethodRepository.save(contact);
        return toDto(saved, null);
    }

    public ContactMethodDTO verifyOtp(Long contactId, String code) {
        return verifyOtp(degreeAuditService.resolveCurrentStudent(), contactId, code);
    }

    public ContactMethodDTO toggleActive(Long contactId) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentContactMethod contact = findOwnedContact(student, contactId);
        contact.setActive(!contact.isActive());
        StudentContactMethod saved = contactMethodRepository.save(contact);
        return toDto(saved, null);
    }

    public void deleteContactMethod(Long contactId) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentContactMethod contact = findOwnedContact(student, contactId);
        contactMethodRepository.delete(contact);
    }

    public void changePassword(String currentPassword, String newPassword, String confirmPassword) {
        User student = degreeAuditService.resolveCurrentStudent();

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, student.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("New password must be at least 6 characters long.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("New password and confirmation password do not match.");
        }

        student.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(student);
    }

    public String updateAvatar(MultipartFile avatarFile) {
        User student = degreeAuditService.resolveCurrentStudent();
        String avatarUrl = fileStorageService.storeAvatar(avatarFile);
        student.setAvatarUrl(avatarUrl);
        userRepository.save(student);
        return avatarUrl;
    }

    private StudentContactMethod findOwnedContact(User student, Long contactId) {
        return contactMethodRepository.findByIdAndStudent(contactId, student)
                .orElseThrow(() -> {
                    if (contactMethodRepository.existsById(contactId)) {
                        return new AccessDeniedException("You cannot access another student's contact methods.");
                    }
                    return new IllegalArgumentException("Contact method not found.");
                });
    }

    private String validateAndNormalizeContactValue(ContactType type, String rawValue) {
        if (type == null) {
            throw new IllegalArgumentException("Contact channel type is required.");
        }
        String trimmed = rawValue == null ? "" : rawValue.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Contact phone number or email is required.");
        }

        if (type == ContactType.EMAIL) {
            String normalizedEmail = trimmed.toLowerCase(Locale.ROOT);
            if (!EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
                throw new IllegalArgumentException("Please enter a valid email address.");
            }
            return normalizedEmail;
        }

        // Strip spaces/dashes for phone numbers while preserving leading '+'
        String compactPhone = trimmed.replaceAll("[\\s()-]", "");
        if (!PHONE_PATTERN.matcher(compactPhone).matches()) {
            throw new IllegalArgumentException(
                    "Phone/WhatsApp numbers must use international format starting with + (e.g. +255712345678).");
        }
        return compactPhone;
    }

    private String generateSixDigitOtp() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private ContactMethodDTO toDto(StudentContactMethod contact, String demoOtpCode) {
        ContactMethodDTO dto = new ContactMethodDTO();
        dto.setId(contact.getId());
        dto.setType(contact.getType());
        dto.setTypeLabel(contact.getType().getDisplayLabel());
        dto.setValue(contact.getValue());
        dto.setVerified(contact.isVerified());
        dto.setActive(contact.isActive());
        dto.setConsentGiven(contact.getConsentGivenAt() != null);
        dto.setConsentGivenAt(contact.getConsentGivenAt());
        dto.setDemoOtpCode(demoOtpCode);
        return dto;
    }
}
