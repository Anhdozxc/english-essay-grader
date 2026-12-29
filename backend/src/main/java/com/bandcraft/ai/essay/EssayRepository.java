package com.bandcraft.ai.essay;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EssayRepository extends JpaRepository<Essay, UUID> {

    List<Essay> findByUserIdOrderByUpdatedAtDesc(UUID userId);

    List<Essay> findByUserIdAndPromptIdOrderByUpdatedAtDesc(UUID userId, UUID promptId);
}
