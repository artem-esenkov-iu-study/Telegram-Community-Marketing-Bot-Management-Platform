import api from "../api/axios";

import type {
    AssistantRequest,
    AssistantResponse,
    AssistantMetrics
} from "../models/Assistant";


export async function askAssistant(question: string): Promise<AssistantResponse> {

    const request: AssistantRequest = {question: question.trim()};

    const response = await api.post<AssistantResponse>("/assistant/ask", request);

    return response.data;

}


export async function getAssistantMetrics(): Promise<AssistantMetrics> {

    const response = await api.get<AssistantMetrics>("/assistant/metrics");

    return response.data;

}