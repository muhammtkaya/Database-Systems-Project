import type { Employee } from './types';

// Backend role_id degerleri (expense_management.role: 1..4)
export const ROLE = {
  EMPLOYEE: 1,
  MANAGER: 2,
  ADMIN: 3,
  FINANCE_ADMIN: 4,
} as const;

const rid = (e?: Employee | null) => e?.roleId ?? 0;

export const isManager = (e?: Employee | null) => rid(e) >= ROLE.MANAGER;       // onay/geçmiş/takım
export const isAdmin = (e?: Employee | null) => rid(e) >= ROLE.ADMIN;           // çalışan ekleme
export const isFinanceAdmin = (e?: Employee | null) => rid(e) === ROLE.FINANCE_ADMIN; // kategori + payout
