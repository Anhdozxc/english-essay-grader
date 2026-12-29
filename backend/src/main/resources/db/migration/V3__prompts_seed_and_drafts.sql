-- =============================================================================
-- BandCraft AI — V3 Prompt Library Seed (20 IELTS Task 2 Prompts) & Essay Drafts
-- Stage 3A (T07-T08): F03 Prompt Library + F04 Writing Studio Auto-Save Drafts
-- Compatible with PostgreSQL 16 (Production) & H2 PostgreSQL Mode (Tests)
-- =============================================================================

-- 1. Extend writing_prompts with Task 2 question_type for UI classification
ALTER TABLE writing_prompts
    ADD COLUMN question_type VARCHAR(40) NOT NULL DEFAULT 'Opinion';

-- 2. Extend essays to support Writing Studio auto-save drafts & timer persistence
ALTER TABLE essays
    ADD COLUMN draft_content TEXT NOT NULL DEFAULT '';

ALTER TABLE essays
    ADD COLUMN word_count INTEGER NOT NULL DEFAULT 0;

ALTER TABLE essays
    ADD COLUMN time_spent_seconds INTEGER NOT NULL DEFAULT 0;

ALTER TABLE essays
    ADD CONSTRAINT chk_essays_word_count CHECK (word_count >= 0);

ALTER TABLE essays
    ADD CONSTRAINT chk_essays_time_spent CHECK (time_spent_seconds >= 0);

-- 3. Seed 20 curated IELTS Writing Task 2 prompts across 5 balanced topics
-- Topics: Education (4), Technology (4), Environment (4), Society (4), Work & Health (4)
-- Each prompt includes 4 Band 8.0+ academic collocations with concise meanings.

INSERT INTO writing_prompts (
    id, slug, title, task_type, topic_category, question_type, difficulty_band,
    prompt_text, vocab_hints_json, is_custom, created_by, is_published
) VALUES
-- ============================ EDUCATION (4) ==================================
(
    '10000000-0000-4000-8000-000000000001',
    'edu-practical-skills-vs-intellectual-inquiry',
    'Career Skills vs. Intellectual Inquiry in Universities',
    'IELTS_TASK_2',
    'Education',
    'Discussion',
    7.0,
    'Some educators argue that universities should focus primarily on practical career skills, while others believe academic institutions exist to foster broad intellectual inquiry. Discuss both views and give your own opinion.',
    '[{"phrase":"vocational readiness","meaning":"Practical preparedness for a specific career"},{"phrase":"critical inquiry","meaning":"Deep, independent questioning and analysis"},{"phrase":"employability prospects","meaning":"Chances of securing skilled employment"},{"phrase":"holistic curriculum","meaning":"Well-rounded educational program balancing theory and practice"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000002',
    'edu-standardized-testing-vs-alternative-assessment',
    'Standardized Testing vs. Alternative Assessment',
    'IELTS_TASK_2',
    'Education',
    'Opinion',
    8.0,
    'Standardized testing remains the primary method for evaluating student performance in secondary schools. Do you agree or disagree that alternative forms of assessment would better serve learners?',
    '[{"phrase":"rote memorization","meaning":"Learning through mechanical repetition without deep comprehension"},{"phrase":"formative assessment","meaning":"Ongoing evaluation that guides learning progress"},{"phrase":"academic benchmarking","meaning":"Comparing student outcomes against uniform standards"},{"phrase":"divergent thinking","meaning":"Creative problem-solving that explores multiple solutions"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000003',
    'edu-digital-distraction-in-classrooms',
    'Digital Distraction and Student Attention Spans',
    'IELTS_TASK_2',
    'Education',
    'Problem/Solution',
    7.5,
    'The widespread use of smartphones and laptops in schools has been linked to declining student concentration and shallow reading habits. What are the main causes of this problem, and what practical measures can schools take to address it?',
    '[{"phrase":"cognitive overload","meaning":"Mental exhaustion caused by excessive simultaneous information"},{"phrase":"sustained concentration","meaning":"Uninterrupted focus over an extended period"},{"phrase":"pedagogical integration","meaning":"Purposeful use of tools to support teaching goals"},{"phrase":"digital hygiene","meaning":"Healthy habits for managing screen time and focus"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000004',
    'edu-publicly-funded-higher-education',
    'Publicly Funded Higher Education for All',
    'IELTS_TASK_2',
    'Education',
    'Two-Part',
    8.0,
    'In several countries, governments cover the full tuition costs of university education for all citizens. Why do some nations adopt this policy, and do its long-term advantages outweigh the financial burden on taxpayers?',
    '[{"phrase":"upward social mobility","meaning":"Ability to improve socioeconomic status through education"},{"phrase":"fiscal sustainability","meaning":"Long-term capacity of a government to fund public programs"},{"phrase":"human capital investment","meaning":"Spending on skills and education to boost national productivity"},{"phrase":"tuition-free access","meaning":"Removal of direct fee barriers to university enrollment"}]',
    FALSE, NULL, TRUE
),

