export interface Visit {
  id: string;
  visitId: string;
  patientId: string;
  patientName: string;
  doctorId?: string;
  doctorName?: string;
  visitDate: string;
  visitType?: string;
  chiefComplaint?: string;
  diagnosis?: string;
  notes?: string;
  isEmergency: boolean;
  emergencyJustification?: string;
  createdAt: string;
  updatedAt: string;
  createdBy: string;
}

export interface VisitCreateRequest {
  patientId: string;
  doctorId?: string;
  visitDate: string;
  visitType?: string;
  chiefComplaint?: string;
  diagnosis?: string;
  notes?: string;
  isEmergency?: boolean;
  emergencyJustification?: string;
}

export interface VisitSearchResponse {
  content: Visit[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
