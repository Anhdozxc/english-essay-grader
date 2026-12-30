package com.bandcraft.ai.grading;

import com.bandcraft.ai.grading.dto.GradeEssayRequest;
import com.bandcraft.ai.grading.dto.GradingEvaluationResponse;
import com.bandcraft.ai.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/essays")
@Tag(name = "AI Grading Engine", description = "Rubric-grounded & anchor-calibrated AI essay grading endpoints")
@SecurityRequirement(name = "bearerAuth")
public class GradingController {

    private final GradingService gradingService;

    public GradingController(GradingService gradingService) {
        this.gradingService = gradingService;
    }

    @PostMapping("/{id}/grade")
    @Operation(summary = "Grade an essay against Official IELTS or VSTEP MOET Rubric + Calibration Anchor Essays")
    public ResponseEntity<GradingEvaluationResponse> gradeEssay(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) GradeEssayRequest request
    ) {
        GradingEvaluationResponse response = gradingService.gradeEssay(currentUser.id(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}/evaluations/latest")
    @Operation(summary = "Retrieve the latest AI grading evaluation for an essay owned by the signed-in user")
    public ResponseEntity<GradingEvaluationResponse> getLatestEvaluation(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(gradingService.getLatestEvaluation(currentUser.id(), id));
    }
}