-- ============================ TECHNOLOGY (4) =================================
(
    '10000000-0000-4000-8000-000000000005',
    'tech-ai-replacing-human-decision-making',
    'AI Replacing Human Decision-Making',
    'IELTS_TASK_2',
    'Technology',
    'Opinion',
    8.0,
    'Artificial intelligence is increasingly replacing human decision-making in healthcare, finance, and law. To what extent do the benefits of this trend outweigh the potential risks to society?',
    '[{"phrase":"algorithmic accountability","meaning":"Clear responsibility for outcomes produced by automated systems"},{"phrase":"augment human capabilities","meaning":"Enhance rather than replace human judgment and expertise"},{"phrase":"diagnostic precision","meaning":"High level of accuracy in identifying complex issues"},{"phrase":"ethical oversight","meaning":"Independent supervision ensuring moral and legal standards"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000006',
    'tech-automation-and-future-of-employment',
    'Automation and the Future of Employment',
    'IELTS_TASK_2',
    'Technology',
    'Discussion',
    8.0,
    'Many jobs that were previously done by humans are now being performed by artificial intelligence and automated machines. Some people believe this will cause widespread unemployment, while others argue it will create better opportunities. Discuss both views and give your opinion.',
    '[{"phrase":"technological displacement","meaning":"Loss of jobs caused by automation and AI adoption"},{"phrase":"proactive reskilling initiatives","meaning":"Forward-looking workforce retraining programs"},{"phrase":"socioeconomic disparity","meaning":"Growing economic gap between different income groups"},{"phrase":"operational efficiency","meaning":"Delivering higher output with fewer wasted resources"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000007',
    'tech-data-privacy-erosion-smartphones',
    'Personal Data Privacy in the Digital Economy',
    'IELTS_TASK_2',
    'Technology',
    'Problem/Solution',
    7.5,
    'Digital platforms routinely collect vast amounts of personal information from users to personalize content and advertising. What risks does this practice pose to individuals, and what steps should governments and technology companies take to protect privacy?',
    '[{"phrase":"pervasive surveillance","meaning":"Widespread, continuous monitoring of online behavior"},{"phrase":"informed consent","meaning":"Clear and transparent permission given before data collection"},{"phrase":"regulatory enforcement","meaning":"Strict application of laws with meaningful penalties"},{"phrase":"data monetization","meaning":"Generating revenue by analyzing or selling user information"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000008',
    'tech-social-media-and-public-discourse',
    'Social Media Algorithms and Public Discourse',
    'IELTS_TASK_2',
    'Technology',
    'Two-Part',
    7.5,
    'Online social networks have become the primary source of news for millions of citizens around the world. Why has this shift taken place, and is it a positive or negative development for informed public debate?',
    '[{"phrase":"algorithmic echo chambers","meaning":"Online environments that reinforce existing viewpoints"},{"phrase":"information literacy","meaning":"Skill to evaluate credibility and detect bias in media"},{"phrase":"civic polarization","meaning":"Deepening ideological division among citizens"},{"phrase":"democratized publishing","meaning":"Broad public ability to share news without traditional gatekeepers"}]',
    FALSE, NULL, TRUE
),

