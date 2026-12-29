package com.bandcraft.ai.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute("DELETE FROM users");
    }

    // -------------------------------------------------------------------------
    // POST /api/auth/register
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/auth/register creates user with BCrypt hash and returns 201 + JWT + profile DTO")
    void shouldRegisterUserWithBcryptHashAndReturnJwt() throws Exception {
        String rawPassword = "StrongPassword123";
        Map<String, Object> payload = Map.of(
                "fullName", "Minh Nguyen",
                "email", "Minh.Nguyen@Example.com",
                "password", rawPassword
        );

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.id", notNullValue()))
                .andExpect(jsonPath("$.user.email").value("minh.nguyen@example.com"))
                .andExpect(jsonPath("$.user.fullName").value("Minh Nguyen"))
                .andExpect(jsonPath("$.user.role").value("USER"))
                .andExpect(jsonPath("$.user.planType").value("FREE"))
                .andExpect(jsonPath("$.user.targetBand").value(7.0))
                .andExpect(jsonPath("$.user.feedbackLanguage").value("VI"))
                .andExpect(jsonPath("$.user.dailyCreditsUsed").value(0))
                .andExpect(jsonPath("$.user.dailyCreditsLimit").value(2))
                .andExpect(jsonPath("$.user.dailyCreditsRemaining").value(2))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.get("accessToken").asText();
        assertThat(token.split("\\.")).hasSize(3);

        // Verify password in DB is BCrypt hashed and never stored in plain text
        String storedHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = ?",
                String.class,
                "minh.nguyen@example.com"
        );
        assertThat(storedHash).isNotBlank();
        assertThat(storedHash).isNotEqualTo(rawPassword);
        assertThat(storedHash).startsWith("$2");
        assertThat(passwordEncoder.matches(rawPassword, storedHash)).isTrue();
    }

    @Test
    @DisplayName("POST /api/auth/register returns 409 Conflict when email already exists (case-insensitive)")
    void shouldReturn409WhenEmailAlreadyExists() throws Exception {
        registerUserAndGetToken("First User", "duplicate@example.com", "Password123");

        Map<String, Object> duplicatePayload = Map.of(
                "fullName", "Second User",
                "email", "DUPLICATE@example.com",
                "password", "AnotherPass123"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicatePayload)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("CONFLICT"))
                .andExpect(jsonPath("$.message", containsString("email")));
    }

    @Test
    @DisplayName("POST /api/auth/register returns 400 Bad Request for invalid email and short password")
    void shouldReturn400WhenRegisterInputIsInvalid() throws Exception {
        Map<String, Object> invalidPayload = Map.of(
                "fullName", "",
                "email", "not-an-email",
                "password", "short7"
        );

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors.email", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.password", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors.fullName", notNullValue()));
    }

    @Test
    @DisplayName("POST /api/auth/register handles malformed JSON safely with 400 Bad Request")
    void shouldReturn400OnMalformedJson() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"broken@example.com\", \"password\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message", notNullValue()));
    }

    // -------------------------------------------------------------------------
    // POST /api/auth/login
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("POST /api/auth/login returns 200 and JWT for valid credentials")
    void shouldLoginWithValidCredentials() throws Exception {
        registerUserAndGetToken("Linh Tran", "linh.tran@example.com", "ValidPass2026");

        Map<String, Object> loginPayload = Map.of(
                "email", "LINH.TRAN@example.com",
                "password", "ValidPass2026"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("linh.tran@example.com"))
                .andExpect(jsonPath("$.user.fullName").value("Linh Tran"));
    }

    @Test
    @DisplayName("POST /api/auth/login returns 401 Unauthorized for wrong password")
    void shouldReturn401ForWrongPassword() throws Exception {
        registerUserAndGetToken("Linh Tran", "linh.wrong@example.com", "CorrectPass123");

        Map<String, Object> loginPayload = Map.of(
                "email", "linh.wrong@example.com",
                "password", "WrongPass123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("POST /api/auth/login returns 401 Unauthorized for non-existent user")
    void shouldReturn401ForNonExistentEmail() throws Exception {
        Map<String, Object> loginPayload = Map.of(
                "email", "ghost@example.com",
                "password", "AnyPassword123"
        );

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginPayload)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));
    }

    // -------------------------------------------------------------------------
    // GET /api/users/me
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("GET /api/users/me returns 401 Unauthorized when Authorization header is missing")
    void shouldReturn401WhenNoTokenProvided() throws Exception {
        mockMvc.perform(get("/api/users/me").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("GET /api/users/me returns 401 Unauthorized when token is malformed or signed with wrong key")
    void shouldReturn401WhenTokenIsInvalidOrTampered() throws Exception {
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        SecretKey wrongKey = Keys.hmacShaKeyFor(
                "another-completely-different-secret-key-for-tamper-test-256bits"
                        .getBytes(StandardCharsets.UTF_8));
        String wrongSignedToken = Jwts.builder()
                .subject("someone@example.com")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(wrongKey)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + wrongSignedToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/users/me returns 401 Unauthorized when JWT token is expired")
    void shouldReturn401WhenTokenIsExpired() throws Exception {
        registerUserAndGetToken("Expired User", "expired@example.com", "Password123");

        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject("expired@example.com")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/users/me returns 200 with full profile and daily quota info for valid Bearer token")
    void shouldReturnUserProfileAndQuotaForValidToken() throws Exception {
        String token = registerUserAndGetToken("An Pham", "an.pham@example.com", "SecretPass123");

        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.email").value("an.pham@example.com"))
                .andExpect(jsonPath("$.fullName").value("An Pham"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.planType").value("FREE"))
                .andExpect(jsonPath("$.targetBand").value(7.0))
                .andExpect(jsonPath("$.feedbackLanguage").value("VI"))
                .andExpect(jsonPath("$.dailyCreditsUsed").value(0))
                .andExpect(jsonPath("$.dailyCreditsLimit").value(2))
                .andExpect(jsonPath("$.dailyCreditsRemaining").value(2));
    }

    // -------------------------------------------------------------------------
    // PUT /api/users/me
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("PUT /api/users/me updates profile fields and persists them to the database")
    void shouldUpdateUserProfileAndPersistToDb() throws Exception {
        String token = registerUserAndGetToken("Original Name", "profile@example.com", "Password123");

        Map<String, Object> updatePayload = Map.of(
                "fullName", "Minh Hoang Updated",
                "currentLevel", "6.5",
                "targetBand", 8.0,
                "targetExamDate", "2026-11-20",
                "feedbackLanguage", "EN"
        );

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.fullName").value("Minh Hoang Updated"))
                .andExpect(jsonPath("$.currentLevel").value("6.5"))
                .andExpect(jsonPath("$.targetBand").value(8.0))
                .andExpect(jsonPath("$.targetExamDate").value("2026-11-20"))
                .andExpect(jsonPath("$.feedbackLanguage").value("EN"));

        // Verify persisted via GET /api/users/me
        mockMvc.perform(get("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Minh Hoang Updated"))
                .andExpect(jsonPath("$.currentLevel").value("6.5"))
                .andExpect(jsonPath("$.targetBand").value(8.0))
                .andExpect(jsonPath("$.targetExamDate").value("2026-11-20"))
                .andExpect(jsonPath("$.feedbackLanguage").value("EN"));

        // Verify persisted directly in DB table
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT full_name, current_level, target_band, target_exam_date, feedback_language FROM users WHERE email = ?",
                "profile@example.com"
        );
        assertThat(row.get("full_name")).isEqualTo("Minh Hoang Updated");
        assertThat(row.get("current_level")).isEqualTo("6.5");
        assertThat(row.get("target_band").toString()).isEqualTo("8.0");
        assertThat(row.get("target_exam_date").toString()).isEqualTo("2026-11-20");
        assertThat(row.get("feedback_language")).isEqualTo("EN");
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, 3.5, 9.5, 6.2, 6.25, 7.3, 8.75, -1.0})
    @DisplayName("PUT /api/users/me rejects targetBand outside [4.0, 9.0] or not in 0.5 increments with 400")
    void shouldRejectInvalidTargetBand(double invalidBand) throws Exception {
        String token = registerUserAndGetToken("Band Tester", "band@example.com", "Password123");

        Map<String, Object> updatePayload = Map.of(
                "fullName", "Band Tester",
                "currentLevel", "6.0",
                "targetBand", invalidBand,
                "feedbackLanguage", "VI"
        );

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {4.0, 4.5, 5.0, 6.5, 7.5, 8.5, 9.0})
    @DisplayName("PUT /api/users/me accepts valid targetBand from 4.0 to 9.0 in 0.5 increments")
    void shouldAcceptValidTargetBandSteps(double validBand) throws Exception {
        String token = registerUserAndGetToken("Valid Band", "validband@example.com", "Password123");

        Map<String, Object> updatePayload = Map.of(
                "fullName", "Valid Band",
                "currentLevel", "5.5",
                "targetBand", validBand,
                "feedbackLanguage", "VI"
        );

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatePayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.targetBand").value(validBand));
    }

    @Test
    @DisplayName("PUT /api/users/me rejects unsupported feedbackLanguage and malformed JSON safely with 400")
    void shouldRejectUnsupportedFeedbackLanguageAndMalformedPayload() throws Exception {
        String token = registerUserAndGetToken("Lang Tester", "lang@example.com", "Password123");

        String invalidLangJson = """
                {
                  "fullName": "Lang Tester",
                  "currentLevel": "6.0",
                  "targetBand": 7.5,
                  "feedbackLanguage": "FR"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidLangJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        String invalidDateJson = """
                {
                  "fullName": "Lang Tester",
                  "currentLevel": "6.0",
                  "targetBand": 7.5,
                  "targetExamDate": "31-99-2026",
                  "feedbackLanguage": "VI"
                }
                """;

        mockMvc.perform(put("/api/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidDateJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400));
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
