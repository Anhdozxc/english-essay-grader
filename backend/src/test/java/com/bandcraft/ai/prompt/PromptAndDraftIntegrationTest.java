package com.bandcraft.ai.prompt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalToIgnoringCase;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PromptAndDraftIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTestRecords() {
        jdbcTemplate.execute("DELETE FROM essays");
        jdbcTemplate.execute("DELETE FROM writing_prompts WHERE is_custom = TRUE");
        jdbcTemplate.execute("DELETE FROM users");
    }

    // -------------------------------------------------------------------------
    // GET /api/prompts — Curated IELTS Library, Filtering & Search
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("GET /api/prompts returns at least 20 seeded IELTS Task 2 prompts with 4 Band 8 vocab hints each")
    void shouldReturnAtLeast20SeededPromptsWithVocabHints() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/prompts").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(20))))
                .andExpect(jsonPath("$[0].id", notNullValue()))
                .andExpect(jsonPath("$[0].title", notNullValue()))
                .andExpect(jsonPath("$[0].promptText", notNullValue()))
                .andExpect(jsonPath("$[0].vocabHints", hasSize(4)))
                .andReturn();

        JsonNode array = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(array.size()).isGreaterThanOrEqualTo(20);
        for (JsonNode prompt : array) {
            assertThat(prompt.get("vocabHints").size()).isEqualTo(4);
            assertThat(prompt.get("vocabHints").get(0).get("phrase").asText()).isNotBlank();
            assertThat(prompt.get("vocabHints").get(0).get("meaning").asText()).isNotBlank();
        }
    }

    @Test
    @DisplayName("GET /api/prompts supports filtering by topic, taskType, and case-insensitive keyword q")
    void shouldFilterPromptsByTopicTaskTypeAndSearchKeyword() throws Exception {
        // Filter by topic (case-insensitive)
        mockMvc.perform(get("/api/prompts")
                        .param("topic", "technology")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].topicCategory", everyItem(equalToIgnoringCase("Technology"))));

        // Filter by Work & Health topic
        mockMvc.perform(get("/api/prompts")
                        .param("topic", "Work & Health")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].topicCategory", everyItem(equalToIgnoringCase("Work & Health"))));

        // Filter by taskType (IELTS_TASK_2 returns all 20; IELTS_TASK_1 returns 0 seeded)
        mockMvc.perform(get("/api/prompts")
                        .param("taskType", "IELTS_TASK_2")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(20))))
                .andExpect(jsonPath("$[*].taskType", everyItem(equalToIgnoringCase("IELTS_TASK_2"))));

        mockMvc.perform(get("/api/prompts")
                        .param("taskType", "IELTS_TASK_1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Case-insensitive search q
        MvcResult searchResult = mockMvc.perform(get("/api/prompts")
                        .param("q", "ARTIFICIAL INTELLIGENCE")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andReturn();

        JsonNode hits = objectMapper.readTree(searchResult.getResponse().getContentAsString());
        assertThat(hits.toString().toLowerCase()).contains("artificial intelligence");

        // Wildcard characters (% and _) are escaped literally and do not match every prompt
        mockMvc.perform(get("/api/prompts")
                        .param("q", "%")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // -------------------------------------------------------------------------
    // POST /api/prompts — Custom Prompt Creation, Auth & Validation
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/prompts creates custom prompt (201) for authenticated user and isolates it from other users")
    void shouldCreateCustomPromptForAuthenticatedUser() throws Exception {
        String tokenA = registerUserAndGetToken("User A", "user.a@example.com", "StrongPass123");
        String tokenB = registerUserAndGetToken("User B", "user.b@example.com", "StrongPass123");

        Map<String, Object> payload = Map.of(
                "title", "Space Exploration Funding Priority",
                "taskType", "IELTS_TASK_2",
                "topicCategory", "Technology",
                "questionType", "Opinion",
                "promptText", "Some scientists argue that funding deep space exploration is vital for humanity, while others believe resources should address terrestrial poverty first. To what extent do you agree or disagree?"
        );

        MvcResult createResult = mockMvc.perform(post("/api/prompts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title").value("Space Exploration Funding Priority"))
                .andExpect(jsonPath("$.taskType").value("IELTS_TASK_2"))
                .andExpect(jsonPath("$.topicCategory").value("Technology"))
                .andExpect(jsonPath("$.isCustom").value(true))
                .andReturn();

        String customId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id")
                .asText();

        // User A sees their custom prompt in GET /api/prompts
        MvcResult listA = mockMvc.perform(get("/api/prompts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .param("q", "Space Exploration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(customId))
                .andReturn();
        assertThat(listA.getResponse().getContentAsString()).contains("Space Exploration Funding Priority");

        // User B does NOT see User A's private custom prompt
        mockMvc.perform(get("/api/prompts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .param("q", "Space Exploration"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // User B cannot fetch User A's private custom prompt directly by ID (IDOR protection)
        mockMvc.perform(get("/api/prompts/{id}", customId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // User A can fetch their own custom prompt directly by ID
        mockMvc.perform(get("/api/prompts/{id}", customId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customId));
    }

    @Test
    @DisplayName("POST /api/prompts returns 401 Unauthorized when unauthenticated")
    void shouldReturn401WhenCreatingCustomPromptWithoutAuth() throws Exception {
        Map<String, Object> payload = Map.of(
                "title", "Unauthorized Prompt",
                "promptText", "Some people think governments should regulate social media platforms strictly."
        );

        mockMvc.perform(post("/api/prompts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("POST /api/prompts returns 400 Bad Request when title or promptText is missing or blank")
    void shouldReturn400WhenCustomPromptTitleOrTextMissing() throws Exception {
        String token = registerUserAndGetToken("Validator User", "validator@example.com", "StrongPass123");

        Map<String, Object> invalidPayload = Map.of(
                "title", "   ",
                "promptText", ""
        );

        mockMvc.perform(post("/api/prompts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.title", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.promptText", notNullValue()));
    }

    // -------------------------------------------------------------------------
    // POST /api/essays, PUT /api/essays/{id}/draft, GET /api/essays/{id} & IDOR
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Creates essay, auto-saves draft into DB with exact wordCount, and fetches back via GET /api/essays/{id}")
    void shouldCreateAutoSaveAndFetchEssayDraftWithExactWordCount() throws Exception {
        String token = registerUserAndGetToken("Writer One", "writer1@example.com", "StrongPass123");
        String seededPromptId = "10000000-0000-4000-8000-000000000005";

        Map<String, Object> createPayload = Map.of(
                "promptId", seededPromptId,
                "title", "AI Decision Making Essay",
                "taskType", "IELTS_TASK_2",
                "draftContent", "Artificial intelligence is reshaping modern healthcare and finance rapidly.",
                "timeSpentSeconds", 45
        );

        MvcResult createResult = mockMvc.perform(post("/api/essays")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.promptId").value(seededPromptId))
                .andExpect(jsonPath("$.title").value("AI Decision Making Essay"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.wordCount").value(9))
                .andExpect(jsonPath("$.timeSpentSeconds").value(45))
                .andExpect(jsonPath("$.prompt.vocabHints", hasSize(4)))
                .andReturn();

        String essayId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id")
                .asText();

        // Auto-save updated draft with extra whitespace/newlines to verify accurate word count
        String updatedDraft = "   Automation   brings remarkable diagnostic precision.\n\n"
                + "However, ethical oversight remains essential for public trust.   ";
        // Exact word count = 13 words
        Map<String, Object> draftPayload = Map.of(
                "title", "AI Decision Making - Revised Draft",
                "draftContent", updatedDraft,
                "timeSpentSeconds", 180
        );

        mockMvc.perform(put("/api/essays/{id}/draft", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(essayId))
                .andExpect(jsonPath("$.title").value("AI Decision Making - Revised Draft"))
                .andExpect(jsonPath("$.draftContent").value(updatedDraft))
                .andExpect(jsonPath("$.wordCount").value(13))
                .andExpect(jsonPath("$.timeSpentSeconds").value(180))
                .andExpect(jsonPath("$.updatedAt", notNullValue()));

        // Verify via GET /api/essays/{id}
        mockMvc.perform(get("/api/essays/{id}", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(essayId))
                .andExpect(jsonPath("$.draftContent").value(updatedDraft))
                .andExpect(jsonPath("$.wordCount").value(13))
                .andExpect(jsonPath("$.timeSpentSeconds").value(180));

        // Verify persisted directly in PostgreSQL/H2 essays table
        Map<String, Object> dbRow = jdbcTemplate.queryForMap(
                "SELECT title, draft_content, word_count, time_spent_seconds, status FROM essays WHERE id = ?",
                UUID.fromString(essayId)
        );
        assertThat(dbRow.get("title")).isEqualTo("AI Decision Making - Revised Draft");
        assertThat(dbRow.get("draft_content")).isEqualTo(updatedDraft);
        assertThat(((Number) dbRow.get("word_count")).intValue()).isEqualTo(13);
        assertThat(((Number) dbRow.get("time_spent_seconds")).intValue()).isEqualTo(180);
        assertThat(dbRow.get("status")).isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("IDOR protection: User B cannot read or overwrite User A's essay draft (403 Forbidden)")
    void shouldBlockIdorReadAndWriteAcrossUsers() throws Exception {
        String tokenA = registerUserAndGetToken("Owner A", "owner.a@example.com", "StrongPass123");
        String tokenB = registerUserAndGetToken("Attacker B", "attacker.b@example.com", "StrongPass123");

        Map<String, Object> createPayload = Map.of(
                "title", "Owner A Confidential Draft",
                "taskType", "IELTS_TASK_2",
                "customPromptText", "Discuss whether remote work improves productivity.",
                "draftContent", "This private essay belongs exclusively to User A."
        );

        MvcResult createResult = mockMvc.perform(post("/api/essays")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createPayload)))
                .andExpect(status().isCreated())
                .andReturn();

        String essayId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id")
                .asText();

        // User B attempts to READ User A's essay
        MvcResult readAttempt = mockMvc.perform(get("/api/essays/{id}", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andReturn();
        assertThat(List.of(403, 404)).contains(readAttempt.getResponse().getStatus());

        // User B attempts to OVERWRITE User A's draft
        Map<String, Object> maliciousDraft = Map.of(
                "title", "Hacked Title",
                "draftContent", "Overwritten by User B"
        );
        MvcResult writeAttempt = mockMvc.perform(put("/api/essays/{id}/draft", essayId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(maliciousDraft)))
                .andReturn();
        assertThat(List.of(403, 404)).contains(writeAttempt.getResponse().getStatus());

        // Verify User A's original draft in DB is completely intact
        Map<String, Object> dbRow = jdbcTemplate.queryForMap(
                "SELECT title, draft_content FROM essays WHERE id = ?",
                UUID.fromString(essayId)
        );
        assertThat(dbRow.get("title")).isEqualTo("Owner A Confidential Draft");
        assertThat(dbRow.get("draft_content")).isEqualTo("This private essay belongs exclusively to User A.");
    }

    @Test
    @DisplayName("Essay endpoints reject unauthenticated requests with 401 Unauthorized")
    void shouldReturn401ForUnauthenticatedEssayRequests() throws Exception {
        mockMvc.perform(post("/api/essays")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No Auth\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/essays/{id}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/essays/{id}/draft", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"draftContent\":\"Blocked\"}"))
                .andExpect(status().isUnauthorized());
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

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
