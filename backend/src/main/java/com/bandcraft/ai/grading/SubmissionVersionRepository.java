package com.bandcraft.ai.grading;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionVersionRepository extends JpaRepository<SubmissionVersion, UUID> {

    Optional<SubmissionVersion> findTopByEssayIdOrderByVersionNoDesc(UUID essayId);

    List<SubmissionVersion> findByEssayIdOrderByVersionNoDesc(UUID essayId);
}
