package com.bandcraft.ai.essay;

import com.bandcraft.ai.common.exception.ResourceNotFoundException;
import com.bandcraft.ai.essay.dto.CreateEssayRequest;
import com.bandcraft.ai.essay.dto.EssayResponse;
import com.bandcraft.ai.essay.dto.SaveEssayDraftRequest;
import com.bandcraft.ai.prompt.PromptService;
import com.bandcraft.ai.prompt.TaskType;
import com.bandcraft.ai.prompt.WritingPrompt;
import com.bandcraft.ai.prompt.WritingPromptRepository;
import com.bandcraft.ai.prompt.dto.PromptResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EssayService {

    public static final int MAX_DRAFT_WORDS = 2000;
    private static final String DEFAULT_ESSAY_TITLE = "Untitled IELTS Essay";

    private final EssayRepository essayRepository;
    private final WritingPromptRepository promptRepository;
    private final PromptService promptService;

    public EssayService(
            EssayRepository essayRepository,
            WritingPromptRepository promptRepository,
            PromptService promptService
    ) {
        this.essayRepository = essayRepository;
        this.promptRepository = promptRepository;
        this.promptService = promptService;
    }

    @Transactional
    public EssayResponse createEssay(UUID userId, CreateEssayRequest request) {
        WritingPrompt linkedPrompt = null;
        if (request.promptId() != null) {
            linkedPrompt = promptService.findAccessiblePrompt(userId, request.promptId());
        }

        String draftContent = request.draftContent() == null ? "" : request.draftContent();
        int wordCount = WordCounter.countWords(draftContent);
        validateDraftWordLimit(wordCount);

        Essay essay = new Essay();
        essay.setUserId(userId);
        essay.setPromptId(linkedPrompt == null ? null : linkedPrompt.getId());
        essay.setTitle(resolveInitialTitle(request.title(), linkedPrompt));
        essay.setTaskType(resolveTaskType(request.taskType(), linkedPrompt));
        essay.setCustomPromptText(
                request.customPromptText() == null || request.customPromptText().isBlank()
                        ? null
                        : request.customPromptText().trim()
        );
        essay.setDraftContent(draftContent);
        essay.setWordCount(wordCount);
        essay.setTimeSpentSeconds(request.timeSpentSeconds() == null ? 0 : request.timeSpentSeconds());
        essay.setStatus(EssayStatus.DRAFT);
        essay.setLatestVersionNo(1);

        Essay saved = essayRepository.saveAndFlush(essay);
        PromptResponse promptDto = linkedPrompt == null ? null : promptService.toResponse(linkedPrompt);
        return EssayResponse.from(saved, promptDto);
    }

    @Transactional(readOnly = true)
    public List<EssayResponse> listUserEssays(UUID userId, UUID promptId) {
        List<Essay> essays = (promptId != null)
                ? essayRepository.findByUserIdAndPromptIdOrderByUpdatedAtDesc(userId, promptId)
                : essayRepository.findByUserIdOrderByUpdatedAtDesc(userId);

        return essays.stream()
                .map(essay -> EssayResponse.from(essay, resolvePromptResponse(essay.getPromptId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public EssayResponse getEssay(UUID userId, UUID essayId) {
        Essay essay = findOwnedEssay(userId, essayId);
        return EssayResponse.from(essay, resolvePromptResponse(essay.getPromptId()));
    }

    @Transactional
    public EssayResponse saveDraft(UUID userId, UUID essayId, SaveEssayDraftRequest request) {
        Essay essay = findOwnedEssay(userId, essayId);

        String draftContent = request.draftContent() == null ? "" : request.draftContent();
        int wordCount = WordCounter.countWords(draftContent);
        validateDraftWordLimit(wordCount);

        if (request.title() != null && !request.title().isBlank()) {
            essay.setTitle(request.title().trim());
        }
        if (request.customPromptText() != null) {
            essay.setCustomPromptText(
                    request.customPromptText().isBlank() ? null : request.customPromptText().trim()
            );
        }
        essay.setDraftContent(draftContent);
        essay.setWordCount(wordCount);
        if (request.timeSpentSeconds() != null) {
            essay.setTimeSpentSeconds(request.timeSpentSeconds());
        }
        essay.touchUpdatedAt();

        Essay saved = essayRepository.saveAndFlush(essay);
        return EssayResponse.from(saved, resolvePromptResponse(saved.getPromptId()));
    }

    private Essay findOwnedEssay(UUID userId, UUID essayId) {
        Essay essay = essayRepository.findById(essayId)
                .orElseThrow(() -> new ResourceNotFoundException("Essay not found."));

        // Strict IDOR protection: prevent horizontal privilege escalation across users
        if (!essay.getUserId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to access this essay.");
        }
        return essay;
    }

    private PromptResponse resolvePromptResponse(UUID promptId) {
        if (promptId == null) {
            return null;
        }
        return promptRepository.findById(promptId)
                .map(promptService::toResponse)
                .orElse(null);
    }

    private String resolveInitialTitle(String requestedTitle, WritingPrompt linkedPrompt) {
        if (requestedTitle != null && !requestedTitle.isBlank()) {
            return requestedTitle.trim();
        }
        if (linkedPrompt != null && linkedPrompt.getTitle() != null && !linkedPrompt.getTitle().isBlank()) {
            return linkedPrompt.getTitle();
        }
        return DEFAULT_ESSAY_TITLE;
    }

    private TaskType resolveTaskType(TaskType requestedType, WritingPrompt linkedPrompt) {
        if (requestedType != null) {
            return requestedType;
        }
        if (linkedPrompt != null && linkedPrompt.getTaskType() != null) {
            return linkedPrompt.getTaskType();
        }
        return TaskType.IELTS_TASK_2;
    }

    private void validateDraftWordLimit(int wordCount) {
        if (wordCount > MAX_DRAFT_WORDS) {
            throw new IllegalArgumentException(
                    "Draft exceeds the maximum draft storage limit of " + MAX_DRAFT_WORDS + " words."
            );
        }
    }
}
