import api from "../api/axios";
import type {Community, UpdateCommunityRequest, CreateCommunityRequest} from "../models/Community";

export const getAllCommunities = async (): Promise<Community[]> => {

    const response = await api.get("/communities");
    return response.data;

};


export const getCommunityById = async (id: number): Promise<Community> => {

    const response = await api.get(`/communities/${id}`);
    return response.data;

};


export const addCommunity = async (community: CreateCommunityRequest): Promise<Community> => {

    const response = await api.post<Community>("/communities", community);
    return response.data;

};


export const deleteCommunity = async (id: number): Promise<void> => {

    await api.delete(`/communities/${id}`);

};


export const editCommunity = async (id: number, community: UpdateCommunityRequest): Promise<Community> => {

    const response = await api.put(`/communities/${id}`, community);
    return response.data;

};


export const sendMessageToCommunity = async (communityId: number, botId: number, message: string): Promise<void> => {

    await api.post(`/communities/${communityId}/send-message`, {botId, message});

};
