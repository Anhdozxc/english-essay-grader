package com.bandcraft.ai.grading;

public interface AiGraderClient {

    AiGraderResult grade(AiGraderRequest request);
}
