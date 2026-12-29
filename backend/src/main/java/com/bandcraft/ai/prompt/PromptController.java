package com.bandcraft.ai.prompt;

import com.bandcraft.ai.prompt.dto.CreateCustomPromptRequest;
import com.bandcraft.ai.prompt.dto.PromptResponse;
import com.bandcraft.ai.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/prompts")
@Tag(name = "Writing Prompts", description = "Curated IELTS prompt library and personal custom prompt endpoints")
public class PromptController {

    private final PromptService promptService;

    public PromptController(PromptService promptService) {
        this.promptService = promptService;
    }

    @GetMapping
    @Operation(summary = "List curated IELTS prompts (plus current user's custom prompts) with topic, taskType, questionType, and keyword filters")
    public ResponseEntity<List<PromptResponse>> listPrompts(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String questionType,
            @RequestParam(name = "q", required = false) String query
    ) {
        UUID userId = currentUser == null ? null : currentUser.id();
        return ResponseEntity.ok(promptService.listPrompts(userId, topic, taskType, questionType, query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single writing prompt by ID including Band 8.0+ vocabulary hints")
    public ResponseEntity<PromptResponse> getPrompt(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id
    ) {
        UUID userId = currentUser == null ? null : currentUser.id();
        return ResponseEntity.ok(promptService.getPromptById(userId, id));
    }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create a custom writing prompt owned by the signed-in user")
    public ResponseEntity<PromptResponse> createCustomPrompt(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateCustomPromptRequest request
    ) {
        PromptResponse created = promptService.createCustomPrompt(currentUser.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
