import React, { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, Cell } from 'recharts';
import { getApplicationById, triggerScoring, makeDecision, getAuditTrail } from '../api/api';

const fmt = (n: number) =>
  n >= 10000000 ? `₹${(n / 10000000).toFixed(2)}Cr`
  : n >= 100000 ? `₹${(n / 100000).toFixed(2)}L`
  : `₹${n.toLocaleString()}`;

const ApplicationDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const qc = useQueryClient();
  const role = localStorage.getItem('role') || '';
  const isManager = role === 'MANAGER' || role === 'ADMIN';

  const [showDecisionForm, setShowDecisionForm] = useState(false);
  const [decisionType, setDecisionType] = useState('APPROVE');
  const [decisionReason, setDecisionReason] = useState('');
  const [overrideReason, setOverrideReason] = useState('');

  const { data: app, isLoading } = useQuery({
    queryKey: ['application', id],
    queryFn: () => getApplicationById(id!),
    refetchInterval: 5000,
  });

  const { data: auditLog } = useQuery({
    queryKey: ['audit', id],
    queryFn: () => getAuditTrail(id!),
  });

  const scoreMutation = useMutation({
    mutationFn: () => triggerScoring(id!),
    onSuccess: () => { setTimeout(() => qc.invalidateQueries({ queryKey: ['application', id] }), 3000); },
  });

  const decisionMutation = useMutation({
    mutationFn: () => makeDecision(id!, decisionType, decisionReason, overrideReason),
    onSuccess: () => {
      setShowDecisionForm(false);
      qc.invalidateQueries({ queryKey: ['application', id] });
    },
  });

  if (isLoading || !app) return <div className="loading">Loading application…</div>;

  const risk = app.latestRiskScore;
  const riskPct = risk ? (risk.riskScore * 100).toFixed(1) : null;

  const contributionData = (risk as any)?.featureContributions?.slice(0, 6)?.map((f: any) => ({
    name: f.featureName || f.feature_name,
    value: Math.abs(f.contribution || 0),
    positive: (f.contribution || 0) > 0,
  })) || [];

  return (
    <div>
      {/* Back */}
      <button className="btn-ghost" onClick={() => navigate('/applications')} style={{ marginBottom: 20, fontSize: 13 }}>
        ← Back to Applications
      </button>

      {/* Header */}
      <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', marginBottom: 24 }}>
        <div>
          <h1 style={{ fontSize: 20, fontWeight: 700 }}>{app.applicationNumber}</h1>
          <div style={{ color: 'var(--text-secondary)', marginTop: 4 }}>{app.applicantName} · {app.loanType} Loan</div>
        </div>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
          <span className={`badge badge-${app.status.toLowerCase()}`} style={{ fontSize: 12 }}>
            {app.status.replace('_', ' ')}
          </span>
          {app.status === 'SUBMITTED' && !risk && (
            <button className="btn-primary" onClick={() => scoreMutation.mutate()} disabled={scoreMutation.isPending}>
              {scoreMutation.isPending ? '⏳ Scoring…' : '🤖 Score Application'}
            </button>
          )}
          {isManager && app.status === 'UNDER_REVIEW' && (
            <button className="btn-primary" onClick={() => setShowDecisionForm(true)}>
              ✅ Make Decision
            </button>
          )}
        </div>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 20 }}>
        {/* Left column */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {/* Loan Details */}
          <div className="card">
            <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.5px', marginBottom: 14 }}>
              Loan Details
            </h3>
            <InfoRow label="Type" value={app.loanType} />
            <InfoRow label="Requested Amount" value={fmt(app.requestedAmount)} />
            <InfoRow label="Tenure" value={`${app.requestedTenureMonths} months`} />
            <InfoRow label="Purpose" value={app.purpose} />
            <InfoRow label="Submitted" value={new Date(app.submittedAt).toLocaleString()} />
            {app.decidedAt && <InfoRow label="Decided" value={new Date(app.decidedAt).toLocaleString()} />}
          </div>

          {/* Applicant Details */}
          <div className="card">
            <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.5px', marginBottom: 14 }}>
              Applicant
            </h3>
            <InfoRow label="Name" value={app.applicantName} />
            <InfoRow label="Email" value={app.applicantEmail} />
          </div>
        </div>

        {/* Right column — Risk Score */}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
          {risk ? (
            <div className="card" style={{ borderColor: getBorderColor(risk.riskBand) }}>
              <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.5px', marginBottom: 16 }}>
                Risk Assessment
              </h3>
              {/* Score gauge */}
              <div style={{ display: 'flex', alignItems: 'center', gap: 20, marginBottom: 16 }}>
                <div style={{
                  width: 80, height: 80, borderRadius: '50%',
                  background: `conic-gradient(${getBandColor(risk.riskBand)} ${risk.riskScore * 360}deg, #334155 0)`,
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                  position: 'relative'
                }}>
                  <div style={{
                    width: 60, height: 60, borderRadius: '50%', background: 'var(--bg-card)',
                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                    flexDirection: 'column'
                  }}>
                    <div style={{ fontSize: 14, fontWeight: 700, color: getBandColor(risk.riskBand) }}>{riskPct}%</div>
                  </div>
                </div>
                <div>
                  <div style={{ fontSize: 24, fontWeight: 700, color: getBandColor(risk.riskBand) }}>{risk.riskBand}</div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 2 }}>Risk Band</div>
                  <span className={`badge badge-${risk.recommendation?.toLowerCase()}`} style={{ marginTop: 6 }}>
                    {risk.recommendation}
                  </span>
                </div>
              </div>

              {risk.approvedAmount && (
                <div style={{ background: 'rgba(34,197,94,0.08)', border: '1px solid rgba(34,197,94,0.2)', borderRadius: 8, padding: 12, marginBottom: 12 }}>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 4 }}>OFFER</div>
                  <div style={{ fontSize: 18, fontWeight: 700, color: 'var(--accent-green)' }}>{fmt(risk.approvedAmount)}</div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>@ {risk.interestRatePct}% p.a.</div>
                </div>
              )}

              {risk.ruleFlags && risk.ruleFlags.length > 0 && (
                <div style={{ marginBottom: 12 }}>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 6, textTransform: 'uppercase', letterSpacing: '0.5px' }}>
                    Rule Flags
                  </div>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                    {risk.ruleFlags.map((flag: string) => (
                      <span key={flag} style={{ fontSize: 10, background: 'rgba(245,158,11,0.15)', color: '#fbbf24', padding: '3px 8px', borderRadius: 4, fontWeight: 600 }}>
                        {flag}
                      </span>
                    ))}
                  </div>
                </div>
              )}

              {/* Feature contributions chart */}
              {contributionData.length > 0 && (
                <div>
                  <div style={{ fontSize: 11, color: 'var(--text-muted)', marginBottom: 8, textTransform: 'uppercase', letterSpacing: '0.5px' }}>
                    Score Drivers
                  </div>
                  <ResponsiveContainer width="100%" height={160}>
                    <BarChart data={contributionData} layout="vertical">
                      <XAxis type="number" tick={{ fill: '#64748b', fontSize: 10 }} />
                      <YAxis type="category" dataKey="name" tick={{ fill: '#94a3b8', fontSize: 10 }} width={100} />
                      <Tooltip contentStyle={{ background: '#1e293b', border: '1px solid #334155', borderRadius: 8, fontSize: 12 }} />
                      <Bar dataKey="value" radius={[0, 3, 3, 0]}>
                        {contributionData.map((entry: any, i: number) => (
                          <Cell key={i} fill={entry.positive ? '#ef4444' : '#22c55e'} />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)', marginTop: 4 }}>
                    🔴 Increases risk &nbsp; 🟢 Decreases risk
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="card" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', minHeight: 200 }}>
              <div style={{ textAlign: 'center', color: 'var(--text-muted)' }}>
                <div style={{ fontSize: 32, marginBottom: 8 }}>🤖</div>
                <div>Not yet scored</div>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Decision Form Modal */}
      {showDecisionForm && (
        <div style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.7)', display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 1000 }}>
          <div className="card" style={{ width: 480, padding: 28 }}>
            <h3 style={{ marginBottom: 20, fontSize: 16, fontWeight: 700 }}>Make Decision</h3>
            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', marginBottom: 6, fontSize: 13, color: 'var(--text-secondary)' }}>Decision</label>
              <select value={decisionType} onChange={e => setDecisionType(e.target.value)}>
                <option value="APPROVE">Approve</option>
                <option value="REJECT">Reject</option>
                <option value="REQUEST_MORE_INFO">Request More Info</option>
              </select>
            </div>
            <div style={{ marginBottom: 14 }}>
              <label style={{ display: 'block', marginBottom: 6, fontSize: 13, color: 'var(--text-secondary)' }}>Reason *</label>
              <textarea rows={3} value={decisionReason} onChange={e => setDecisionReason(e.target.value)} placeholder="Explain the decision…" />
            </div>
            <div style={{ marginBottom: 20 }}>
              <label style={{ display: 'block', marginBottom: 6, fontSize: 13, color: 'var(--text-secondary)' }}>Override Reason (if overriding system)</label>
              <textarea rows={2} value={overrideReason} onChange={e => setOverrideReason(e.target.value)} placeholder="Why are you overriding the system recommendation?" />
            </div>
            <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
              <button className="btn-ghost" onClick={() => setShowDecisionForm(false)}>Cancel</button>
              <button
                className={decisionType === 'APPROVE' ? 'btn-success' : 'btn-danger'}
                onClick={() => decisionMutation.mutate()}
                disabled={decisionMutation.isPending || decisionReason.length < 10}
              >
                {decisionMutation.isPending ? 'Submitting…' : `Confirm ${decisionType}`}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Audit Log */}
      {auditLog && auditLog.length > 0 && (
        <div className="card" style={{ marginTop: 20 }}>
          <h3 style={{ fontSize: 13, fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.5px', marginBottom: 14 }}>
            Audit Trail
          </h3>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {auditLog.map((entry: any) => (
              <div key={entry.id} style={{ display: 'flex', gap: 12, fontSize: 13, alignItems: 'flex-start' }}>
                <div style={{ fontSize: 10, color: 'var(--text-muted)', minWidth: 130, paddingTop: 2 }}>
                  {new Date(entry.createdAt).toLocaleString()}
                </div>
                <div>
                  <span style={{ background: 'rgba(99,102,241,0.15)', color: '#a5b4fc', padding: '1px 8px', borderRadius: 4, fontSize: 11, fontWeight: 600, marginRight: 8 }}>
                    {entry.action}
                  </span>
                  <span style={{ color: 'var(--text-secondary)' }}>by {entry.changedByRole || 'SYSTEM'}</span>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

const InfoRow: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <div style={{ display: 'flex', justifyContent: 'space-between', padding: '7px 0', borderBottom: '1px solid rgba(51,65,85,0.5)' }}>
    <span style={{ color: 'var(--text-muted)', fontSize: 13 }}>{label}</span>
    <span style={{ color: 'var(--text-primary)', fontSize: 13, fontWeight: 500, maxWidth: '55%', textAlign: 'right' }}>{value || '—'}</span>
  </div>
);

const getBandColor = (band?: string) => ({
  LOW: 'var(--risk-low)', MEDIUM: 'var(--risk-medium)', HIGH: 'var(--risk-high)', VERY_HIGH: 'var(--risk-very-high)'
}[band || ''] || 'var(--text-secondary)');

const getBorderColor = (band?: string) => ({
  LOW: 'rgba(34,197,94,0.3)', MEDIUM: 'rgba(245,158,11,0.3)',
  HIGH: 'rgba(249,115,22,0.3)', VERY_HIGH: 'rgba(239,68,68,0.3)'
}[band || ''] || 'var(--border)');

export default ApplicationDetail;
