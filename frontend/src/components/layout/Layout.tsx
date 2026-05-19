import React from 'react';
import { Outlet, NavLink, useNavigate } from 'react-router-dom';

const Layout: React.FC = () => {
  const navigate = useNavigate();
  const role = localStorage.getItem('role') || '';
  const fullName = localStorage.getItem('fullName') || 'User';
  const isManager = role === 'MANAGER' || role === 'ADMIN';

  const handleLogout = () => {
    localStorage.clear();
    navigate('/login');
  };

  return (
    <div style={{ display: 'flex', minHeight: '100vh' }}>
      {/* Sidebar */}
      <aside style={{
        width: 220, background: '#1e293b', borderRight: '1px solid #334155',
        display: 'flex', flexDirection: 'column', padding: '24px 0', flexShrink: 0
      }}>
        {/* Logo */}
        <div style={{ padding: '0 20px 24px', borderBottom: '1px solid #334155' }}>
          <div style={{ fontSize: 18, fontWeight: 700, color: '#f1f5f9' }}>⚡ LoanEngine</div>
          <div style={{ fontSize: 11, color: '#64748b', marginTop: 2 }}>Risk Scoring System</div>
        </div>

        {/* Nav Links */}
        <nav style={{ flex: 1, padding: '16px 0' }}>
          {isManager && (
            <NavItem to="/dashboard" icon="📊" label="Dashboard" />
          )}
          <NavItem to="/applications" icon="📋" label="Applications" />
          {isManager && (
            <NavItem to="/high-risk" icon="🚨" label="High Risk" />
          )}
        </nav>

        {/* User info */}
        <div style={{ padding: '16px 20px', borderTop: '1px solid #334155' }}>
          <div style={{ fontSize: 13, fontWeight: 500, color: '#f1f5f9' }}>{fullName}</div>
          <div style={{ fontSize: 11, color: '#64748b', marginBottom: 12 }}>
            {role.replace('_', ' ')}
          </div>
          <button className="btn-ghost" style={{ width: '100%', fontSize: 12 }} onClick={handleLogout}>
            Sign Out
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main style={{ flex: 1, overflow: 'auto', padding: '28px 32px', background: '#0f172a' }}>
        <Outlet />
      </main>
    </div>
  );
};

const NavItem: React.FC<{ to: string; icon: string; label: string }> = ({ to, icon, label }) => (
  <NavLink to={to} style={({ isActive }) => ({
    display: 'flex', alignItems: 'center', gap: 10, padding: '10px 20px',
    color: isActive ? '#f1f5f9' : '#94a3b8',
    background: isActive ? 'rgba(59,130,246,0.15)' : 'transparent',
    borderLeft: isActive ? '3px solid #3b82f6' : '3px solid transparent',
    textDecoration: 'none', fontSize: 14, fontWeight: isActive ? 600 : 400,
    transition: 'all 0.15s',
  })}>
    <span>{icon}</span>
    <span>{label}</span>
  </NavLink>
);

export default Layout;
