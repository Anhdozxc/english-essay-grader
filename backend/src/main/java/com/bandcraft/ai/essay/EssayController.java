package com.bandcraft.ai.essay;

import com.bandcraft.ai.essay.dto.CreateEssayRequest;
import com.bandcraft.ai.essay.dto.EssayResponse;
import com.bandcraft.ai.essay.dto.SaveEssayDraftRequest;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/essays")
@Tag(name = "Essays & Drafts", description = "Writing Studio essay creation, retrieval, and auto-save draft endpoints")
@SecurityRequirement(name = "bearerAuth")
public class EssayController {

    private final EssayService essayService;

    public EssayController(EssayService essayService) {
        this.essayService = essayService;
    }

    @PostMapping
    @Operation(summary = "Create a new essay draft linked to a prompt or custom prompt")
    public ResponseEntity<EssayResponse> createEssay(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody CreateEssayRequest request
    ) {
        EssayResponse created = essayService.createEssay(currentUser.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List the signed-in user's essays and drafts, optionally filtered by promptId")
    public ResponseEntity<List<EssayResponse>> listMyEssays(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) UUID promptId
    ) {
        return ResponseEntity.ok(essayService.listUserEssays(currentUser.id(), promptId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve an essay draft owned by the signed-in user")
    public ResponseEntity<EssayResponse> getEssay(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(essayService.getEssay(currentUser.id(), id));
    }

    @PutMapping("/{id}/draft")
    @Operation(summary = "Auto-save essay draft content, title, and elapsed time with accurate word count")
    public ResponseEntity<EssayResponse> saveDraft(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable UUID id,
            @Valid @RequestBody SaveEssayDraftRequest request
    ) {
        return ResponseEntity.ok(essayService.saveDraft(currentUser.id(), id, request));
    }
}
