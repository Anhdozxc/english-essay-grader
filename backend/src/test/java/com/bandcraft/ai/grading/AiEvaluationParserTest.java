package com.bandcraft.ai.grading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AiEvaluationParserTest {

    private AiEvaluationParser parser;

    @BeforeEach
    void setUp() {
        parser = new AiEvaluationParser(new ObjectMapper());
    }

    @Test
    @DisplayName("Parses valid IELTS JSON with all 4 criteria, summary_feedback, annotations, and band8_upgrades")
    void shouldParseValidIeltsEvaluationJson() {
        String rawJson = """
                {
                  "task_response": {
                    "band": 6.5,
                    "strengths": ["Clear thesis statement"],
                    "weaknesses": ["Second body paragraph needs deeper support"],
                    "comment": "Addresses both views with a clear overall stance."
                  },
                  "coherence_cohesion": {
                    "band": 6.0,
                    "strengths": ["Logical four-paragraph structure"],
                    "weaknesses": ["Mechanical transition words"],
                    "comment": "Progression is clear though cohesive devices are repetitive."
                  },
                  "lexical_resource": {
                    "band": 6.5,
                    "strengths": ["Good topic collocations"],
                    "weaknesses": ["Occasional informal phrasing"],
                    "comment": "Adequate academic vocabulary with minor register slips."
                  },
                  "grammatical_range": {
                    "band": 6.0,
                    "strengths": ["Uses relative clauses"],
                    "weaknesses": ["Subject-verb agreement errors"],
                    "comment": "Mix of simple and complex structures with noticeable slips."
                  },
                  "overall_band": 6.5,
                  "summary_feedback": "Bai viet co bo cuc ro rang va tra loi dung trong tam de bai, nhung can nang cap do chinh xac ngu phap va da dang tu noi de dat Band 7.0+.",
                  "annotations": [
                    {
                      "id": "ann-1",
                      "category": "GRAMMAR",
                      "criterion": "GRAMMATICAL_RANGE",
                      "original_text": "Many businesses has experienced a drop",
                      "start_index": 10,
                      "end_index": 48,
                      "suggested_text": "Many businesses have experienced a sharp decline",
                      "explanation": "Chu ngu so nhieu 'businesses' can tro dong tu 'have'."
                    }
                  ],
                  "band8_upgrades": [
                    {
                      "original_sentence": "Remote work is good for people because they save time.",
                      "upgraded_sentence": "Remote work substantially enhances employees' work-life balance by eliminating daily commuting fatigue.",
                      "improvements": ["Replaced vague adjective 'good' with precise academic collocation"]
                    }
                  ]
                }
                """;

        ParsedAiEvaluation parsed = parser.parse(rawJson, ExamSystem.IELTS_TASK2, "Many businesses has experienced a drop in revenue.");

        assertThat(parsed.taskResponse().score()).isEqualByComparingTo(new BigDecimal("6.5"));
        assertThat(parsed.coherenceCohesion().score()).isEqualByComparingTo(new BigDecimal("6.0"));
        assertThat(parsed.lexicalResource().score()).isEqualByComparingTo(new BigDecimal("6.5"));
        assertThat(parsed.grammaticalRange().score()).isEqualByComparingTo(new BigDecimal("6.0"));
        assertThat(parsed.summaryFeedback()).contains("Bai viet co bo cuc ro rang");
        assertThat(parsed.annotations()).hasSize(1);
        assertThat(parsed.annotations().get(0).category()).isEqualTo("GRAMMAR");
        assertThat(parsed.band8Upgrades()).hasSize(1);
        assertThat(parsed.band8Upgrades().get(0).upgradedSentence()).contains("commuting fatigue");
    }

    @Test
    @DisplayName("Strips markdown json code fences before parsing and supports VSTEP 10.0 scores")
    void shouldStripMarkdownCodeFencesAndParseVstepScores() {
        String fencedJson = """
                ```json
                {
                  "task_response": {
                    "band": 8.5,
                    "strengths": ["Addresses every prompt requirement"],
                    "weaknesses": [],
                    "comment": "Fully developed arguments."
                  },
                  "coherence_cohesion": {
                    "band": 9.0,
                    "strengths": ["Seamless paragraph transitions"],
                    "weaknesses": [],
                    "comment": "Cohesive academic organization."
                  },
                  "lexical_resource": {
                    "band": 9.5,
                    "strengths": ["Sophisticated collocations"],
                    "weaknesses": [],
                    "comment": "Precise C1 vocabulary."
                  },
                  "grammatical_range": {
                    "band": 10.0,
                    "strengths": ["Error-free complex syntax"],
                    "weaknesses": [],
                    "comment": "Flexible and accurate grammar."
                  },
                  "overall_band": 9.5,
                  "summary_feedback": "Bai luan dat trinh do C1 xuat sac theo chuan VSTEP Bo GD&DT voi lap luan sac ben.",
                  "annotations": [],
                  "band8_upgrades": []
                }
                ```
                """;

        ParsedAiEvaluation parsed = parser.parse(fencedJson, ExamSystem.VSTEP_MOET, "Sample essay text.");

        assertThat(parsed.taskResponse().score()).isEqualByComparingTo(new BigDecimal("8.5"));
        assertThat(parsed.lexicalResource().score()).isEqualByComparingTo(new BigDecimal("9.5"));
        assertThat(parsed.grammaticalRange().score()).isEqualByComparingTo(new BigDecimal("10.0"));
        assertThat(parsed.annotations()).isEmpty();
    }

    @Test
    @DisplayName("Throws clear AiEvaluationParseException on malformed or truncated JSON")
    void shouldThrowOnMalformedJson() {
        assertThatThrownBy(() -> parser.parse("{ \"task_response\": { broken json", ExamSystem.IELTS_TASK2, "Essay"))
                .isInstanceOf(AiEvaluationParseException.class)
                .hasMessageContaining("JSON");
    }

    @Test
    @DisplayName("Throws AiEvaluationParseException when required criterion or summary_feedback is missing")
    void shouldThrowWhenRequiredFieldMissing() {
        String missingLexical = """
                {
                  "task_response": { "band": 6.5, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "coherence_cohesion": { "band": 6.5, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "grammatical_range": { "band": 6.5, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "summary_feedback": "Summary text here.",
                  "annotations": [],
                  "band8_upgrades": []
                }
                """;

        assertThatThrownBy(() -> parser.parse(missingLexical, ExamSystem.IELTS_TASK2, "Essay"))
                .isInstanceOf(AiEvaluationParseException.class)
                .hasMessageContaining("lexical_resource");
    }

    @Test
    @DisplayName("Throws AiEvaluationParseException when score violates exam scale or 0.5 step")
    void shouldThrowWhenScoreOutOfRangeOrInvalidStep() {
        String outOfRangeForIelts = """
                {
                  "task_response": { "band": 9.5, "strengths": [], "weaknesses": [], "comment": "Too high for IELTS" },
                  "coherence_cohesion": { "band": 7.0, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "lexical_resource": { "band": 7.0, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "grammatical_range": { "band": 7.0, "strengths": [], "weaknesses": [], "comment": "Good" },
                  "summary_feedback": "Summary text here.",
                  "annotations": [],
                  "band8_upgrades": []
                }
                """;

        assertThatThrownBy(() -> parser.parse(outOfRangeForIelts, ExamSystem.IELTS_TASK2, "Essay"))
                .isInstanceOf(AiEvaluationParseException.class)
                .hasMessageContaining("task_response");
    }
}
