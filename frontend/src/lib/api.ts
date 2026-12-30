export type UserRole = "USER" | "ADMIN";
export type PlanType = "FREE" | "PRO";
export type FeedbackLanguage = "VI" | "EN";
export type TaskType = "IELTS_TASK_1" | "IELTS_TASK_2" | "GENERAL_ESSAY";
export type EssayStatus = "DRAFT" | "GRADED" | "ARCHIVED";
export type ExamSystem = "IELTS_TASK2" | "VSTEP_MOET";

export interface CriterionScore {
  code: string;
  label: string;
  score: number;
  strengths: string[];
  weaknesses: string[];
  comment: string;
}

export interface CriteriaBreakdown {
  taskResponse: CriterionScore;
  coherenceCohesion: CriterionScore;
  lexicalResource: CriterionScore;
  grammaticalRange: CriterionScore;
}

export interface EvaluationAnnotation {
  id: string;
  category: "GRAMMAR" | "VOCABULARY" | "COHERENCE" | "STRENGTH" | string;
  criterion: string;
  originalText: string;
  startIndex: number;
  endIndex: number;
  suggestedText: string;
  explanation: string;
}

export interface Band8Upgrade {
  originalSentence: string;
  upgradedSentence: string;
  improvements: string[];
}

export interface AnnotationCounts {
  grammar: number;
  lexical: number;
  coherence: number;
  strength: number;
  total: number;
}

export interface GradingEvaluationResponse {
  evaluationId: string;
  essayId: string;
  submissionVersionId: string;
  versionNo: number;
  essayTitle: string;
  promptTitle: string;
  promptText: string;
  essayContent: string;
  wordCount: number;
  timeSpentSeconds: number;
  examSystem: ExamSystem;
  examSystemLabel: string;
  scaleMax: number;
  overallScore: number;
  cefrLevel: string;
  cefrDescription: string;
  rubricVersion: string;
  anchorCountUsed: number;
  feedbackLanguage: FeedbackLanguage;
  modelName: string;
  promptTokens: number;
  completionTokens: number;
  latencyMs: number;
  criteria: CriteriaBreakdown;
  summaryFeedback: string;
  annotations: EvaluationAnnotation[];
  band8Upgrades: Band8Upgrade[];
  annotationCounts: AnnotationCounts;
  evaluatedAt: string;
}

export interface GradeEssayPayload {
  examSystem: ExamSystem;
  content?: string;
  timeSpentSeconds?: number;
}

export interface VocabHint {
  phrase: string;
  meaning: string;
}

