package com.advising.planner.controller;

import com.advising.planner.dto.AiAdviceRequestDTO;
import com.advising.planner.dto.AiAdviceResponseDTO;
import com.advising.planner.service.AiCoPilotService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint powering the Hybrid AI Career & Course Co-Pilot on the Student Career Explorer.
 */
@RestController
@PreAuthorize("hasRole('STUDENT')")
public class AiCoPilotController {

    private final AiCoPilotService aiCoPilotService;

    public AiCoPilotController(AiCoPilotService aiCoPilotService) {
        this.aiCoPilotService = aiCoPilotService;
    }

    @PostMapping("/api/student/ai-advice")
    public ResponseEntity<AiAdviceResponseDTO> getAdvice(
            @RequestBody(required = false) AiAdviceRequestDTO request) {
        return ResponseEntity.ok(aiCoPilotService.generateAdvice(request));
    }
}
