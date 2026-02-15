import { api } from './api';
import type { Visit, VisitCreateRequest, VisitSearchResponse } from '../types/visit';

export const visitService = {
  async create(data: VisitCreateRequest): Promise<Visit> {
    const response = await api.post<Visit>('/visits', data);
    return response.data;
  },

  async getById(id: string): Promise<Visit> {
    const response = await api.get<Visit>(`/visits/${id}`);
    return response.data;
  },

  async getByPatientId(patientId: string, page = 0, size = 20): Promise<VisitSearchResponse> {
    const params = new URLSearchParams();
    params.append('page', page.toString());
    params.append('size', size.toString());

    const response = await api.get<VisitSearchResponse>(`/visits/patient/${patientId}?${params.toString()}`);
    return response.data;
  },

  async search(
    startDate?: string,
    endDate?: string,
    emergencyOnly?: boolean,
    page = 0,
    size = 20
  ): Promise<VisitSearchResponse> {
    const params = new URLSearchParams();
    if (startDate) params.append('startDate', startDate);
    if (endDate) params.append('endDate', endDate);
    if (emergencyOnly !== undefined) params.append('emergencyOnly', emergencyOnly.toString());
    params.append('page', page.toString());
    params.append('size', size.toString());

    const response = await api.get<VisitSearchResponse>(`/visits?${params.toString()}`);
    return response.data;
  },

  async update(id: string, data: VisitCreateRequest): Promise<Visit> {
    const response = await api.put<Visit>(`/visits/${id}`, data);
    return response.data;
  },
};

export default visitService;
