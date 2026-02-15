import { api } from './api';
import type {
  Patient,
  PatientCreateRequest,
  PatientUpdateRequest,
  PatientSearchResponse,
  DuplicateWarningResponse,
} from '../types/patient';

export const patientService = {
  async create(data: PatientCreateRequest, force = false): Promise<Patient | DuplicateWarningResponse> {
    const response = await api.post<Patient | DuplicateWarningResponse>(`/patients?force=${force}`, data);
    return response.data;
  },

  async getById(id: string): Promise<Patient> {
    const response = await api.get<Patient>(`/patients/${id}`);
    return response.data;
  },

  async search(query?: string, page = 0, size = 20): Promise<PatientSearchResponse> {
    const params = new URLSearchParams();
    if (query) params.append('q', query);
    params.append('page', page.toString());
    params.append('size', size.toString());

    const response = await api.get<PatientSearchResponse>(`/patients?${params.toString()}`);
    return response.data;
  },

  async update(id: string, data: PatientUpdateRequest): Promise<Patient> {
    const response = await api.put<Patient>(`/patients/${id}`, data);
    return response.data;
  },
};

export const isDuplicateWarning = (
  response: Patient | DuplicateWarningResponse
): response is DuplicateWarningResponse => {
  return 'warning' in response && 'potentialDuplicates' in response;
};

export default patientService;