-- ============================ ENVIRONMENT (4) ================================
(
    '10000000-0000-4000-8000-000000000009',
    'env-urban-air-pollution-and-congestion',
    'Urban Air Pollution and Traffic Congestion',
    'IELTS_TASK_2',
    'Environment',
    'Problem/Solution',
    8.0,
    'Urban air pollution and traffic congestion continue to worsen in major metropolitan areas worldwide. What are the primary causes of this issue, and what practical measures can governments take to address it?',
    '[{"phrase":"vehicular emissions","meaning":"Harmful exhaust gases released by motor vehicles"},{"phrase":"transit-oriented infrastructure","meaning":"City planning built around efficient public transportation"},{"phrase":"congestion pricing","meaning":"Charging drivers fees to enter busy urban zones"},{"phrase":"respiratory morbidity","meaning":"Illness rates linked to breathing polluted air"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000010',
    'env-individual-action-vs-government-regulation',
    'Individual Choices vs. Government Climate Policy',
    'IELTS_TASK_2',
    'Environment',
    'Discussion',
    7.5,
    'Some people believe that combating climate change requires strict government legislation on corporations, whereas others argue that everyday changes in individual consumption habits are more effective. Discuss both views and give your opinion.',
    '[{"phrase":"systemic decarbonization","meaning":"Large-scale transition away from fossil fuel energy"},{"phrase":"binding emissions targets","meaning":"Legally enforceable limits on greenhouse gas output"},{"phrase":"collective stewardship","meaning":"Shared civic responsibility for protecting natural ecosystems"},{"phrase":"ecological footprint","meaning":"Total environmental impact of human consumption"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000011',
    'env-carbon-taxes-on-aviation-and-industry',
    'Carbon Taxes on Aviation and Heavy Industry',
    'IELTS_TASK_2',
    'Environment',
    'Opinion',
    8.0,
    'To accelerate the transition to clean energy, some economists propose imposing heavy carbon taxes on air travel and energy-intensive manufacturing. To what extent do you agree or disagree with this approach?',
    '[{"phrase":"market-based incentives","meaning":"Financial policies that encourage greener corporate behavior"},{"phrase":"regressive cost burden","meaning":"Price increases that disproportionately affect lower-income groups"},{"phrase":"clean energy transition","meaning":"Shift from coal and oil toward renewable power sources"},{"phrase":"green innovation","meaning":"Development of low-emission industrial technologies"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000012',
    'env-single-use-plastics-and-consumer-convenience',
    'Single-Use Plastics and Consumer Convenience',
    'IELTS_TASK_2',
    'Environment',
    'Two-Part',
    7.0,
    'Despite growing environmental awareness, single-use plastic packaging remains ubiquitous in supermarkets and food delivery services. Why is it so difficult to reduce reliance on disposable plastics, and what incentives would encourage sustainable alternatives?',
    '[{"phrase":"circular economy","meaning":"Production model focused on reuse, repair, and recycling"},{"phrase":"biodegradable substitutes","meaning":"Eco-friendly materials that break down naturally"},{"phrase":"extended producer responsibility","meaning":"Policy holding manufacturers accountable for packaging waste"},{"phrase":"marine ecosystem degradation","meaning":"Long-term damage to ocean habitats and wildlife"}]',
    FALSE, NULL, TRUE
),

-- ============================ SOCIETY (4) ====================================
(
    '10000000-0000-4000-8000-000000000013',
    'soc-delaying-marriage-and-parenthood',
    'Delaying Marriage and Parenthood Until Thirties',
    'IELTS_TASK_2',
    'Society',
    'Two-Part',
    7.0,
    'In many countries, young adults are delaying marriage and parenthood until their thirties. Why is this demographic shift occurring, and is it a positive or negative development for society?',
    '[{"phrase":"demographic transition","meaning":"Long-term change in population birth and age patterns"},{"phrase":"financial autonomy","meaning":"Economic independence before starting a family"},{"phrase":"childcare affordability","meaning":"Whether parents can reasonably pay for early childcare"},{"phrase":"intergenerational balance","meaning":"Healthy ratio between working-age adults and dependents"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000014',
    'soc-aging-populations-and-healthcare',
    'Aging Populations and Public Healthcare Strain',
    'IELTS_TASK_2',
    'Society',
    'Problem/Solution',
    8.0,
    'Longer life expectancy and declining birth rates are causing rapid population aging across many developed nations. What challenges does this trend create for healthcare and pension systems, and how can societies adapt effectively?',
    '[{"phrase":"dependency ratio","meaning":"Proportion of non-working dependents to working-age citizens"},{"phrase":"preventative healthcare","meaning":"Medical care aimed at stopping illness before it escalates"},{"phrase":"pension solvency","meaning":"Ability of retirement funds to pay promised benefits"},{"phrase":"age-inclusive employment","meaning":"Policies enabling older adults to stay productively employed"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000015',
    'soc-cultural-heritage-vs-urban-modernization',
    'Preserving Historic Architecture vs. Urban Modernization',
    'IELTS_TASK_2',
    'Society',
    'Discussion',
    7.5,
    'Some city planners insist that historic buildings should be preserved regardless of cost, while others argue that replacing aging structures with modern high-density housing is more practical. Discuss both views and give your opinion.',
    '[{"phrase":"architectural heritage","meaning":"Historically significant buildings reflecting cultural identity"},{"phrase":"adaptive reuse","meaning":"Repurposing historic structures for contemporary functions"},{"phrase":"urban density","meaning":"Concentration of residents and services within city zones"},{"phrase":"civic identity","meaning":"Shared sense of history and belonging within a community"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000016',
    'soc-public-funding-for-arts-vs-essential-services',
    'Public Funding for the Arts vs. Essential Services',
    'IELTS_TASK_2',
    'Society',
    'Opinion',
    7.5,
    'Some citizens argue that governments should stop subsidizing museums, theaters, and cultural festivals and redirect those funds exclusively toward healthcare and infrastructure. To what extent do you agree or disagree?',
    '[{"phrase":"cultural enrichment","meaning":"Enhancement of public life through arts and creativity"},{"phrase":"public resource allocation","meaning":"Strategic distribution of government tax revenues"},{"phrase":"social cohesion","meaning":"Sense of unity and mutual trust across diverse groups"},{"phrase":"creative economy","meaning":"Industries generating jobs and tourism from culture and design"}]',
    FALSE, NULL, TRUE
),

