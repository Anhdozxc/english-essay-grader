-- =============================================================================
-- BandCraft AI — V4 Official Scoring Rubrics (IELTS Task 2 & VSTEP MOET),
-- Calibration Anchor Essays & AI Evaluation Operational Telemetry
-- Stage 3B (T09-T11): F05 Grounded AI Grading Engine
-- Compatible with PostgreSQL 16 (Production) & H2 PostgreSQL Mode (Tests)
-- =============================================================================

-- 1. Widen score precision from NUMERIC(2,1) [0.0..9.0] to NUMERIC(3,1) [0.0..10.0]
--    so both IELTS Task 2 (0.0-9.0) and VSTEP MOET (0.0-10.0) are stored natively.
ALTER TABLE essays DROP CONSTRAINT chk_essays_latest_band;
ALTER TABLE essays ALTER COLUMN latest_overall_band TYPE NUMERIC(3, 1);
ALTER TABLE essays ADD CONSTRAINT chk_essays_latest_band
    CHECK (latest_overall_band IS NULL OR (latest_overall_band >= 0.0 AND latest_overall_band <= 10.0));

ALTER TABLE ai_evaluations DROP CONSTRAINT chk_ai_eval_tr;
ALTER TABLE ai_evaluations DROP CONSTRAINT chk_ai_eval_cc;
ALTER TABLE ai_evaluations DROP CONSTRAINT chk_ai_eval_lr;
ALTER TABLE ai_evaluations DROP CONSTRAINT chk_ai_eval_gra;
ALTER TABLE ai_evaluations DROP CONSTRAINT chk_ai_eval_overall;

