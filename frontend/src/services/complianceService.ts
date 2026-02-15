import { api } from './api';
import type {
  ComplianceReport,
  AuditLog,
  PolicyDecisionLog,
  Obligation,
} from '../types/compliance';

interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export const complianceService = {
  async generateReport(startDate: string, endDate: string): Promise<ComplianceReport> {
    const response = await api.get<ComplianceReport>(
      `/compliance/report?startDate=${encodeURIComponent(startDate)}&endDate=${encodeURIComponent(endDate)}`
    );
    return response.data;
  },

  async getAuditLogs(page = 0, size = 50): Promise<PageResponse<AuditLog>> {
    const response = await api.get<PageResponse<AuditLog>>(
      `/compliance/audit-logs?page=${page}&size=${size}`
    );
    return response.data;
  },

  async getPolicyDecisions(page = 0, size = 50): Promise<PageResponse<PolicyDecisionLog>> {
    const response = await api.get<PageResponse<PolicyDecisionLog>>(
      `/compliance/policy-decisions?page=${page}&size=${size}`
    );
    return response.data;
  },

  async getObligations(page = 0, size = 50): Promise<PageResponse<Obligation>> {
    const response = await api.get<PageResponse<Obligation>>(
      `/compliance/obligations?page=${page}&size=${size}`
    );
    return response.data;
  },
};

export default complianceService;