-- ============================ WORK & HEALTH (4) ==============================
(
    '10000000-0000-4000-8000-000000000017',
    'wh-remote-work-balance-vs-team-cohesion',
    'Remote Work: Flexibility vs. Team Cohesion',
    'IELTS_TASK_2',
    'Work & Health',
    'Discussion',
    7.0,
    'Remote work has become a permanent fixture for many corporations. Some people claim it improves work-life balance and mental wellbeing, while others warn it erodes team cohesion and mentorship. Discuss both views and give your opinion.',
    '[{"phrase":"organizational cohesion","meaning":"Strong collaboration and shared purpose across teams"},{"phrase":"commute-induced fatigue","meaning":"Physical and mental exhaustion from daily travel to work"},{"phrase":"hybrid work framework","meaning":"Structured blend of remote and in-office working days"},{"phrase":"informal mentorship","meaning":"Spontaneous skill-sharing through everyday office interaction"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000018',
    'wh-four-day-workweek-productivity',
    'The Four-Day Workweek and Employee Productivity',
    'IELTS_TASK_2',
    'Work & Health',
    'Opinion',
    7.5,
    'Trials in several countries suggest that reducing the standard working week to four days without cutting pay can improve both employee health and business output. Do you agree or disagree that most employers should adopt this model?',
    '[{"phrase":"output-oriented culture","meaning":"Evaluating performance by results rather than hours logged"},{"phrase":"sustained productivity","meaning":"Consistent high-quality performance without exhaustion"},{"phrase":"operational continuity","meaning":"Uninterrupted delivery of essential services to clients"},{"phrase":"employee retention","meaning":"Ability of an organization to keep experienced staff"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000019',
    'wh-sedentary-office-lifestyles-health',
    'Sedentary Office Lifestyles and Public Health',
    'IELTS_TASK_2',
    'Work & Health',
    'Problem/Solution',
    7.5,
    'Modern knowledge workers spend an increasing proportion of their day seated in front of computer screens, contributing to rising rates of obesity and cardiovascular disease. What factors reinforce this lifestyle, and what practical interventions can employers and cities introduce?',
    '[{"phrase":"sedentary behavior","meaning":"Prolonged sitting with very low physical energy expenditure"},{"phrase":"preventable chronic illness","meaning":"Long-term health conditions avoidable through lifestyle habits"},{"phrase":"ergonomic workplace design","meaning":"Office layouts engineered to support physical posture and movement"},{"phrase":"active commuting","meaning":"Traveling to work by walking, cycling, or active transit"}]',
    FALSE, NULL, TRUE
),
(
    '10000000-0000-4000-8000-000000000020',
    'wh-workplace-burnout-always-on-culture',
    'Workplace Burnout and Always-On Digital Culture',
    'IELTS_TASK_2',
    'Work & Health',
    'Two-Part',
    8.0,
    'With instant messaging and work emails accessible on mobile devices at any hour, many employees report chronic stress and burnout. Why do organizations struggle to respect personal boundaries, and what impact does this culture have on long-term workforce performance?',
    '[{"phrase":"chronic occupational burnout","meaning":"Severe long-term exhaustion driven by unmanaged work stress"},{"phrase":"right-to-disconnect legislation","meaning":"Laws protecting workers from after-hours work messages"},{"phrase":"psychological recovery","meaning":"Essential off-duty rest that restores mental sharpness"},{"phrase":"diminishing cognitive returns","meaning":"Falling decision quality when people work excessive hours"}]',
    FALSE, NULL, TRUE
);
