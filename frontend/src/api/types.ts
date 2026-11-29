// Backend DTO'larinin birebir TS karsiliklari (com.etu.expensemanagement.dto)

export interface Employee {
  id: number;
  firstName: string;
  lastName: string;
  departmentId: number | null;
  departmentName: string | null;
  supervisorId: number | null;
  roleId: number | null;
  roleName: string | null;
  startDate: string; // ISO date
  mail: string | null;
  manager: boolean; // roleId >= 2 (manager/admin/finance_admin)
}

export interface Vendor {
  id: number;
  name: string;
}

export interface Category {
  id: number;
  name: string;
}

export interface Currency {
  id: number;
  name: string;
  decimalName: string;
}

export type ExpenseStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'PAID';

export interface Expense {
  id: number;
  employeeId: number;
  employeeName: string;
  departmentId: number;
  departmentName: string;
  vendorId: number;
  vendorName: string;
  categoryId: number;
  categoryName: string;
  currencyId: number;
  currencyName: string;
  expenseDate: string; // ISO date
  amount: number;
  status: ExpenseStatus;
  decisionNote: string | null;
}

export interface CreateExpenseRequest {
  vendorId: number;
  categoryId: number;
  currencyId: number;
  amount: number;
  expenseDate: string;
}

export interface DecisionRequest {
  comment?: string;
}

// Backend PageResponse<T> (frontend Page<T> ile ayni sekil). Sayfa no 0-tabanli.
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: { field: string; message: string }[];
}