export interface WritingPrompt {
  id: string;
  slug: string;
  title: string;
  taskType: TaskType;
  topicCategory: string;
  questionType: string;
  difficultyBand: number;
  promptText: string;
  vocabHints: VocabHint[];
  isCustom: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCustomPromptPayload {
  title: string;
  taskType?: TaskType;
  topicCategory?: string;
  questionType?: string;
  difficultyBand?: number;
  promptText: string;
  vocabHints?: VocabHint[];
}

export interface EssayDraft {
  id: string;
  userId: string;
  promptId: string | null;
  title: string;
  taskType: TaskType;
  customPromptText: string | null;
  draftContent: string;
  wordCount: number;
  timeSpentSeconds: number;
  latestVersionNo: number;
  latestOverallBand: number | null;
  status: EssayStatus;
  prompt: WritingPrompt | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateEssayPayload {
  promptId?: string | null;
  title?: string;
  taskType?: TaskType;
  customPromptText?: string | null;
  draftContent?: string;
  timeSpentSeconds?: number;
}

export interface SaveEssayDraftPayload {
  title?: string;
  customPromptText?: string | null;
  draftContent: string;
  timeSpentSeconds?: number;
}

export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  role: UserRole;
  planType: PlanType;
  currentLevel: string | null;
  targetBand: number;
  targetExamDate: string | null;
  feedbackLanguage: FeedbackLanguage;
  creditBalance: number;
  dailyCreditsUsed: number;
  dailyCreditsLimit: number | null;
  dailyCreditsRemaining: number | null;
  createdAt: string;
  updatedAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface RegisterPayload {
  fullName: string;
  email: string;
  password: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface UpdateProfilePayload {
  fullName: string;
  currentLevel: string | null;
  targetBand: number;
  targetExamDate: string | null;
  feedbackLanguage: FeedbackLanguage;
}

export interface ApiErrorPayload {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

const TOKEN_STORAGE_KEY = "bandcraft_access_token";

export const API_BASE_URL = (
  process.env.NEXT_PUBLIC_API_URL ??
  process.env.NEXT_PUBLIC_API_BASE_URL ??
  "http://localhost:8080"
).replace(/\/+$/, "");

export class ApiError extends Error {
  public readonly status: number;
  public readonly error: string;
  public readonly fieldErrors?: Record<string, string>;

  constructor(
    status: number,
    error: string,
    message: string,
    fieldErrors?: Record<string, string>
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.error = error;
    this.fieldErrors = fieldErrors;
  }
}

export function getStoredToken(): string | null {
  if (typeof window === "undefined") {
    return null;
  }
  try {
    return window.localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token: string): void {
  if (typeof window === "undefined") {
    return;
  }
  try {
    window.localStorage.setItem(TOKEN_STORAGE_KEY, token);
  } catch {
    // Ignore storage quota / private mode errors cleanly
  }
}

export function clearStoredToken(): void {
  if (typeof window === "undefined") {
    return;
  }
  try {
    window.localStorage.removeItem(TOKEN_STORAGE_KEY);
  } catch {
    // Ignore storage errors cleanly
  }
}

interface RequestOptions extends Omit<RequestInit, "body"> {
  body?: unknown;
  skipAuth?: boolean;
}

function defaultMessageForStatus(status: number): string {
  switch (status) {
    case 400:
      return "Invalid request data. Please review the form fields.";
    case 401:
      return "Your session has expired or credentials are invalid. Please sign in again.";
    case 403:
      return "You do not have permission to perform this action.";
    case 409:
      return "This email address is already registered.";
    case 503:
      return "Our AI examiner is temporarily busy. Your essay draft is saved—please retry in a moment.";
    default:
      return "Something went wrong while communicating with the server.";
  }
}

export async function apiRequest<T>(
  path: string,
  options: RequestOptions = {}
): Promise<T> {
  const { body, skipAuth = false, headers: customHeaders, ...rest } = options;

  const headers = new Headers(customHeaders);
  headers.set("Accept", "application/json");
  if (body !== undefined) {
    headers.set("Content-Type", "application/json");
  }

  if (!skipAuth) {
    const token = getStoredToken();
    if (token) {
      headers.set("Authorization", `Bearer ${token}`);
    }
  }

  let response: Response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      ...rest,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      cache: "no-store",
    });
  } catch {
    throw new ApiError(
      0,
      "NETWORK_ERROR",
      "Unable to reach BandCraft AI backend. Ensure the Spring Boot server is running on port 8080."
    );
  }

  const contentType = response.headers.get("content-type") ?? "";
  const isJson = contentType.includes("application/json");

  if (!response.ok) {
    let payload: Partial<ApiErrorPayload> | null = null;
    if (isJson) {
      try {
        payload = (await response.json()) as Partial<ApiErrorPayload>;
      } catch {
        payload = null;
      }
    }

    if (response.status === 401 && !skipAuth) {
      clearStoredToken();
    }

    throw new ApiError(
      payload?.status ?? response.status,
      payload?.error ?? "API_ERROR",
      payload?.message ?? defaultMessageForStatus(response.status),
      payload?.fieldErrors
    );
  }

  if (response.status === 204 || !isJson) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export const authApi = {
  register(payload: RegisterPayload): Promise<AuthResponse> {
    return apiRequest<AuthResponse>("/api/auth/register", {
      method: "POST",
      body: payload,
      skipAuth: true,
    });
  },

  login(payload: LoginPayload): Promise<AuthResponse> {
    return apiRequest<AuthResponse>("/api/auth/login", {
      method: "POST",
      body: payload,
      skipAuth: true,
    });
  },
};

export const userApi = {
  getMe(): Promise<UserProfile> {
    return apiRequest<UserProfile>("/api/users/me", {
      method: "GET",
    });
  },

  updateMe(payload: UpdateProfilePayload): Promise<UserProfile> {
    return apiRequest<UserProfile>("/api/users/me", {
      method: "PUT",
      body: payload,
    });
  },
};

export interface PromptFilterParams {
  topic?: string;
  taskType?: string;
  questionType?: string;
  q?: string;
}

export const promptApi = {
  list(params: PromptFilterParams = {}): Promise<WritingPrompt[]> {
    const search = new URLSearchParams();
    if (params.topic && params.topic !== "All") {
      search.set("topic", params.topic);
    }
    if (params.taskType && params.taskType !== "All") {
      search.set("taskType", params.taskType);
    }
    if (params.questionType && params.questionType !== "All") {
      search.set("questionType", params.questionType);
    }
    if (params.q && params.q.trim().length > 0) {
      search.set("q", params.q.trim());
    }
    const qs = search.toString();
    return apiRequest<WritingPrompt[]>(`/api/prompts${qs ? `?${qs}` : ""}`, {
      method: "GET",
    });
  },

  getById(id: string): Promise<WritingPrompt> {
    return apiRequest<WritingPrompt>(`/api/prompts/${id}`, {
      method: "GET",
    });
  },

  createCustom(payload: CreateCustomPromptPayload): Promise<WritingPrompt> {
    return apiRequest<WritingPrompt>("/api/prompts", {
      method: "POST",
      body: payload,
    });
  },
};

export const essayApi = {
  create(payload: CreateEssayPayload): Promise<EssayDraft> {
    return apiRequest<EssayDraft>("/api/essays", {
      method: "POST",
      body: payload,
    });
  },

  list(promptId?: string): Promise<EssayDraft[]> {
    const qs = promptId ? `?promptId=${encodeURIComponent(promptId)}` : "";
    return apiRequest<EssayDraft[]>(`/api/essays${qs}`, {
      method: "GET",
    });
  },

  getById(id: string): Promise<EssayDraft> {
    return apiRequest<EssayDraft>(`/api/essays/${id}`, {
      method: "GET",
    });
  },

  saveDraft(id: string, payload: SaveEssayDraftPayload): Promise<EssayDraft> {
    return apiRequest<EssayDraft>(`/api/essays/${id}/draft`, {
      method: "PUT",
      body: payload,
    });
  },
};

export const gradingApi = {
  gradeEssay(
    essayId: string,
    payload: GradeEssayPayload
  ): Promise<GradingEvaluationResponse> {
    return apiRequest<GradingEvaluationResponse>(`/api/essays/${essayId}/grade`, {
      method: "POST",
      body: payload,
    });
  },

  getLatestEvaluation(essayId: string): Promise<GradingEvaluationResponse> {
    return apiRequest<GradingEvaluationResponse>(
      `/api/essays/${essayId}/evaluations/latest`,
      {
        method: "GET",
      }
    );
  },
};
