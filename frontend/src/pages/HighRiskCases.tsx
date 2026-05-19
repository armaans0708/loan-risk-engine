import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { getHighRiskApplications } from '../api/api';
import { LoanApplication } from '../types';

const fmt = (n: number) =>
  n >= 100000 ? `₹${(n / 100000).toFixed(1)}L` : `₹${n.toLocaleString()}`;

const HighRiskCases: React.FC = () => {
  const navigate = useNavigate();
  const { data, isLoading } = useQuery({
    queryKey: ['high-risk'],
    queryFn: getHighRiskApplications,
    refetchInterval: 15000,
  });

  if (isLoading) return <div className="loading">Loading high risk cases…</div>;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">🚨 High Risk Cases</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: 13, marginTop: 4 }}>
            Applications with HIGH or VERY_HIGH risk scores awaiting manual review
          </p>
        </div>
        <div style={{ background: 'rgba(239,68,68,0.1)', border: '1px solid rgba(239,68,68,0.3)', borderRadius: 8, padding: '8px 16px' }}>
          <span style={{ color: '#fca5a5', fontWeight: 700, fontSize: 20 }}>{data?.length || 0}</span>
          <span style={{ color: '#f87171', fontSize: 13, marginLeft: 6 }}>Flagged</span>
        </div>
      </div>

      {!data || data.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 60 }}>
          <div style={{ fontSize: 40, marginBottom: 12 }}>✅</div>
          <div style={{ color: 'var(--text-secondary)' }}>No high risk cases pending review</div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {data.map((app: LoanApplication) => (
            <div
              key={app.id}
              className="card"
              style={{
                cursor: 'pointer',
                borderColor: app.latestRiskScore?.riskBand === 'VERY_HIGH'
                  ? 'rgba(239,68,68,0.4)' : 'rgba(249,115,22,0.3)',
                display: 'flex', alignItems: 'center', justifyContent: 'space-between',
                padding: '16px 20px'
              }}
              onClick={() => navigate(`/applications/${app.id}`)}
            >
              <div style={{ display: 'flex', gap: 20, alignItems: 'center' }}>
                {/* Risk indicator */}
                <div style={{ textAlign: 'center', minWidth: 60 }}>
                  <div style={{
                    fontSize: 20, fontWeight: 800,
                    color: app.latestRiskScore?.riskBand === 'VERY_HIGH' ? '#ef4444' : '#f97316'
                  }}>
                    {app.latestRiskScore ? (app.latestRiskScore.riskScore * 100).toFixed(0) : '?'}%
                  </div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>RISK</div>
                </div>

                {/* Details */}
                <div>
                  <div style={{ fontWeight: 600, fontSize: 15 }}>{app.applicantName}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>
                    {app.applicationNumber} · {app.loanType} · {fmt(app.requestedAmount)}
                  </div>
                  {app.latestRiskScore?.ruleFlags && app.latestRiskScore.ruleFlags.length > 0 && (
                    <div style={{ display: 'flex', gap: 4, marginTop: 6, flexWrap: 'wrap' }}>
                      {app.latestRiskScore.ruleFlags.map((f: string) => (
                        <span key={f} style={{ fontSize: 10, background: 'rgba(245,158,11,0.15)', color: '#fbbf24', padding: '2px 7px', borderRadius: 4 }}>
                          {f}
                        </span>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <span className={`badge badge-${app.latestRiskScore?.riskBand?.toLowerCase() || 'high'}`}>
                  {app.latestRiskScore?.riskBand}
                </span>
                <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                  {new Date(app.submittedAt).toLocaleDateString()}
                </div>
                <span style={{ color: 'var(--accent-blue)', fontSize: 13 }}>View →</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default HighRiskCases;
