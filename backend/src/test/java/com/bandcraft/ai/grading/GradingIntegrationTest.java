package com.bandcraft.ai.grading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GradingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AiGraderClient aiGraderClient;

    private static final String VALID_ESSAY_TEXT =
            "In recent years, the rapid expansion of remote work has transformed modern urban life across major cities. "
                    + "While some economists warn that empty offices reduce revenue for downtown restaurants and transit networks, "
                    + "others emphasize that flexible work empowers families to live healthier and more balanced lives. "
                    + "On the one hand, small businesses in central commercial districts have experienced lower daily foot traffic "
                    + "because commuters no longer travel downtown five days a week. "
                    + "On the other hand, residential neighborhoods benefit from stronger local spending and reduced rush-hour congestion. "
                    + "In conclusion, although city centers face transitional challenges, hybrid work policies deliver lasting social and environmental benefits.";

    @BeforeEach
    void setUp() {
        reset(aiGraderClient);
        jdbcTemplate.execute("DELETE FROM ai_evaluations");
        jdbcTemplate.execute("DELETE FROM submission_versions");
        jdbcTemplate.execute("DELETE FROM essays");
        jdbcTemplate.execute("DELETE FROM writing_prompts WHERE is_custom = TRUE");
        jdbcTemplate.execute("DELETE FROM users");
    }

    @Test
    @DisplayName("Migration V4 seeds official rubrics for IELTS_TASK2 and VSTEP_MOET plus at least 6 anchor essays")
    void shouldSeedOfficialRubricsAndCalibrationAnchorEssays() {
        Integer ieltsRubrics = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM scoring_rubrics WHERE exam_system = 'IELTS_TASK2' AND is_active = TRUE",
                Integer.class
        );
        Integer vstepRubrics = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM scoring_rubrics WHERE exam_system = 'VSTEP_MOET' AND is_active = TRUE",
                Integer.class
        );
        Integer totalAnchors = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM anchor_essays WHERE is_active = TRUE",
                Integer.class
        );
        Integer ieltsAnchors = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM anchor_essays WHERE exam_system = 'IELTS_TASK2' AND is_active = TRUE",
                Integer.class
        );
        Integer vstepAnchors = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM anchor_essays WHERE exam_system = 'VSTEP_MOET' AND is_active = TRUE",
                Integer.class
        );

        assertThat(ieltsRubrics).isEqualTo(4);
        assertThat(vstepRubrics).isEqualTo(4);
        assertThat(totalAnchors).isGreaterThanOrEqualTo(6);
        assertThat(ieltsAnchors).isGreaterThanOrEqualTo(3);
        assertThat(vstepAnchors).isGreaterThanOrEqualTo(3);
    }

    @Test
    @DisplayName("POST /api/essays/{id}/grade (IELTS) injects DB rubric & anchors, recalculates overall score authoritatively, persists v1 -> v2, and serves GET latest")
    void shouldGradeIeltsEssayWithDbGroundingRecalculateScoreAndFetchLatest() throws Exception {
        String token = registerUserAndGetToken("Minh Nguyen", "minh.ielts@example.com", "StrongPass123");
        String essayId = createEssayDraft(token, VALID_ESSAY_TEXT);

        // Mock LLM deliberately returns wrong overall_band (8.5) while criteria average = (6.5+6.0+6.5+6.0)/4 = 6.25 -> 6.5
        String mockLlmJson = buildMockEvaluationJson("6.5", "6.0", "6.5", "6.0", "8.5");
        when(aiGraderClient.grade(any(AiGraderRequest.class)))
                .thenReturn(new AiGraderResult(mockLlmJson, "gemini-4-helium", 1850, 620, 1420));

        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.evaluationId", notNullValue()))
                .andExpect(jsonPath("$.essayId").value(essayId))
                .andExpect(jsonPath("$.versionNo").value(1))
                .andExpect(jsonPath("$.examSystem").value("IELTS_TASK2"))
                .andExpect(jsonPath("$.overallScore").value(6.5))
                .andExpect(jsonPath("$.cefrLevel").value("B2"))
                .andExpect(jsonPath("$.anchorCountUsed").value(3))
                .andExpect(jsonPath("$.modelName").value("gemini-4-helium"))
                .andExpect(jsonPath("$.promptTokens").value(1850))
                .andExpect(jsonPath("$.completionTokens").value(620))
                .andExpect(jsonPath("$.criteria.taskResponse.score").value(6.5))
                .andExpect(jsonPath("$.criteria.taskResponse.label").value("Task Response"))
                .andExpect(jsonPath("$.criteria.coherenceCohesion.score").value(6.0))
                .andExpect(jsonPath("$.criteria.lexicalResource.score").value(6.5))
                .andExpect(jsonPath("$.criteria.grammaticalRange.score").value(6.0))
                .andExpect(jsonPath("$.annotations", hasSize(3)))
                .andExpect(jsonPath("$.band8Upgrades", hasSize(1)));

        // Verify Rubric + Anchor Essays from PostgreSQL/H2 were injected into the prompt sent to Gemini
        ArgumentCaptor<AiGraderRequest> captor = ArgumentCaptor.forClass(AiGraderRequest.class);
        verify(aiGraderClient, times(1)).grade(captor.capture());
        AiGraderRequest sentRequest = captor.getValue();
        assertThat(sentRequest.modelName()).isEqualTo("gemini-4-helium");
        assertThat(sentRequest.systemInstruction())
                .contains("Task Response")
                .contains("Coherence & Cohesion")
                .contains("Lexical Resource")
                .contains("Grammatical Range & Accuracy")
                .contains("IELTS Band 5.0")
                .contains("IELTS Band 6.5")
                .contains("IELTS Band 8.0")
                .contains("Vietnamese");
        assertThat(sentRequest.userInput()).contains("rapid expansion of remote work");

        // Verify DB persistence in submission_versions, ai_evaluations, and essays
        Integer versionCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM submission_versions WHERE essay_id = ?",
                Integer.class,
                UUID.fromString(essayId)
        );
        assertThat(versionCount).isEqualTo(1);

        Map<String, Object> essayRow = jdbcTemplate.queryForMap(
                "SELECT status, latest_version_no, latest_overall_band FROM essays WHERE id = ?",
                UUID.fromString(essayId)
        );
        assertThat(essayRow.get("status")).isEqualTo("GRADED");
        assertThat(((Number) essayRow.get("latest_version_no")).intValue()).isEqualTo(1);
        assertThat(((Number) essayRow.get("latest_overall_band")).doubleValue()).isEqualTo(6.5);

        // Verify GET /api/essays/{id}/evaluations/latest returns full result
        mockMvc.perform(get("/api/essays/{id}/evaluations/latest", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.essayId").value(essayId))
                .andExpect(jsonPath("$.versionNo").value(1))
                .andExpect(jsonPath("$.essayContent").value(VALID_ESSAY_TEXT))
                .andExpect(jsonPath("$.promptText", notNullValue()))
                .andExpect(jsonPath("$.overallScore").value(6.5))
                .andExpect(jsonPath("$.cefrLevel").value("B2"))
                .andExpect(jsonPath("$.examSystem").value("IELTS_TASK2"))
                .andExpect(jsonPath("$.anchorCountUsed").value(3))
                .andExpect(jsonPath("$.annotationCounts.grammar").value(1))
                .andExpect(jsonPath("$.annotationCounts.lexical").value(1))
                .andExpect(jsonPath("$.annotationCounts.coherence").value(1))
                .andExpect(jsonPath("$.annotations", hasSize(3)))
                .andExpect(jsonPath("$.band8Upgrades", hasSize(1)));

        // Re-grading creates version_no = 2
        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionNo").value(2));
    }

    @Test
    @DisplayName("POST /api/essays/{id}/grade (VSTEP_MOET) grounds prompt in MOET rubric + VSTEP anchors and supports 0.0-10.0 scores")
    void shouldGradeVstepMoetEssayWithUpToTenPointScale() throws Exception {
        String token = registerUserAndGetToken("Lan Tran", "lan.vstep@example.com", "StrongPass123");
        String essayId = createEssayDraft(token, VALID_ESSAY_TEXT);

        // Criteria: (9.5 + 9.0 + 9.5 + 10.0) / 4 = 9.5 -> C1 (verifies NUMERIC(3,1) and 10.0 storage!)
        String mockVstepJson = buildMockEvaluationJson("9.5", "9.0", "9.5", "10.0", "8.0");
        when(aiGraderClient.grade(any(AiGraderRequest.class)))
                .thenReturn(new AiGraderResult(mockVstepJson, "gemini-4-helium", 1920, 580, 1280));

        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "VSTEP_MOET"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examSystem").value("VSTEP_MOET"))
                .andExpect(jsonPath("$.scaleMax").value(10.0))
                .andExpect(jsonPath("$.overallScore").value(9.5))
                .andExpect(jsonPath("$.cefrLevel").value("C1"))
                .andExpect(jsonPath("$.anchorCountUsed").value(3))
                .andExpect(jsonPath("$.criteria.taskResponse.label").value("Task Fulfillment"))
                .andExpect(jsonPath("$.criteria.coherenceCohesion.label").value("Organization"))
                .andExpect(jsonPath("$.criteria.lexicalResource.label").value("Vocabulary"))
                .andExpect(jsonPath("$.criteria.grammaticalRange.label").value("Grammar"))
                .andExpect(jsonPath("$.criteria.grammaticalRange.score").value(10.0));

        ArgumentCaptor<AiGraderRequest> captor = ArgumentCaptor.forClass(AiGraderRequest.class);
        verify(aiGraderClient, times(1)).grade(captor.capture());
        assertThat(captor.getValue().systemInstruction())
                .contains("Task Fulfillment")
                .contains("Organization")
                .contains("VSTEP B1")
                .contains("VSTEP B2")
                .contains("VSTEP C1");
    }

    @Test
    @DisplayName("Rejects essays under 50 words or over 1000 words with 400 Bad Request without calling AI")
    void shouldRejectEssaysOutsideWordCountBounds() throws Exception {
        String token = registerUserAndGetToken("Word Validator", "words@example.com", "StrongPass123");

        String shortEssayId = createEssayDraft(token, "This essay is far too short for academic evaluation.");
        mockMvc.perform(post("/api/essays/{id}/grade", shortEssayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        String over1000Words = "academic ".repeat(1005).trim();
        String longEssayId = createEssayDraft(token, over1000Words);
        mockMvc.perform(post("/api/essays/{id}/grade", longEssayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(aiGraderClient);
    }

    @Test
    @DisplayName("Enforces 401 Unauthorized without JWT and 403 Forbidden IDOR protection across users")
    void shouldEnforceAuthAndIdorProtectionOnGradeAndLatestEvaluation() throws Exception {
        String tokenA = registerUserAndGetToken("Owner A", "grade.owner@example.com", "StrongPass123");
        String tokenB = registerUserAndGetToken("Intruder B", "grade.intruder@example.com", "StrongPass123");
        String essayId = createEssayDraft(tokenA, VALID_ESSAY_TEXT);

        // Unauthenticated requests -> 401
        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/essays/{id}/evaluations/latest", essayId))
                .andExpect(status().isUnauthorized());

        // User B attempts to grade User A's essay -> 403 Forbidden
        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(aiGraderClient);

        // Owner A grades the essay successfully
        when(aiGraderClient.grade(any(AiGraderRequest.class)))
                .thenReturn(new AiGraderResult(
                        buildMockEvaluationJson("7.0", "7.0", "7.0", "7.0", "7.0"),
                        "gemini-4-helium", 1500, 500, 1000
                ));

        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isCreated());

        // User B attempts to read User A's evaluation -> 403 Forbidden
        mockMvc.perform(get("/api/essays/{id}/evaluations/latest", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Retries transient AI failures up to 2 times and returns 503 without persisting failed evaluations")
    void shouldRetryUpToTwoTimesAndReturn503WithoutPersistingOnExhaustedFailure() throws Exception {
        String token = registerUserAndGetToken("Resilience User", "retry@example.com", "StrongPass123");
        String essayId = createEssayDraft(token, VALID_ESSAY_TEXT);

        // Scenario 1: Always fails -> 1 initial + 2 retries = 3 attempts -> 503 & 0 DB records saved
        when(aiGraderClient.grade(any(AiGraderRequest.class)))
                .thenThrow(new AiProviderUnavailableException("Gemini upstream timeout (504)"));

        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message", notNullValue()));

        ArgumentCaptor<AiGraderRequest> retryCaptor = ArgumentCaptor.forClass(AiGraderRequest.class);
        verify(aiGraderClient, times(3)).grade(retryCaptor.capture());
        assertThat(retryCaptor.getAllValues().stream().map(AiGraderRequest::modelName).toList())
                .containsExactly("gemini-4-helium", "gemini-4-hydrogen", "gemini-3.5-flash-lite");

        Integer savedVersions = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM submission_versions WHERE essay_id = ?",
                Integer.class,
                UUID.fromString(essayId)
        );
        Integer savedEvaluations = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ai_evaluations", Integer.class);
        String essayStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM essays WHERE id = ?",
                String.class,
                UUID.fromString(essayId)
        );

        assertThat(savedVersions).isZero();
        assertThat(savedEvaluations).isZero();
        assertThat(essayStatus).isEqualTo("DRAFT");

        // Scenario 2: Fails twice, succeeds on 3rd attempt -> 201 Created
        reset(aiGraderClient);
        when(aiGraderClient.grade(any(AiGraderRequest.class)))
                .thenThrow(new AiProviderUnavailableException("Transient 503 #1"))
                .thenThrow(new AiProviderUnavailableException("Transient 503 #2"))
                .thenReturn(new AiGraderResult(
                        buildMockEvaluationJson("7.0", "6.5", "7.0", "7.0", "7.0"),
                        "gemini-3.5-flash-lite", 1700, 520, 1100
                ));

        mockMvc.perform(post("/api/essays/{id}/grade", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("examSystem", "IELTS_TASK2"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overallScore").value(7.0))
                .andExpect(jsonPath("$.modelName").value("gemini-3.5-flash-lite"))
                .andExpect(jsonPath("$.versionNo").value(1));

        ArgumentCaptor<AiGraderRequest> recoveryCaptor = ArgumentCaptor.forClass(AiGraderRequest.class);
        verify(aiGraderClient, times(3)).grade(recoveryCaptor.capture());
        assertThat(recoveryCaptor.getAllValues().stream().map(AiGraderRequest::modelName).toList())
                .containsExactly("gemini-4-helium", "gemini-4-hydrogen", "gemini-3.5-flash-lite");
    }

    private String registerUserAndGetToken(String fullName, String email, String password) throws Exception {
        Map<String, Object> payload = Map.of(
                "fullName", fullName,
                "email", email,
                "password", password
        );
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asText();
    }

    private String createEssayDraft(String token, String draftContent) throws Exception {
        Map<String, Object> payload = Map.of(
                "promptId", "10000000-0000-4000-8000-000000000017",
                "title", "Remote Work Urban Communities",
                "taskType", "IELTS_TASK_2",
                "draftContent", draftContent,
                "timeSpentSeconds", 320
        );

        MvcResult result = mockMvc.perform(post("/api/essays")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id")
                .asText();
    }

    private String buildMockEvaluationJson(String tr, String cc, String lr, String gra, String claimedOverall) {
        return """
                {
                  "task_response": {
                    "band": %s,
                    "strengths": ["Trinh bay ro lap truong ngay tu mo bai"],
                    "weaknesses": ["Mot so luan diem can dan chung cu the hon"],
                    "comment": "Bai viet giai quyet du hai ve cua de bai va giu lap truong nhat quan."
                  },
                  "coherence_cohesion": {
                    "band": %s,
                    "strengths": ["Chia doan mach lac theo 4 phan chuan"],
                    "weaknesses": ["Tu noi giua cac doan con mang tinh khuon mau"],
                    "comment": "Mach lap luan ro rang, de theo doi nhung can da dang hoa phep noi."
                  },
                  "lexical_resource": {
                    "band": %s,
                    "strengths": ["Dung tot cac cum tu chu de do thi va lam viec tu xa"],
                    "weaknesses": ["Lap lai mot vai tinh tu thong dung"],
                    "comment": "Von tu hoc thuat kha on dinh, can tang do chinh xac cua collocations."
                  },
                  "grammatical_range": {
                    "band": %s,
                    "strengths": ["Ket hop linh hoat cau ghep va menh de phu"],
                    "weaknesses": ["Con loi chia dong tu o cau dai"],
                    "comment": "Da dang cau truc cau o muc kha, can ra soat ky su hoa hop chu vi."
                  },
                  "overall_band": %s,
                  "summary_feedback": "Bai viet co cau truc logic va tra loi dung yeu cau de bai. De bứt pha len muc diem cao hon, can mo rong chieu sau phan tich va da dang hoa cau truc cau phuc.",
                  "annotations": [
                    {
                      "id": "ann-1",
                      "category": "GRAMMAR",
                      "criterion": "GRAMMATICAL_RANGE",
                      "original_text": "small businesses in central commercial districts have experienced lower daily foot traffic",
                      "start_index": 300,
                      "end_index": 389,
                      "suggested_text": "small enterprises in central commercial districts have experienced a marked decline in daily foot traffic",
                      "explanation": "Nang cap cum danh tu va sac thai hoc thuat de cau chinh xac hon."
                    },
                    {
                      "id": "ann-2",
                      "category": "VOCABULARY",
                      "criterion": "LEXICAL_RESOURCE",
                      "original_text": "live healthier and more balanced lives",
                      "start_index": 240,
                      "end_index": 278,
                      "suggested_text": "cultivate healthier, more sustainable work-life integration",
                      "explanation": "Thay the cach dien dat thong thuong bang collocation hoc thuat Band 8.0+."
                    },
                    {
                      "id": "ann-3",
                      "category": "COHERENCE",
                      "criterion": "COHERENCE_COHESION",
                      "original_text": "On the other hand",
                      "start_index": 450,
                      "end_index": 467,
                      "suggested_text": "Conversely",
                      "explanation": "Dung tu noi tu nhien hon de tranh cam giac khuon mau."
                    }
                  ],
                  "band8_upgrades": [
                    {
                      "original_sentence": "In conclusion, although city centers face transitional challenges, hybrid work policies deliver lasting social and environmental benefits.",
                      "upgraded_sentence": "Ultimately, while central business districts must navigate short-term economic adjustments, structured hybrid work models yield enduring socioeconomic and environmental dividends.",
                      "improvements": ["Nang cap tu vung hoc thuat (yield enduring dividends)", "Toi uu mach cau ket luan tu nhien hon"]
                    }
                  ]
                }
                """.formatted(tr, cc, lr, gra, claimedOverall);
    }
}
