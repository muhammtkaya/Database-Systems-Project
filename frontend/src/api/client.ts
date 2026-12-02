import type {
    ApiErrorBody,
    Category,
    CreateEmployeeRequest,
    CreateExpenseRequest,
    Currency,
    CursorPage,
    Department,
    Employee,
    Expense,
    ExpenseStatus,
    Page,
    PayoutBatch,
    ReportGranularity,
    Role,
    SpendingReportResponse,
    Vendor,
} from './types';

const BASE = 'http://localhost:8080';
const TOKEN_KEY = 'authToken';

// --- JWT oturum belirteci (POST /api/auth/login ile alınır) ---
export function getToken(): string | null {
    try {
        return localStorage.getItem(TOKEN_KEY);
    } catch {
        return null;
    }
}
function setToken(token: string) {
    try {
        localStorage.setItem(TOKEN_KEY, token);
    } catch {
        /* localStorage yoksa yok say */
    }
}
export function clearToken() {
    try {
        localStorage.removeItem(TOKEN_KEY);
    } catch {
        /* yok say */
    }
}

export interface LoginResponse {
    token: string;
    tokenType: string;
    expiresInSeconds: number;
    employeeId: number;
}

/** Mail + şifre ile giriş; dönen JWT saklanır ve sonraki isteklere eklenir. */
export async function login(mail: string, password: string): Promise<LoginResponse> {
    const res = await request<LoginResponse>('/api/auth/login', {
        method: 'POST',
        body: JSON.stringify({ mail, password }),
    });
    setToken(res.token);
    return res;
}

export class ApiError extends Error {
    status: number;
    body: ApiErrorBody | null;
    constructor(status: number, message: string, body: ApiErrorBody | null) {
        super(message);
        this.status = status;
        this.body = body;
    }
}

