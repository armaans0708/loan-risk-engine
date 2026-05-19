export interface User {
  username: string;
  fullName: string;
  role: 'LOAN_OFFICER' | 'MANAGER' | 'ADMIN';
  token: string;
}

export interface RiskSummary {
  riskScore: number;
  riskBand: 'LOW' | 'MEDIUM' | 'HIGH' | 'VERY_HIGH';
  recommendation: 'APPROVE' | 'REVIEW' | 'REJECT';
  approvedAmount?: number;
  interestRatePct?: number;
  ruleFlags?: string[];
  scoredAt?: string;
}

export interface LoanApplication {
  id: string;
  applicationNumber: string;
  applicantName: string;
  applicantEmail: string;
  loanType: 'PERSONAL' | 'HOME' | 'AUTO' | 'BUSINESS' | 'EDUCATION';
  requestedAmount: number;
  requestedTenureMonths: number;
  purpose: string;
  status: 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'DISBURSED';
  submittedAt: string;
  decidedAt?: string;
  latestRiskScore?: RiskSummary;
}

export interface DashboardSummary {
  totalApplications: number;
  pendingReview: number;
  approvedToday: number;
  rejectedToday: number;
  approvalRatePct: number;
  averageRiskScore: number;
  byStatus: Record<string, number>;
  byLoanType: Record<string, number>;
  byRiskBand: Record<string, number>;
  approvalTrend: TrendPoint[];
}

export interface TrendPoint {
  date: string;
  submitted: number;
  approved: number;
  rejected: number;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface AuditEntry {
  id: number;
  entityType: string;
  entityId: string;
  action: string;
  changedByRole: string;
  newValues: Record<string, unknown>;
  oldValues: Record<string, unknown>;
  createdAt: string;
}
