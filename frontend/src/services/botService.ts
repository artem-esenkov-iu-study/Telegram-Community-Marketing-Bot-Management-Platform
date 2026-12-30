import type {Bot, CreateBotRequest, UpdateBotRequest} from "../models/Bot";
import api from "../api/axios";

export const addBotToCommunity = async (communityId: number, botId: number): Promise<Bot> => {

    const response = await api.post(`/communities/${communityId}/bots/${botId}`);
    return response.data;

};


export const removeBotFromCommunity = async (communityId: number, botId: number): Promise<void> => {

    await api.delete(`/communities/${communityId}/bots/${botId}`);

};


export const getAllBots = async (): Promise<Bot[]> => {

    const response = await api.get("/bots");
    return response.data;

};


export const getBotById = async (id: number): Promise<Bot> => {

    const response = await api.get(`/bots/${id}`);
    return response.data;

};


export const deleteBot = async (id: number) => {

    await api.delete(`/bots/${id}`);

};


export const addBot = async (bot: CreateBotRequest): Promise<Bot> => {

    const response = await api.post<Bot>("/bots", bot);
    return response.data;
};


export const editBot = async (id:number, bot: UpdateBotRequest): Promise<Bot> => {

    const response = await api.put<Bot>(`/bots/${id}`, bot);
    return response.data;

};