async function request<T>(path: string, opts: RequestInit = {}): Promise<T> {
    const headers: Record<string, string> = { ...(opts.headers as Record<string, string>) };
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`; // her istekte JWT
    if (opts.body) headers['Content-Type'] = 'application/json';

    const res = await fetch(BASE + path, { ...opts, headers });
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;

    if (!res.ok) {
        if (res.status === 401) clearToken(); // süresi geçmiş/geçersiz belirteci temizle
        const body = data as ApiErrorBody | null;
        const msg = body?.message || res.statusText || `HTTP ${res.status}`;
        throw new ApiError(res.status, msg, body);
    }
    return data as T;
}

// --- Uc noktalar ---
export const getMe = () => request<Employee>('/api/employees/me');

// Referans listeleri (harcama formunun select'leri icin)
// Vendors sunucu tarafinda sinirli (cap); cok vendor olursa q ile aranir.
export const listVendors = (q?: string) =>
    request<Vendor[]>(`/api/vendors${q ? `?q=${encodeURIComponent(q)}` : ''}`);
export const listCategories = () => request<Category[]>('/api/categories');
export const listCurrencies = () => request<Currency[]>('/api/currencies');
export const listRoles = () => request<Role[]>('/api/roles');
export const listDepartments = () => request<Department[]>('/api/departments');

// Takım (manager/admin kapsamı) ve yönetim eklemeleri
export const listTeam = () => request<Employee[]>('/api/employees/team');

export const createEmployee = (req: CreateEmployeeRequest) =>
    request<Employee>('/api/employees', { method: 'POST', body: JSON.stringify(req) });

export const createCategory = (name: string) =>
    request<Category>('/api/categories', { method: 'POST', body: JSON.stringify({ name }) });

export const createExpense = (req: CreateExpenseRequest) =>
    request<Expense>('/api/expenses', { method: 'POST', body: JSON.stringify(req) });

// Backend artik sayfali donuyor: Page<Expense> (content + sayfa meta verisi)
export const listMyExpenses = (page = 0, size = 20) =>
    request<Page<Expense>>(`/api/expenses/my?page=${page}&size=${size}`);

export const listPending = (page = 0, size = 20) =>
    request<Page<Expense>>(`/api/expenses/pending?page=${page}&size=${size}`);

// Onaylanmis/odenmis tarihce: keyset (cursor) sayfalama + filtreler.
export interface HistoryParams {
    status?: ExpenseStatus;
    from?: string; // ISO date (dahil)
    to?: string;   // ISO date (dahil)
    departmentId?: number;
    employeeId?: number;
    cursor?: string;
    size?: number;
}
export const listExpenseHistory = (p: HistoryParams = {}) => {
    const qs = new URLSearchParams();
    if (p.status) qs.set('status', p.status);
    if (p.from) qs.set('from', p.from);
    if (p.to) qs.set('to', p.to);
    if (p.departmentId != null) qs.set('departmentId', String(p.departmentId));
    if (p.employeeId != null) qs.set('employeeId', String(p.employeeId));
    if (p.cursor) qs.set('cursor', p.cursor);
    if (p.size != null) qs.set('size', String(p.size));
    const q = qs.toString();
    return request<CursorPage<Expense>>(`/api/expenses/history${q ? `?${q}` : ''}`);
};

// Onay/Ret: id URL'de, govde sadece opsiyonel { comment }
export const approveExpense = (id: number, comment?: string) =>
    request<Expense>(`/api/expenses/${id}/approve`, {
        method: 'POST',
        body: JSON.stringify({ comment }),
    });

export const rejectExpense = (id: number, comment?: string) =>
    request<Expense>(`/api/expenses/${id}/reject`, {
        method: 'POST',
        body: JSON.stringify({ comment }),
    });

// Toplu ödeme (payout batch) — yalnız finance_admin
export const listPayoutBatches = () => request<PayoutBatch[]>('/api/payout-batches');

export const listEligibleExpenses = () =>
    request<Expense[]>('/api/payout-batches/eligible-expenses');

export const createPayoutBatch = (description: string, expenseIds: number[]) =>
    request<PayoutBatch>('/api/payout-batches', {
        method: 'POST',
        body: JSON.stringify({ description, expenseIds }),
    });

export const completePayoutBatch = (id: number) =>
    request<PayoutBatch>(`/api/payout-batches/${id}/complete`, { method: 'POST' });

export const cancelPayoutBatch = (id: number) =>
    request<PayoutBatch>(`/api/payout-batches/${id}/cancel`, { method: 'POST' });

// --- Raporlar ---
// Tum parametreler opsiyonel. from/to: dahil gunler (varsayilan son 12 ay).
// granularity varsayilani month, status varsayilani APPROVED+PAID.
export interface ReportParams {
    from?: string;        // ISO date (dahil)
    to?: string;          // ISO date (dahil)
    granularity?: ReportGranularity;
    status?: ExpenseStatus;
    currencyId?: number;
    vendorId?: number;
    departmentId?: number; // yalniz /department
}

function reportQuery(p: ReportParams): string {
    const qs = new URLSearchParams();
    if (p.from) qs.set('from', p.from);
    if (p.to) qs.set('to', p.to);
    if (p.granularity) qs.set('granularity', p.granularity);
    if (p.status) qs.set('status', p.status);
    if (p.currencyId != null) qs.set('currencyId', String(p.currencyId));
    if (p.vendorId != null) qs.set('vendorId', String(p.vendorId));
    if (p.departmentId != null) qs.set('departmentId', String(p.departmentId));
    const q = qs.toString();
    return q ? `?${q}` : '';
}

// Kendi harcama raporum (herkes)
export const getMyReport = (p: ReportParams = {}) =>
    request<SpendingReportResponse>(`/api/reports/me${reportQuery(p)}`);

// Departman (+ alt departmanlar) raporu — manager ve ustu
export const getDepartmentReport = (p: ReportParams = {}) =>
    request<SpendingReportResponse>(`/api/reports/department${reportQuery(p)}`);

// Sirket geneli raporu — yalniz finance_admin
export const getCompanyReport = (p: ReportParams = {}) =>
    request<SpendingReportResponse>(`/api/reports/company${reportQuery(p)}`);
