export type Gender = 'MALE' | 'FEMALE' | 'OTHER' | 'PREFER_NOT_TO_SAY';

export interface Patient {
  id: string;
  patientId: string;
  fullName: string;
  dateOfBirth: string;
  gender?: Gender;
  phone: string;
  email?: string;
  address?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
  createdAt: string;
  updatedAt: string;
}

export interface PatientCreateRequest {
  fullName: string;
  dateOfBirth: string;
  gender?: Gender;
  phone: string;
  email?: string;
  address?: string;
  emergencyContactName?: string;
  emergencyContactPhone?: string;
}

export interface PatientUpdateRequest extends PatientCreateRequest {}

export interface PatientSummary {
  id: string;
  patientId: string;
  fullName: string;
  dateOfBirth: string;
  phone: string;
}

export interface PatientSearchResponse {
  content: PatientSummary[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface DuplicateWarningResponse {
  warning: string;
  potentialDuplicates: Patient[];
  proceedUrl: string;
}
