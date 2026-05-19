import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { getApplications, triggerScoring } from '../api/api';
import { LoanApplication } from '../types';

const formatAmount = (n: number) =>
  n >= 10000000 ? `₹${(n / 10000000).toFixed(1)}Cr`
  : n >= 100000 ? `₹${(n / 100000).toFixed(1)}L`
  : `₹${n.toLocaleString()}`;

const StatusBadge: React.FC<{ status: string }> = ({ status }) => (
  <span className={`badge badge-${status.toLowerCase()}`}>{status.replace('_', ' ')}</span>
);

const RiskBadge: React.FC<{ band?: string }> = ({ band }) =>
  band ? <span className={`badge badge-${band.toLowerCase()}`}>{band.replace('_', ' ')}</span>
       : <span style={{ color: 'var(--text-muted)' }}>—</span>;

const ApplicationList: React.FC = () => {
  const navigate = useNavigate();
  const [page, setPage] = useState(0);
  const [statusFilter, setStatusFilter] = useState('');
  const [scoringId, setScoringId] = useState<string | null>(null);

  const { data, isLoading, refetch } = useQuery({
    queryKey: ['applications', page, statusFilter],
    queryFn: () => getApplications(page, 20, statusFilter || undefined),
  });

  const handleScore = async (e: React.MouseEvent, id: string) => {
    e.stopPropagation();
    setScoringId(id);
    try {
      await triggerScoring(id);
      setTimeout(() => { setScoringId(null); refetch(); }, 3000);
    } catch {
      setScoringId(null);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1 className="page-title">📋 Loan Applications</h1>
        <button className="btn-primary" onClick={() => navigate('/applications/new')} style={{ display: 'none' }}>
          + New Application
        </button>
      </div>

      {/* Filters */}
      <div style={{ display: 'flex', gap: 12, marginBottom: 20, flexWrap: 'wrap' }}>
        <select
          value={statusFilter}
          onChange={e => { setStatusFilter(e.target.value); setPage(0); }}
          style={{ width: 'auto', minWidth: 160 }}
        >
          <option value="">All Statuses</option>
          <option value="SUBMITTED">Submitted</option>
          <option value="UNDER_REVIEW">Under Review</option>
          <option value="APPROVED">Approved</option>
          <option value="REJECTED">Rejected</option>
          <option value="DISBURSED">Disbursed</option>
        </select>
      </div>

      {isLoading ? (
        <div className="loading">Loading applications…</div>
      ) : (
        <>
          <div className="table-container">
            <table>
              <thead>
                <tr>
                  <th>Application #</th>
                  <th>Applicant</th>
                  <th>Loan Type</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Risk Band</th>
                  <th>Score</th>
                  <th>Submitted</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {data?.content?.length === 0 ? (
                  <tr><td colSpan={9} style={{ textAlign: 'center', color: 'var(--text-muted)', padding: 40 }}>
                    No applications found
                  </td></tr>
                ) : data?.content?.map((app: LoanApplication) => (
                  <tr key={app.id} onClick={() => navigate(`/applications/${app.id}`)}>
                    <td style={{ fontFamily: 'monospace', fontSize: 12, color: 'var(--accent-blue)' }}>
                      {app.applicationNumber}
                    </td>
                    <td>
                      <div style={{ fontWeight: 500 }}>{app.applicantName}</div>
                      <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{app.applicantEmail}</div>
                    </td>
                    <td>
                      <span style={{ fontSize: 12, background: 'rgba(99,102,241,0.15)', color: '#a5b4fc', padding: '2px 8px', borderRadius: 4 }}>
                        {app.loanType}
                      </span>
                    </td>
                    <td style={{ fontWeight: 600 }}>{formatAmount(app.requestedAmount)}</td>
                    <td><StatusBadge status={app.status} /></td>
                    <td><RiskBadge band={app.latestRiskScore?.riskBand} /></td>
                    <td style={{ fontFamily: 'monospace' }}>
                      {app.latestRiskScore?.riskScore != null
                        ? <span style={{ color: getRiskColor(app.latestRiskScore.riskScore) }}>
                            {(app.latestRiskScore.riskScore * 100).toFixed(1)}%
                          </span>
                        : <span style={{ color: 'var(--text-muted)' }}>—</span>}
                    </td>
                    <td style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                      {new Date(app.submittedAt).toLocaleDateString()}
                    </td>
                    <td onClick={e => e.stopPropagation()}>
                      {!app.latestRiskScore && app.status === 'SUBMITTED' && (
                        <button
                          className="btn-ghost"
                          style={{ fontSize: 11, padding: '4px 10px' }}
                          onClick={(e) => handleScore(e, app.id)}
                          disabled={scoringId === app.id}
                        >
                          {scoringId === app.id ? '⏳ Scoring…' : '🤖 Score'}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          {data && data.totalPages > 1 && (
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginTop: 16, justifyContent: 'flex-end' }}>
              <span style={{ color: 'var(--text-muted)', fontSize: 13 }}>
                Page {page + 1} of {data.totalPages} ({data.totalElements} total)
              </span>
              <button className="btn-ghost" onClick={() => setPage(p => p - 1)} disabled={page === 0} style={{ padding: '6px 14px' }}>
                ← Prev
              </button>
              <button className="btn-ghost" onClick={() => setPage(p => p + 1)} disabled={page >= data.totalPages - 1} style={{ padding: '6px 14px' }}>
                Next →
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
};

const getRiskColor = (score: number) =>
  score < 0.25 ? 'var(--risk-low)' : score < 0.50 ? 'var(--risk-medium)' :
  score < 0.75 ? 'var(--risk-high)' : 'var(--risk-very-high)';

export default ApplicationList;
