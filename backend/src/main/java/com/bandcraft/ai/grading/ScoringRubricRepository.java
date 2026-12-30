package com.bandcraft.ai.grading;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoringRubricRepository extends JpaRepository<ScoringRubric, UUID> {

    List<ScoringRubric> findByExamSystemAndActiveTrueOrderByCriterionCodeAsc(ExamSystem examSystem);
}
