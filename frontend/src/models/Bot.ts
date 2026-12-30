import type {Community} from "./Community";

export interface Bot {

    id?: number;
    name: string;
    type: string;
    telegramUsername: string;
    description: string;
    status: string;
    community?: Community | null;
    tokenConfigured: boolean;
    
}

export type CreateBotRequest = Omit<Bot, "id" | "community" | "tokenConfigured"> & {botToken: string;};
export type UpdateBotRequest = Omit<Bot, "id" | "community" | "tokenConfigured"> & {botToken?: string;};