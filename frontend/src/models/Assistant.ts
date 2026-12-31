export type AssistantSource = "LOCAL" | "CACHE" | "GEMINI" | "SHARED" | "FALLBACK";


export interface AssistantRequest {

    question: string;

}


export interface AssistantResponse {

    answer: string;
    source: AssistantSource;

}


export interface AssistantMessage {

    id: string;
    role: "user" | "assistant";
    content: string;
    timestamp: number;
    source?: AssistantSource;

}


export interface AssistantMetrics {

    requests: number;
    failures: number;
    responses: Record<AssistantSource, number>;
    geminiAttempts: number;
    cacheHits: number;
    cacheMisses: number;
    averageMs: number;

}