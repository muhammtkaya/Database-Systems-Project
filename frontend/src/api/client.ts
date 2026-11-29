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
    Role,
    Vendor,
} from './types';

const BASE = 'http://localhost:8080';
const ID_KEY = 'devEmployeeId';

// --- Gecici "dev kimlik" (gercek login/JWT sonraki faz) ---
export function getEmployeeId(): string | null {
    try {
        return localStorage.getItem(ID_KEY);
    } catch {
        return null;
    }
}
export function setEmployeeId(id: string) {
    try {
        localStorage.setItem(ID_KEY, id);
    } catch {
        /* localStorage yoksa yok say */
    }
}
export function clearEmployeeId() {
    try {
        localStorage.removeItem(ID_KEY);
    } catch {
        /* yok say */
    }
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
    const id = getEmployeeId();
    if (id) headers['X-Dev-Employee-Id'] = id; // her istekte dev kimligi
    if (opts.body) headers['Content-Type'] = 'application/json';

    const res = await fetch(BASE + path, { ...opts, headers });
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;

    if (!res.ok) {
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
