export interface AuditSummary {
  totalAuditLogs: number;
  actionCounts: Record<string, number>;
  userActivityCounts: Record<string, number>;
  phiAccessCount: number;
}

export interface PolicyDecisionSummary {
  totalDecisions: number;
  allowedDecisions: number;
  deniedDecisions: number;
  decisionsByDataset: Record<string, number>;
  decisionsByPurpose: Record<string, number>;
}

export interface ObligationSummary {
  totalObligations: number;
  obligationsByType: Record<string, number>;
  obligationsByStatus: Record<string, number>;
}

export interface EmergencyAccessRecord {
  visitId: string;
  patientId: string;
  username: string;
  accessTime: string;
  justification: string;
}

export interface DataAccessPattern {
  resourceType: string;
  action: string;
  count: number;
  period: string;
}

export interface ComplianceReport {
  generatedAt: string;
  reportPeriod: string;
  auditSummary: AuditSummary;
  policyDecisionSummary: PolicyDecisionSummary;
  obligationSummary: ObligationSummary;
  emergencyAccessRecords: EmergencyAccessRecord[];
  topDataAccessPatterns: DataAccessPattern[];
}

export interface AuditLog {
  id: string;
  userId: string;
  username: string;
  action: string;
  entityType: string;
  entityId: string;
  tableName: string;
  purpose: string;
  datasetId: string;
  timestamp: string;
  ipAddress: string;
  details: Record<string, unknown>;
}

export interface PolicyDecisionLog {
  id: string;
  userId: string;
  username: string;
  action: string;
  resource: string;
  datasetId: string;
  purpose: string;
  allowed: boolean;
  reason: string;
  timestamp: string;
}

export interface Obligation {
  id: string;
  userId: string;
  obligationId: string;
  status: string;
  entityType: string;
  entityId: string;
  satisfied: boolean;
  satisfiedAt: string | null;
  expiresAt: string | null;
  createdAt: string;
  metadata: Record<string, unknown>;
}
