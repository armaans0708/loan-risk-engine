import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import ApplicationList from './pages/ApplicationList';
import ApplicationDetail from './pages/ApplicationDetail';
import HighRiskCases from './pages/HighRiskCases';
import Layout from './components/layout/Layout';
import './App.css';

const queryClient = new QueryClient({
  defaultOptions: { queries: { retry: 1, staleTime: 30000 } },
});

const PrivateRoute: React.FC<{ element: React.ReactElement; roles?: string[] }> = ({ element, roles }) => {
  const token = localStorage.getItem('token');
  const role = localStorage.getItem('role');
  if (!token) return <Navigate to="/login" replace />;
  if (roles && role && !roles.includes(role)) return <Navigate to="/applications" replace />;
  return element;
};

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/" element={<PrivateRoute element={<Layout />} />}>
            <Route index element={<Navigate to="/dashboard" replace />} />
            <Route
              path="dashboard"
              element={<PrivateRoute element={<Dashboard />} roles={['MANAGER', 'ADMIN']} />}
            />
            <Route path="applications" element={<PrivateRoute element={<ApplicationList />} />} />
            <Route path="applications/:id" element={<PrivateRoute element={<ApplicationDetail />} />} />
            <Route
              path="high-risk"
              element={<PrivateRoute element={<HighRiskCases />} roles={['MANAGER', 'ADMIN']} />}
            />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}

export default App;
