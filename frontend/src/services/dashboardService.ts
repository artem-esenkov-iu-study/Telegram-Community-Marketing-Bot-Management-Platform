import type {DashboardStats} from "../models/DashboardStats";
import api from "../api/axios";


export async function getDashboardStats(): Promise<DashboardStats> {

    const response = await api.get<DashboardStats>("/dashboard/stats");
    return response.data;

}