package com.bandcraft.ai.prompt;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WritingPromptRepository
        extends JpaRepository<WritingPrompt, UUID>, JpaSpecificationExecutor<WritingPrompt> {
}
