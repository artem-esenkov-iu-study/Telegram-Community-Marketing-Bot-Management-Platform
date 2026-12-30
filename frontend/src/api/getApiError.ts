import axios from "axios";


export function getApiError(error: unknown, fallback: string): string {

    if (!axios.isAxiosError(error)) {
        return fallback;
    }

    if (
        error.code === "ECONNABORTED" || error.code === "ETIMEDOUT"
    ) {
        return "Request timed out. Please try again.";
    }

    if (!error.response) {
        return "No response from server. Check your connection.";
    }

    const data: unknown = error.response.data;

    if (data && typeof data === "object" && "message" in data && typeof data.message === "string" && data.message.trim()) {
        return data.message;
    }

    return fallback;

}
