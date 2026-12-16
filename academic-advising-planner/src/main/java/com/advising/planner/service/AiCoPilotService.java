package com.advising.planner.service;

import com.advising.planner.dto.AiAdviceRequestDTO;
import com.advising.planner.dto.AiAdviceResponseDTO;
import com.advising.planner.dto.CourseRecommendationDTO;
import com.advising.planner.dto.StudentDashboardDTO;
import com.advising.planner.model.CareerPath;
import com.advising.planner.model.StudentCoursePlan;
import com.advising.planner.model.User;
import com.advising.planner.repository.CareerPathRepository;
import com.advising.planner.repository.StudentCoursePlanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hybrid AI Academic & Career Co-Pilot service: calls Gemini API (gemini-2.5-flash)
 * via RestClient when GEMINI_API_KEY is configured, and falls back seamlessly to a
 * deterministic rule-based advisor narrative when offline or unconfigured.
 */
@Service
@PreAuthorize("hasRole('STUDENT')")
@Transactional(readOnly = true)
public class AiCoPilotService {

    private static final Logger log = LoggerFactory.getLogger(AiCoPilotService.class);
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm 'UTC'");

    private final DegreeAuditService degreeAuditService;
    private final StudentCareerService studentCareerService;
    private final CareerPathRepository careerPathRepository;
    private final StudentCoursePlanRepository studentCoursePlanRepository;
    private final String configuredApiKey;
    private final String geminiModel;
    private final RestClient restClient;