ALTER TABLE ai_evaluations ALTER COLUMN task_response TYPE NUMERIC(3, 1);
ALTER TABLE ai_evaluations ALTER COLUMN coherence_cohesion TYPE NUMERIC(3, 1);
ALTER TABLE ai_evaluations ALTER COLUMN lexical_resource TYPE NUMERIC(3, 1);
ALTER TABLE ai_evaluations ALTER COLUMN grammatical_range TYPE NUMERIC(3, 1);
ALTER TABLE ai_evaluations ALTER COLUMN overall_band TYPE NUMERIC(3, 1);

ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_tr
    CHECK (task_response >= 0.0 AND task_response <= 10.0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_cc
    CHECK (coherence_cohesion >= 0.0 AND coherence_cohesion <= 10.0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_lr
    CHECK (lexical_resource >= 0.0 AND lexical_resource <= 10.0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_gra
    CHECK (grammatical_range >= 0.0 AND grammatical_range <= 10.0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_overall
    CHECK (overall_band >= 0.0 AND overall_band <= 10.0);

-- 2. Extend ai_evaluations with exam system, CEFR mapping, calibration provenance & AI cost telemetry
ALTER TABLE ai_evaluations ADD COLUMN exam_system VARCHAR(30) NOT NULL DEFAULT 'IELTS_TASK2';
ALTER TABLE ai_evaluations ADD COLUMN cefr_level VARCHAR(20) NOT NULL DEFAULT 'B2';
ALTER TABLE ai_evaluations ADD COLUMN feedback_language VARCHAR(10) NOT NULL DEFAULT 'VI';
ALTER TABLE ai_evaluations ADD COLUMN rubric_version VARCHAR(40) NOT NULL DEFAULT 'IELTS-2024-PUBLIC';
ALTER TABLE ai_evaluations ADD COLUMN anchor_count_used INTEGER NOT NULL DEFAULT 0;
ALTER TABLE ai_evaluations ADD COLUMN prompt_tokens INTEGER NOT NULL DEFAULT 0;
ALTER TABLE ai_evaluations ADD COLUMN completion_tokens INTEGER NOT NULL DEFAULT 0;

ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_exam_system
    CHECK (exam_system IN ('IELTS_TASK2', 'VSTEP_MOET'));
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_feedback_language
    CHECK (feedback_language IN ('VI', 'EN'));
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_anchor_count
    CHECK (anchor_count_used >= 0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_prompt_tokens
    CHECK (prompt_tokens >= 0);
ALTER TABLE ai_evaluations ADD CONSTRAINT chk_ai_eval_completion_tokens
    CHECK (completion_tokens >= 0);

-- 3. Official Scoring Rubrics table (IELTS Public Band Descriptors + VSTEP MOET Circular 01/2014)
CREATE TABLE scoring_rubrics (
    id               UUID PRIMARY KEY,
    exam_system      VARCHAR(30)   NOT NULL,
    rubric_version   VARCHAR(40)   NOT NULL,
    criterion_code   VARCHAR(40)   NOT NULL,
    criterion_name   VARCHAR(100)  NOT NULL,
    min_score        NUMERIC(3, 1) NOT NULL,
    max_score        NUMERIC(3, 1) NOT NULL,
    step             NUMERIC(2, 1) NOT NULL DEFAULT 0.5,
    descriptors_json TEXT          NOT NULL,
    official_source  VARCHAR(255)  NOT NULL,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_scoring_rubrics_system_ver_crit UNIQUE (exam_system, rubric_version, criterion_code),
    CONSTRAINT chk_scoring_rubrics_exam_system CHECK (exam_system IN ('IELTS_TASK2', 'VSTEP_MOET')),
    CONSTRAINT chk_scoring_rubrics_criterion CHECK (criterion_code IN (
        'TASK_RESPONSE',
        'COHERENCE_COHESION',
        'LEXICAL_RESOURCE',
        'GRAMMATICAL_RANGE'
    )),
    CONSTRAINT chk_scoring_rubrics_range CHECK (min_score >= 0.0 AND max_score <= 10.0 AND max_score > min_score)
);

CREATE INDEX idx_scoring_rubrics_system_active ON scoring_rubrics (exam_system, is_active);

-- 4. Calibration Anchor Essays table (Examiner-verified benchmarks injected into system prompt)
CREATE TABLE anchor_essays (
    id                  UUID PRIMARY KEY,
    exam_system         VARCHAR(30)   NOT NULL,
    level_label         VARCHAR(40)   NOT NULL,
    prompt_text         TEXT          NOT NULL,
    essay_content       TEXT          NOT NULL,
    task_response_score NUMERIC(3, 1) NOT NULL,
    coherence_score     NUMERIC(3, 1) NOT NULL,
    lexical_score       NUMERIC(3, 1) NOT NULL,
    grammar_score       NUMERIC(3, 1) NOT NULL,
    overall_score       NUMERIC(3, 1) NOT NULL,
    examiner_rationale  TEXT          NOT NULL,
    is_active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_anchor_essays_exam_system CHECK (exam_system IN ('IELTS_TASK2', 'VSTEP_MOET')),
    CONSTRAINT chk_anchor_essays_scores CHECK (
        task_response_score >= 0.0 AND task_response_score <= 10.0 AND
        coherence_score >= 0.0 AND coherence_score <= 10.0 AND
        lexical_score >= 0.0 AND lexical_score <= 10.0 AND
        grammar_score >= 0.0 AND grammar_score <= 10.0 AND
        overall_score >= 0.0 AND overall_score <= 10.0
    )
);

CREATE INDEX idx_anchor_essays_system_active ON anchor_essays (exam_system, is_active, overall_score);

-- =============================================================================
-- 5. Seed Official Rubrics: 4 IELTS Task 2 Criteria + 4 VSTEP MOET Criteria
-- =============================================================================

INSERT INTO scoring_rubrics (
    id, exam_system, rubric_version, criterion_code, criterion_name,
    min_score, max_score, step, descriptors_json, official_source, is_active
) VALUES
-- ------------------------- IELTS_TASK2 (0.0 - 9.0) ---------------------------
(
    '20000000-0000-4000-8000-000000000001',
    'IELTS_TASK2',
    'IELTS-2024-PUBLIC',
    'TASK_RESPONSE',
    'Task Response',
    0.0, 9.0, 0.5,
    '{"4.0":"Responds to the task only in a minimal way or answer is tangential; position is unclear; main ideas are difficult to identify, repetitive, or unsupported.","5.0":"Addresses the task only partially; expresses a position but development is not always clear; presents some main ideas but these are limited and insufficiently developed with irrelevant detail.","6.0":"Addresses all parts of the task although some parts may be more fully covered than others; presents a relevant position though conclusions may become unclear or repetitive; main ideas are relevant but some may be inadequately developed.","7.0":"Addresses all parts of the task; presents a clear position throughout the response; presents, extends and supports main ideas, though there may be a tendency to over-generalise or supporting ideas may lack focus.","8.0":"Sufficiently addresses all parts of the task; presents a well-developed response to the question with relevant, extended and well-supported ideas and a clear, consistent position.","9.0":"Fully addresses all parts of the task; presents a fully developed, nuanced position directly answering the prompt with relevant, fully extended and persuasively supported ideas."}',
    'IELTS Writing Task 2 Public Band Descriptors (British Council / IDP / Cambridge)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000002',
    'IELTS_TASK2',
    'IELTS-2024-PUBLIC',
    'COHERENCE_COHESION',
    'Coherence & Cohesion',
    0.0, 9.0, 0.5,
    '{"4.0":"Information and ideas are not arranged coherently and there is no clear progression; basic cohesive devices are inaccurate or repetitive; paragraphing is missing or confusing.","5.0":"Presents information with some organisation but lacks overall progression; makes inadequate, inaccurate or over-use of cohesive devices; may be repetitive due to weak referencing; paragraphing is inadequate.","6.0":"Arranges information and ideas coherently with clear overall progression; uses cohesive devices effectively, but cohesion within or between sentences may be faulty or mechanical; uses paragraphing, but not always logically.","7.0":"Logically organises information and ideas with clear progression throughout; uses a range of cohesive devices appropriately although there may be some under- or over-use; presents a clear central topic within each paragraph.","8.0":"Sequences information and ideas logically; manages all aspects of cohesion effortlessly; uses paragraphing sufficiently and appropriately to advance the argument.","9.0":"Uses cohesion in such a natural way that it attracts no attention; skilfully manages paragraphing with seamless logical flow across the entire essay."}',
    'IELTS Writing Task 2 Public Band Descriptors (British Council / IDP / Cambridge)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000003',
    'IELTS_TASK2',
    'IELTS-2024-PUBLIC',
    'LEXICAL_RESOURCE',
    'Lexical Resource',
    0.0, 9.0, 0.5,
    '{"4.0":"Uses only basic vocabulary which may be used repetitively or inappropriately for the task; limited control of word formation and spelling causes strain for the reader.","5.0":"Uses a limited range of vocabulary, minimally adequate for the task; noticeable errors in spelling and word formation may cause difficulty for the reader.","6.0":"Uses an adequate range of vocabulary for the task; attempts to use less common vocabulary but with some inaccuracy; makes some errors in spelling or word formation, but they do not impede communication.","7.0":"Uses a sufficient range of vocabulary to allow flexibility and precision; uses less common lexical items with some awareness of style and collocation; may produce occasional errors in word choice, spelling or word formation.","8.0":"Uses a wide range of vocabulary fluently and flexibly to convey precise meanings; skilfully uses uncommon lexical items with only rare inaccuracies in word choice and collocation.","9.0":"Uses a wide range of vocabulary with very natural and sophisticated control of lexical features; rare minor errors occur only as slips."}',
    'IELTS Writing Task 2 Public Band Descriptors (British Council / IDP / Cambridge)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000004',
    'IELTS_TASK2',
    'IELTS-2024-PUBLIC',
    'GRAMMATICAL_RANGE',
    'Grammatical Range & Accuracy',
    0.0, 9.0, 0.5,
    '{"4.0":"Uses only a very limited range of structures with rare subordinate clauses; some structures are accurate but errors predominate and punctuation is often faulty.","5.0":"Uses only a limited range of structures; attempts complex sentences but these tend to be less accurate than simple sentences; frequent grammatical and punctuation errors can cause difficulty for the reader.","6.0":"Uses a mix of simple and complex sentence forms; makes some errors in grammar and punctuation, but they rarely reduce communication.","7.0":"Uses a variety of complex structures; produces frequent error-free sentences; has good control of grammar and punctuation but may make a few errors.","8.0":"Uses a wide range of structures flexibly; the majority of sentences are error-free; makes only very occasional errors or inappropriacies.","9.0":"Uses a wide range of structures with full flexibility and accuracy; rare minor errors occur only as slips."}',
    'IELTS Writing Task 2 Public Band Descriptors (British Council / IDP / Cambridge)',
    TRUE
),

-- ------------------------- VSTEP_MOET (0.0 - 10.0) ---------------------------
(
    '20000000-0000-4000-8000-000000000005',
    'VSTEP_MOET',
    'VSTEP-MOET-01-2014',
    'TASK_RESPONSE',
    'Task Fulfillment',
    0.0, 10.0, 0.5,
    '{"4.0":"B1 (4.0-5.5): Addresses the main topic partially with basic personal views; some prompt parts are under-developed, repetitive, or slightly off-focus; length may fall below 250 words.","5.5":"Upper B1 (5.5): Covers the core question understandably with straightforward reasons and familiar examples, though arguments remain somewhat general.","6.0":"B2 (6.0-8.0): Addresses all parts of the prompt clearly with a consistent viewpoint; develops main arguments with relevant reasons and supporting examples.","7.5":"Upper B2 (7.5-8.0): Thoroughly covers every requirement of the task, balancing causes/effects or both viewpoints with convincing explanations and clear conclusions.","8.5":"C1 (8.5-10.0): Fully and incisively fulfills all prompt requirements with sophisticated argumentation, nuanced evaluation, and well-substantiated academic evidence throughout."}',
    'Thong tu 01/2014/TT-BGDDT — Khung nang luc ngoai ngu 6 bac dung cho Viet Nam (VSTEP Writing Task 2)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000006',
    'VSTEP_MOET',
    'VSTEP-MOET-01-2014',
    'COHERENCE_COHESION',
    'Organization',
    0.0, 10.0, 0.5,
    '{"4.0":"B1 (4.0-5.5): Basic essay outline (introduction, body, conclusion) is recognizable, but ideas jump abruptly and rely heavily on mechanical connectors (firstly, besides, moreover).","5.5":"Upper B1 (5.5): Ideas are grouped into paragraphs with basic logical sequencing, though transitions and pronoun referencing are occasionally repetitive or imprecise.","6.0":"B2 (6.0-8.0): Clear paragraphing with identifiable topic sentences and logical progression; uses a good variety of cohesive devices effectively with minor mechanical lapses.","7.5":"Upper B2 (7.5-8.0): Cohesive, well-paced flow across paragraphs; strong referencing and discourse markers guide the reader smoothly through complex ideas.","8.5":"C1 (8.5-10.0): Seamless macro- and micro-level organization; skillful paragraph architecture and unobtrusive cohesion create persuasive, publication-grade discourse."}',
    'Thong tu 01/2014/TT-BGDDT — Khung nang luc ngoai ngu 6 bac dung cho Viet Nam (VSTEP Writing Task 2)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000007',
    'VSTEP_MOET',
    'VSTEP-MOET-01-2014',
    'LEXICAL_RESOURCE',
    'Vocabulary',
    0.0, 10.0, 0.5,
    '{"4.0":"B1 (4.0-5.5): Everyday, repetitive vocabulary sufficient for familiar topics; frequent word-choice, collocation, and spelling errors occasionally obscure meaning.","5.5":"Upper B1 (5.5): Adequate everyday and basic academic vocabulary; occasional attempts at less common expressions show noticeable L1 transfer or collocation slips.","6.0":"B2 (6.0-8.0): Sufficient range of topic-relevant vocabulary and academic collocations to express ideas clearly; occasional word-form or register inaccuracies do not impede comprehension.","7.5":"Upper B2 (7.5-8.0): Broad lexical range with accurate paraphrasing, natural academic register, and only infrequent minor errors in collocation or nuance.","8.5":"C1 (8.5-10.0): Rich, precise, and idiomatic academic vocabulary demonstrating subtle shades of meaning, domain-specific collocations, and near-flawless spelling and word formation."}',
    'Thong tu 01/2014/TT-BGDDT — Khung nang luc ngoai ngu 6 bac dung cho Viet Nam (VSTEP Writing Task 2)',
    TRUE
),
(
    '20000000-0000-4000-8000-000000000008',
    'VSTEP_MOET',
    'VSTEP-MOET-01-2014',
    'GRAMMATICAL_RANGE',
    'Grammar',
    0.0, 10.0, 0.5,
    '{"4.0":"B1 (4.0-5.5): Predominantly simple and compound sentences; frequent errors in subject-verb agreement, tenses, articles, and prepositions occur when attempting subordinate clauses.","5.5":"Upper B1 (5.5): Reasonably accurate simple sentences and basic complex clauses, though recurring grammatical slips and punctuation mistakes remain visible.","6.0":"B2 (6.0-8.0): Good mix of simple and complex structures (relative clauses, conditionals, passive voice); errors occur occasionally but rarely obscure meaning.","7.5":"Upper B2 (7.5-8.0): Consistent control over varied complex grammatical structures with frequent error-free sentences and accurate academic punctuation.","8.5":"C1 (8.5-10.0): Wide, flexible command of advanced syntax (inversion, participle clauses, nominalization, complex subordination) with rare minor slips only."}',
    'Thong tu 01/2014/TT-BGDDT — Khung nang luc ngoai ngu 6 bac dung cho Viet Nam (VSTEP Writing Task 2)',
    TRUE
);

-- =============================================================================
-- 6. Seed 6 Calibration Anchor Essays (3 IELTS Task 2 + 3 VSTEP MOET)
-- =============================================================================

INSERT INTO anchor_essays (
    id, exam_system, level_label, prompt_text, essay_content,
    task_response_score, coherence_score, lexical_score, grammar_score, overall_score,
    examiner_rationale, is_active
) VALUES
-- ------------------------- IELTS ANCHOR 1: Band 5.0 --------------------------
(
    '30000000-0000-4000-8000-000000000001',
    'IELTS_TASK2',
    'IELTS Band 5.0',
    'Some educators argue that universities should focus primarily on practical career skills, while others believe academic institutions exist to foster broad intellectual inquiry. Discuss both views and give your own opinion.',
    'Nowadays, university is very important for young people to get a good job. Some people think university should only teach practical skills for work, but other people think it should teach academic knowledge. In my essay I will discuss both side and give my opinion.

Firstly, practical skills is very useful for student after graduate. Many company want worker who can work immediately without training too much. For example, if a student study computer science and learn how to code real website, they can find high salary job easy. Also, practical skills help society develop fast because worker have good experience.

Secondly, academic knowledge is also important in university. When student learn theory, history or science, their brain become smarter and they can think deep about many problem. However, some theory is too old and boring, so student forget it after exam and cannot use it in real life.

In conclusion, both practical skills and academic knowledge have advantage. I think university should teach more practical skills because finding a job is the most important thing for student today.',
    5.0, 5.0, 5.0, 5.0, 5.0,
    'Benchmark Band 5.0: Addresses both sides superficially with underdeveloped, repetitive ideas. Cohesive devices are mechanical (Firstly, Secondly, Also). Vocabulary is basic and repetitive (good job, very important, smart). Frequent subject-verb agreement, article, pluralization, and word-form errors (practical skills is, both side, find high salary job easy) cap GRA at 5.0.',
    TRUE
),
-- ------------------------- IELTS ANCHOR 2: Band 6.5 --------------------------
(
    '30000000-0000-4000-8000-000000000002',
    'IELTS_TASK2',
    'IELTS Band 6.5',
    'Some educators argue that universities should focus primarily on practical career skills, while others believe academic institutions exist to foster broad intellectual inquiry. Discuss both views and give your own opinion.',
    'There is an ongoing debate regarding whether higher education should prioritize job-ready vocational training or broad intellectual development. While both approaches offer undeniable value, I believe universities must strike a deliberate balance between employability and academic inquiry.

On the one hand, emphasizing practical career skills brings clear economic benefits to graduates and employers alike. In a competitive labor market, companies increasingly prefer applicants who can apply technical knowledge from day one rather than requiring costly onboarding. By integrating internships, industry projects, and data-analysis workshops into degree programs, universities significantly improve employment rates and help students justify rising tuition fees.

On the other hand, treating universities merely as job-training centers risks undermining long-term innovation. Broad intellectual inquiry teaches students how to evaluate evidence critically, question established assumptions, and adapt when specific technical skills become obsolete due to automation. Disciplines such as philosophy, pure mathematics, and sociology rarely lead directly to a single profession, yet they cultivate analytical habits that remain valuable across an entire career.

In conclusion, although vocational readiness is essential in the modern economy, universities should not sacrifice intellectual depth for short-term employability. The most effective higher education systems combine rigorous theoretical foundations with applied practical experience.',
    6.5, 6.5, 6.5, 6.0, 6.5,
    'Benchmark Band 6.5: Covers all parts of the prompt with a clear position and coherent four-paragraph structure. Uses relevant topic vocabulary (labor market, onboarding, vocational readiness), but some arguments remain fairly general rather than deeply extended, and sentence variety relies on predictable patterns with occasional awkwardness. Solid 6.5, clearly below Band 7.5 depth.',
    TRUE
),
-- ------------------------- IELTS ANCHOR 3: Band 8.0 --------------------------
(
    '30000000-0000-4000-8000-000000000003',
    'IELTS_TASK2',
    'IELTS Band 8.0',
    'Some educators argue that universities should focus primarily on practical career skills, while others believe academic institutions exist to foster broad intellectual inquiry. Discuss both views and give your own opinion.',
    'As tuition costs escalate globally, the fundamental mission of higher education has come under intense scrutiny. While proponents of career-oriented curricula insist that universities should primarily equip graduates with marketable competencies, defenders of traditional scholarship maintain that cultivating broad intellectual inquiry remains their defining purpose. In my view, reducing universities to vocational pipelines is shortsighted; enduring employability is best achieved through a holistic curriculum that anchors applied training in rigorous critical thinking.

Advocates of practical specialization make a pragmatic case grounded in immediate socioeconomic realities. Given the pace at which digital industries evolve, graduates who enter the workforce with hands-on proficiency—gained through cooperative placements, laboratory simulations, and industry-led capstones—transition far more smoothly into skilled roles. For first-generation students carrying substantial debt, this tangible alignment between coursework and labor demand provides vital upward mobility and reduces underemployment.

Nevertheless, an exclusively utilitarian model carries a subtle but profound vulnerability: technical tools age rapidly, whereas analytical judgment endures. Broad intellectual inquiry exposes learners to competing theoretical frameworks, ethical ambiguity, and interdisciplinary synthesis—capacities that automation cannot easily replicate. Historically, transformative breakthroughs in medicine, computing, and public policy emerged not from narrow task training, but from curiosity-driven research that initially lacked commercial application.

Ultimately, career readiness and intellectual breadth should be treated as mutually reinforcing rather than mutually exclusive. Universities serve both individuals and society best when they pair deep conceptual inquiry with structured opportunities to test those ideas in professional settings.',
    8.0, 8.0, 8.0, 8.0, 8.0,
    'Benchmark Band 8.0: Presents a nuanced, fully extended argument addressing both perspectives seamlessly. Paragraph progression and referencing are effortless without mechanical signposting. Lexical choices are precise and natural (vocational pipelines, upward mobility, utilitarian model, interdisciplinary synthesis). Wide range of error-free complex syntax including participle clauses, em-dash appositives, and balanced contrast clauses.',
    TRUE
),

-- ------------------------- VSTEP ANCHOR 1: B1 (5.0) --------------------------
(
    '30000000-0000-4000-8000-000000000004',
    'VSTEP_MOET',
    'VSTEP B1 (5.0/10)',
    'Nowadays, many young people spend too much time using smartphones and social media. What are the negative effects of this trend and what solutions can be suggested?',
    'In modern life, smartphone and social media become very popular with young people. Many students use their phone every day for many hour. This trend cause some bad effect and we need solution to solve it.

First, using smartphone too much is bad for health. Young people often stay up late at night to watch TikTok or chat with friend, so they feel very tired at school in next morning. Their eyes also become weak because they look at the screen too long. Second, students spend less time to talk with their family and do outdoor sport, which make them feel lonely sometimes.

To solve this problem, parents should control the time their children use phone at home. For example, family can have a rule that nobody use smartphone during dinner. In addition, schools should organize more sport club and outdoor activity so students can meet real friend and have fun without internet.

In conclusion, spending too much time on smartphone bring bad effect on health and study. Parents and schools need work together to help young people use technology in good way.',
    5.0, 5.0, 5.0, 5.0, 5.0,
    'Benchmark VSTEP B1 (5.0/10 theo Thong tu 01/2014/TT-BGDDT): Tra loi du 2 ve tac hai va giai phap o muc co ban, bo cuc 4 doan ro nhung phat trien y con don gian. Tu vung pho thong lap lai (bad effect, very popular, good way). Nhieu loi ngu phap co ban ve chia dong tu, danh tu so nhieu va mao tu (smartphone become, this trend cause, need work together) nen xep chinh xac o muc B1 (5.0).',
    TRUE
),
-- ------------------------- VSTEP ANCHOR 2: B2 (7.0) --------------------------
(
    '30000000-0000-4000-8000-000000000005',
    'VSTEP_MOET',
    'VSTEP B2 (7.0/10)',
    'Nowadays, many young people spend too much time using smartphones and social media. What are the negative effects of this trend and what solutions can be suggested?',
    'Over the past decade, smartphones and social networking platforms have become an inseparable part of youth culture. While digital connectivity offers convenience, excessive screen time has raised serious concerns about teenagers'' physical wellbeing and academic focus. This essay will examine the key drawbacks of this habit before proposing practical measures to curb it.

One major consequence of overusing social media is declining mental concentration and sleep quality. Constant notifications fragment students'' attention spans, making it difficult to read lengthy texts or complete complex assignments without distraction. Moreover, late-night scrolling exposes the brain to blue light, which disrupts sleep cycles and leads to chronic daytime fatigue. Another noticeable harm is social comparison: curated online lifestyles often trigger anxiety and low self-esteem among adolescents.

Addressing this issue requires coordinated action from both families and educational institutions. At home, parents should establish clear digital boundaries, such as device-free meal times and charging stations outside bedrooms, while modeling healthy screen habits themselves. Meanwhile, schools can integrate digital literacy workshops into the curriculum to teach students how social media algorithms capture attention, alongside investing in extracurricular sports and creative clubs that offer rewarding offline engagement.

In summary, unchecked smartphone use undermines adolescents'' health, academic performance, and emotional balance. Through consistent family routines and proactive school-based education, young people can learn to harness technology responsibly rather than being controlled by it.',
    7.0, 7.0, 7.0, 6.5, 7.0,
    'Benchmark VSTEP B2 (7.0/10 theo Thong tu 01/2014/TT-BGDDT): Phat trien y day du, can doi ca tac hai lan giai phap voi lap luan logic. Bo cuc mach lac, cau chu de va tu noi da dang (Moreover, Meanwhile, Addressing this issue). Tu vung hoc thuat kha tot (fragment attention spans, digital boundaries, chronic daytime fatigue), cau truc phuc kha chac chan nhung do sau lap luan va do tinh te ngu phap van o tam B2 (7.0), chua dat nguong C1 (8.5+).',
    TRUE
),
-- ------------------------- VSTEP ANCHOR 3: C1 (8.5) --------------------------
(
    '30000000-0000-4000-8000-000000000006',
    'VSTEP_MOET',
    'VSTEP C1 (8.5/10)',
    'Nowadays, many young people spend too much time using smartphones and social media. What are the negative effects of this trend and what solutions can be suggested?',
    'The ubiquity of smartphones and algorithmically curated social media has fundamentally reshaped how adolescents allocate their attention and form social identities. Although these platforms democratize access to information, compulsive usage carries significant cognitive, psychological, and interpersonal costs. Mitigating these harms demands a multi-tiered response encompassing household norms, educational reform, and platform accountability.

From a developmental standpoint, habitual immersion in short-form social feeds erodes sustained cognitive stamina. Because recommendation engines are engineered to maximize engagement through intermittent variable rewards, young users increasingly struggle with deep reading, delayed gratification, and independent problem-solving. Equally troubling is the psychological toll: longitudinal studies consistently link heavy social media consumption to sleep deprivation, heightened social anxiety, and distorted self-image, particularly when adolescents measure their everyday lives against hyper-edited peer personas.

Curbing such entrenched behavioral patterns requires more than ad-hoc parental bans, which frequently provoke resistance. Instead, families and schools should cultivate digital self-regulation by pairing transparent household agreements with formal media-literacy instruction that demystifies persuasive design tactics. At the institutional level, policymakers must hold technology companies accountable by enforcing age-appropriate defaults—such as restricting autoplay, limiting late-night push notifications for minors, and auditing opaque recommendation algorithms.

In conclusion, the adverse consequences of excessive smartphone dependency extend far beyond wasted leisure time, threatening youth mental health and intellectual depth. Only by combining empathetic guidance at home and school with enforceable regulatory safeguards can society restore a healthier equilibrium between young people and digital technology.',
    8.5, 8.5, 8.5, 8.5, 8.5,
    'Benchmark VSTEP C1 (8.5/10 theo Thong tu 01/2014/TT-BGDDT): Lap luan sac ben, da chieu (gia dinh, nha truong, chinh sach nen tang), trinh bay cuc ky thuyet phuc. Lien ket mach van tu nhien o muc cao khong guong ep. Von tu vung C1 phong phu, collocation chinh xac (sustained cognitive stamina, intermittent variable rewards, persuasive design tactics, enforceable regulatory safeguards). Ngu phap da dang, chinh xac gan nhu tuyet doi.',
    TRUE
);
