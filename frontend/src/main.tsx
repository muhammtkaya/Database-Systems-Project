import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';

import './index.css';
import Layout from './components/Layout';
import Login from './pages/Login';
import Dashboard from './pages/Dashboard';
import NewExpense from './pages/NewExpense';
import MyExpenses from './pages/MyExpenses';
import Reports from './pages/Reports';
import Pending from './pages/Pending';
import History from './pages/History';
import Team from './pages/Team';
import AddEmployee from './pages/AddEmployee';
import AddCategory from './pages/AddCategory';
import Payout from './pages/Payout';

const queryClient = new QueryClient({
  defaultOptions: { queries: { retry: false, refetchOnWindowFocus: false } },
});

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route element={<Layout />}>
            <Route path="/" element={<Dashboard />} />
            <Route path="/expenses/new" element={<NewExpense />} />
            <Route path="/expenses/my" element={<MyExpenses />} />
            <Route path="/reports" element={<Reports />} />
            <Route path="/admin/pending" element={<Pending />} />
            <Route path="/admin/history" element={<History />} />
            <Route path="/admin/team" element={<Team />} />
            <Route path="/admin/employees/new" element={<AddEmployee />} />
            <Route path="/admin/categories/new" element={<AddCategory />} />
            <Route path="/admin/payouts" element={<Payout />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
);
