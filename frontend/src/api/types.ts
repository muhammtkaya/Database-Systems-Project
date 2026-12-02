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

export interface Role {
  id: number;
  name: string;
  description: string | null;
}

export interface Department {
  id: number;
  name: string;
  managerId: number | null;
  superDepartmentId: number | null;
}

export interface CreateEmployeeRequest {
  firstName: string;
  lastName: string;
  departmentId: number;
  roleId: number;
  startDate?: string;
  mail: string;
  password: string;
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

// Backend CursorPage<T>: buyuk/surekli buyuyen listeler icin keyset sayfalama.
// Toplam sayac yok; "nextCursor" ile devam edilir, "hasNext" daha fazla var mi.
export interface CursorPage<T> {
  content: T[];
  nextCursor: string | null;
  hasNext: boolean;
}

export type PayoutBatchStatus = 'DRAFT' | 'COMPLETED' | 'CANCELLED';

export interface PayoutBatch {
  id: number;
  description: string;
  status: PayoutBatchStatus;
  paymentDate: string | null;
  itemCount: number;
}

// --- Raporlar (com.etu.expensemanagement.dto.response) ---
// Tutarlar hicbir zaman para birimleri arasinda toplanmaz: her liste para birimi basina bir satir tasir.
export type ReportScope = 'ME' | 'DEPARTMENT' | 'COMPANY';
export type ReportGranularity = 'day' | 'week' | 'month' | 'quarter' | 'year';

export interface CurrencyTotal {
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

export interface TimeSeriesPoint {
  periodStart: string; // ISO date (donemin ilk gunu)
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

export interface CategoryTotal {
  categoryId: number;
  categoryName: string;
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

export interface DepartmentTotal {
  departmentId: number;
  departmentName: string;
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

export interface EmployeeTotal {
  employeeId: number;
  employeeName: string;
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

export interface SpendingReportResponse {
  scope: ReportScope;
  departmentId: number | null;
  from: string;  // ISO date
  to: string;    // ISO date
  granularity: string;
  statuses: ExpenseStatus[];
  totalsByCurrency: CurrencyTotal[];
  timeSeries: TimeSeriesPoint[];
  byCategory: CategoryTotal[];
  byDepartment: DepartmentTotal[];
  byEmployee: EmployeeTotal[];
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: { field: string; message: string }[];
}
