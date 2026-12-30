package com.bandcraft.ai.grading;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnchorEssayRepository extends JpaRepository<AnchorEssay, UUID> {

    List<AnchorEssay> findByExamSystemAndActiveTrueOrderByOverallScoreAsc(ExamSystem examSystem);
}
