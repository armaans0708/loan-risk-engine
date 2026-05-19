import client from './client';
import { LoanApplication, PageResponse, DashboardSummary } from '../types';

export const loginApi = async (username: string, password: string) => {
  const res = await client.post('/api/v1/auth/login', { username, password });
  return res.data;
};

export const getApplications = async (page = 0, size = 20, status?: string):
  Promise<PageResponse<LoanApplication>> => {
  const params: Record<string, unknown> = { page, size, sortBy: 'submittedAt', sortDir: 'DESC' };
  if (status) params.status = status;
  const res = await client.get('/api/v1/applications', { params });
  return res.data;
};

export const getApplicationById = async (id: string): Promise<LoanApplication> => {
  const res = await client.get(`/api/v1/applications/${id}`);
  return res.data;
};

export const submitApplication = async (data: Record<string, unknown>) => {
  const res = await client.post('/api/v1/applications', data);
  return res.data;
};

export const triggerScoring = async (id: string) => {
  await client.post(`/api/v1/applications/${id}/score`);
};

export const makeDecision = async (id: string, decision: string, reason: string, overrideReason?: string) => {
  await client.post(`/api/v1/applications/${id}/decide`, {
    decision, decisionReason: reason, overrideReason
  });
};

export const getHighRiskApplications = async (): Promise<LoanApplication[]> => {
  const res = await client.get('/api/v1/applications/high-risk');
  return res.data;
};

export const getAuditTrail = async (id: string) => {
  const res = await client.get(`/api/v1/applications/${id}/audit`);
  return res.data;
};

export const getDashboardSummary = async (): Promise<DashboardSummary> => {
  const res = await client.get('/api/v1/dashboard/summary');
  return res.data;
};

export const getRiskDistribution = async () => {
  const res = await client.get('/api/v1/dashboard/risk-distribution');
  return res.data;
};