    public AiCoPilotService(
            DegreeAuditService degreeAuditService,
            StudentCareerService studentCareerService,
            CareerPathRepository careerPathRepository,
            StudentCoursePlanRepository studentCoursePlanRepository,
            @Value("${GEMINI_API_KEY:}") String configuredApiKey,
            @Value("${edupath.ai.gemini.model:gemini-2.5-flash}") String geminiModel) {
        this.degreeAuditService = degreeAuditService;
        this.studentCareerService = studentCareerService;
        this.careerPathRepository = careerPathRepository;
        this.studentCoursePlanRepository = studentCoursePlanRepository;
        this.configuredApiKey = configuredApiKey;
        this.geminiModel = (geminiModel != null && !geminiModel.isBlank()) ? geminiModel.trim() : "gemini-2.5-flash";

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(12));
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(requestFactory)
                .build();
    }

    public AiAdviceResponseDTO generateAdvice(AiAdviceRequestDTO request) {
        User student = degreeAuditService.resolveCurrentStudent();
        StudentDashboardDTO dashboard = degreeAuditService.getStudentDashboard();
        List<StudentCoursePlan> plans = studentCoursePlanRepository.findByStudentOrderBySemesterNumberAscCourse_CodeAsc(student);
        List<CourseRecommendationDTO> recommendations = studentCareerService.getRecommendedCourses();

        CareerPath focusCareer = resolveFocusCareer(student, request != null ? request.getCareerPathId() : null);
        DegreeAuditService.CareerReadinessBreakdown readiness =
                DegreeAuditService.computeCareerReadiness(focusCareer, plans);

        String question = (request != null && request.getQuestion() != null && !request.getQuestion().isBlank())
                ? request.getQuestion().trim()
                : "What courses and skills should I prioritize next to boost my career readiness?";

        String apiKey = resolveApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            try {
                return callGeminiApi(apiKey, student, dashboard, focusCareer, readiness, recommendations, question);
            } catch (Exception ex) {
                log.warn("Gemini Co-Pilot request failed; switching to deterministic rule-based fallback: {}",
                        ex.getMessage());
            }
        }

        return buildDeterministicFallback(student, dashboard, focusCareer, readiness, recommendations, question);
    }

    @SuppressWarnings("unchecked")
    private AiAdviceResponseDTO callGeminiApi(
            String apiKey,
            User student,
            StudentDashboardDTO dashboard,
            CareerPath focusCareer,
            DegreeAuditService.CareerReadinessBreakdown readiness,
            List<CourseRecommendationDTO> recommendations,
            String question) {

        String careerTitle = focusCareer != null ? focusCareer.getTitle() : "General Computing Track";
        String recSummary = recommendations.stream()
                .limit(4)
                .map(r -> r.getCourseCode() + " (" + r.getCourseTitle() + ", " + r.getScore() + " pts, " + r.getReason() + ")")
                .reduce((a, b) -> a + "; " + b)
                .orElse("All catalog courses already scheduled");

        String prompt = String.format(
                "You are EduPath AI Academic Co-Pilot advising a Tanzanian university/college student.\n"
                        + "Student: %s | Program: %s | GPA: %.2f/5.00 (%s) | Credits: %d/%d earned (%d in progress, %d planned).\n"
                        + "Target Career: %s | Weighted Readiness: %d%% | Projected Readiness (with planned courses): %d%%.\n"
                        + "Acquired Skills: %s | In-Progress Skills: %s | Missing Skills: %s.\n"
                        + "Top Course Recommendations: %s.\n"
                        + "Student Question: %s\n\n"
                        + "Respond concisely with:\n"
                        + "1) A 2-3 sentence summary paragraph tailored to their GPA, readiness gap, and question.\n"
                        + "2) Up to 4 short bullet action items starting with '- '.",
                student.getFullName(),
                student.getProgram() != null ? student.getProgram() : "Degree Program",
                dashboard.getCumulativeGpa(),
                dashboard.getDegreeClassification(),
                dashboard.getEarnedCredits(),
                dashboard.getRequiredCredits(),
                dashboard.getInProgressCredits(),
                dashboard.getPlannedCredits(),
                careerTitle,
                readiness.weightedReadinessPercent(),
                readiness.projectedReadinessPercent(),
                readiness.acquiredSkills().isEmpty() ? "None" : String.join(", ", readiness.acquiredSkills()),
                readiness.inProgressSkills().isEmpty() ? "None" : String.join(", ", readiness.inProgressSkills()),
                readiness.missingSkills().isEmpty() ? "None" : String.join(", ", readiness.missingSkills()),
                recSummary,
                question
        );

        Map<String, Object> body = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                )
        );

        Map<String, Object> responseMap = restClient.post()
                .uri("/v1beta/models/{model}:generateContent?key={key}", geminiModel, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        String generatedText = extractGeminiText(responseMap);
        if (generatedText == null || generatedText.isBlank()) {
            throw new IllegalStateException("Empty response from Gemini API.");
        }

        List<String> actionItems = new ArrayList<>();
        StringBuilder summaryBuilder = new StringBuilder();
        for (String rawLine : generatedText.split("\\r?\\n")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("- ") || line.startsWith("* ") || line.matches("^\\d+\\.\\s+.*")) {
                actionItems.add(line.replaceFirst("^(-|\\*|\\d+\\.)\\s+", "").trim());
            } else {
                if (!summaryBuilder.isEmpty()) {
                    summaryBuilder.append(' ');
                }
                summaryBuilder.append(line);
            }
        }

        AiAdviceResponseDTO response = new AiAdviceResponseDTO();
        response.setMode("GEMINI_AI");
        response.setModelLabel("Gemini 2.5 Flash");
        response.setTargetCareerTitle(careerTitle);
        response.setWeightedReadinessPercent(readiness.weightedReadinessPercent());
        response.setProjectedReadinessPercent(readiness.projectedReadinessPercent());
        response.setSummary(summaryBuilder.isEmpty() ? generatedText.trim() : summaryBuilder.toString());
        if (actionItems.isEmpty()) {
            actionItems.add("Review recommended courses in your Degree Planner and submit for advisor sign-off.");
        }
        response.setActionItems(actionItems);
        response.setGeneratedAt(TIMESTAMP_FORMAT.format(ZonedDateTime.now(ZoneOffset.UTC)));
        return response;
    }

    private String extractGeminiText(Map<String, Object> responseMap) {
        if (responseMap == null) {
            return null;
        }
        Object candidatesObj = responseMap.get("candidates");
        if (!(candidatesObj instanceof List<?> candidates) || candidates.isEmpty()) {
            return null;
        }
        Object firstCandidate = candidates.get(0);
        if (!(firstCandidate instanceof Map<?, ?> candidateMap)) {
            return null;
        }
        Object contentObj = candidateMap.get("content");
        if (!(contentObj instanceof Map<?, ?> contentMap)) {
            return null;
        }
        Object partsObj = contentMap.get("parts");
        if (!(partsObj instanceof List<?> parts) || parts.isEmpty()) {
            return null;
        }
        Object firstPart = parts.get(0);
        if (firstPart instanceof Map<?, ?> partMap && partMap.get("text") != null) {
            return String.valueOf(partMap.get("text"));
        }
        return null;
    }

    private AiAdviceResponseDTO buildDeterministicFallback(
            User student,
            StudentDashboardDTO dashboard,
            CareerPath focusCareer,
            DegreeAuditService.CareerReadinessBreakdown readiness,
            List<CourseRecommendationDTO> recommendations,
            String question) {

        String careerTitle = focusCareer != null ? focusCareer.getTitle() : "your chosen career path";
        String lowerQ = question.toLowerCase(Locale.ROOT);
        List<String> actions = new ArrayList<>();

        StringBuilder summary = new StringBuilder();
        summary.append(String.format(
                "%s, your current GPA is %.2f/5.00 (%s) with %d/%d credits earned. For %s, your weighted career readiness is %d%% (projected %d%% once planned courses finish).",
                student.getFullName(),
                dashboard.getCumulativeGpa(),
                dashboard.getDegreeClassification(),
                dashboard.getEarnedCredits(),
                dashboard.getRequiredCredits(),
                careerTitle,
                readiness.weightedReadinessPercent(),
                readiness.projectedReadinessPercent()
        ));

        if (lowerQ.contains("gpa") || lowerQ.contains("grade") || lowerQ.contains("standing")) {
            summary.append(" Maintaining strong grades (B+ or A) in core technical courses will sustain or elevate your ")
                    .append(dashboard.getDegreeClassification())
                    .append(" standing.");
        } else if (lowerQ.contains("internship") || lowerQ.contains("career") || lowerQ.contains("job")) {
            summary.append(" Focusing on missing skills before internship applications will immediately raise your recruiter match score.");
        }

        if (!readiness.missingSkills().isEmpty()) {
            actions.add("Close your remaining skill gap(s): " + String.join(", ", readiness.missingSkills()) + ".");
        } else {
            actions.add("All core skills for " + careerTitle + " are covered—target advanced electives and capstones.");
        }

        if (!readiness.inProgressSkills().isEmpty()) {
            actions.add("Complete your in-progress courses to convert partial (50%) credit for: "
                    + String.join(", ", readiness.inProgressSkills()) + " into 100% verified readiness.");
        }

        recommendations.stream().limit(2).forEach(rec -> actions.add(
                "Add " + rec.getCourseCode() + " — " + rec.getCourseTitle()
                        + " to Semester " + rec.getSuggestedSemester()
                        + " (" + rec.getScore() + " pts: " + rec.getReason() + ")."
        ));

        actions.add("Book an advising session or submit your updated roadmap for review by "
                + dashboard.getAssignedAdvisorName() + ".");

        AiAdviceResponseDTO response = new AiAdviceResponseDTO();
        response.setMode("RULE_BASED_FALLBACK");
        response.setModelLabel("EduPath Rule-Based Co-Pilot (Offline Mode)");
        response.setTargetCareerTitle(careerTitle);
        response.setWeightedReadinessPercent(readiness.weightedReadinessPercent());
        response.setProjectedReadinessPercent(readiness.projectedReadinessPercent());
        response.setSummary(summary.toString());
        response.setActionItems(actions);
        response.setGeneratedAt(TIMESTAMP_FORMAT.format(ZonedDateTime.now(ZoneOffset.UTC)));
        return response;
    }

    private CareerPath resolveFocusCareer(User student, Long requestedCareerId) {
        if (requestedCareerId != null) {
            return careerPathRepository.findById(requestedCareerId).orElse(student.getTargetCareer());
        }
        return student.getTargetCareer();
    }

    private String resolveApiKey() {
        if (configuredApiKey != null && !configuredApiKey.isBlank()) {
            return configuredApiKey.trim();
        }
        String envKey = System.getenv("GEMINI_API_KEY");
        return envKey != null ? envKey.trim() : "";
    }
}
