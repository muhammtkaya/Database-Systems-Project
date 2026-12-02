import { useMemo, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import {
  ApiError,
  getCompanyReport,
  getDepartmentReport,
  getMyReport,
  getMe,
  listCurrencies,
  listVendors,
  type ReportParams,
} from '../api/client';
import { isFinanceAdmin, isManager } from '../api/roles';
import type {
  ExpenseStatus,
  ReportGranularity,
  ReportScope,
  SpendingReportResponse,
} from '../api/types';

const money = new Intl.NumberFormat('tr-TR', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});
const fmt = (n: number) => money.format(n);

const GRAN_LABEL: Record<ReportGranularity, string> = {
  day: 'Gün',
  week: 'Hafta',
  month: 'Ay',
  quarter: 'Çeyrek',
  year: 'Yıl',
};

const STATUS_LABEL: Record<ExpenseStatus, string> = {
  PENDING: 'Onay bekliyor',
  APPROVED: 'Onaylandı',
  REJECTED: 'Reddedildi',
  PAID: 'Ödendi',
};

const SCOPE_LABEL: Record<ReportScope, string> = {
  ME: 'Kendim',
  DEPARTMENT: 'Departmanım',
  COMPANY: 'Şirket',
};

type StatusFilter = '' | ExpenseStatus;

/** Para birimi başına ölçeklenen oransal çubuk içeren kırılım tablosu. */
interface BreakdownRow {
  key: string;
  name: string;
  currencyId: number;
  currencyName: string;
  total: number;
  expenseCount: number;
}

function BreakdownTable({
  title,
  nameHeader,
  rows,
}: {
  title: string;
  nameHeader: string;
  rows: BreakdownRow[];
}) {
  // Çubuk, aynı para birimi içindeki en büyük tutara göre ölçeklenir.
  const maxByCurrency = useMemo(() => {
    const m = new Map<number, number>();
    for (const r of rows) m.set(r.currencyId, Math.max(m.get(r.currencyId) ?? 0, r.total));
    return m;
  }, [rows]);

  return (
    <div className="report-section">
      <h3>{title}</h3>
      <table className="grid">
        <thead>
          <tr>
            <th>{nameHeader}</th>
            <th>Para Birimi</th>
            <th className="right">Adet</th>
            <th className="right">Toplam</th>
            <th className="bar-cell">Pay</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => {
            const max = maxByCurrency.get(r.currencyId) ?? 0;
            const pct = max > 0 ? Math.round((r.total / max) * 100) : 0;
            return (
              <tr key={r.key}>
                <td>{r.name}</td>
                <td>{r.currencyName}</td>
                <td className="right">{r.expenseCount}</td>
                <td className="right">{fmt(r.total)}</td>
                <td className="bar-cell">
                  <div className="bar-track">
                    <div className="bar-fill" style={{ width: `${pct}%` }} />
                  </div>
                </td>
              </tr>
            );
          })}
          {rows.length === 0 && (
            <tr>
              <td colSpan={5} className="muted center">
                Kayıt yok.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}

export default function Reports() {
  const me = useQuery({ queryKey: ['me'], queryFn: getMe });
  const currencies = useQuery({ queryKey: ['currencies'], queryFn: listCurrencies });
  const vendors = useQuery({ queryKey: ['vendors'], queryFn: () => listVendors() });

  const canDepartment = isManager(me.data);
  const canCompany = isFinanceAdmin(me.data);

  const [scope, setScope] = useState<ReportScope>('ME');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [granularity, setGranularity] = useState<ReportGranularity>('month');
  const [status, setStatus] = useState<StatusFilter>('');
  const [currencyId, setCurrencyId] = useState<string>('');
  const [vendorId, setVendorId] = useState<string>('');

  const params: ReportParams = {
    from: from || undefined,
    to: to || undefined,
    granularity,
    status: status || undefined,
    currencyId: currencyId ? Number(currencyId) : undefined,
    vendorId: vendorId ? Number(vendorId) : undefined,
  };

  const report = useQuery({
    queryKey: ['report', scope, params],
    queryFn: (): Promise<SpendingReportResponse> => {
      if (scope === 'COMPANY') return getCompanyReport(params);
      if (scope === 'DEPARTMENT') return getDepartmentReport(params);
      return getMyReport(params);
    },
    enabled: !!me.data,
  });

  const data = report.data;

  const timeSeriesMax = useMemo(() => {
    const m = new Map<number, number>();
    for (const p of data?.timeSeries ?? [])
      m.set(p.currencyId, Math.max(m.get(p.currencyId) ?? 0, p.total));
    return m;
  }, [data]);

  return (
    <div>
      <h2>Raporlar</h2>
      <p className="muted">
        Harcama özetleri. Tutarlar para birimleri arasında toplanmaz; her satır tek bir para birimine
        aittir. Varsayılan: son 12 ay, onaylanmış + ödenmiş giderler.
      </p>

      <div className="card form filters">
        <label>
          Kapsam
          <select value={scope} onChange={(e) => setScope(e.target.value as ReportScope)}>
            <option value="ME">{SCOPE_LABEL.ME}</option>
            {canDepartment && <option value="DEPARTMENT">{SCOPE_LABEL.DEPARTMENT}</option>}
            {canCompany && <option value="COMPANY">{SCOPE_LABEL.COMPANY}</option>}
          </select>
        </label>
        <label>
          Başlangıç
          <input type="date" value={from} max={to || undefined} onChange={(e) => setFrom(e.target.value)} />
        </label>
        <label>
          Bitiş
          <input type="date" value={to} min={from || undefined} onChange={(e) => setTo(e.target.value)} />
        </label>
        <label>
          Dönem
          <select
            value={granularity}
            onChange={(e) => setGranularity(e.target.value as ReportGranularity)}
          >
            {(Object.keys(GRAN_LABEL) as ReportGranularity[]).map((g) => (
              <option key={g} value={g}>
                {GRAN_LABEL[g]}
              </option>
            ))}
          </select>
        </label>
        <label>
          Durum
          <select value={status} onChange={(e) => setStatus(e.target.value as StatusFilter)}>
            <option value="">Onaylı + Ödenen</option>
            <option value="APPROVED">Onaylandı</option>
            <option value="PAID">Ödendi</option>
            <option value="PENDING">Onay bekliyor</option>
            <option value="REJECTED">Reddedildi</option>
          </select>
        </label>
        <label>
          Para Birimi
          <select value={currencyId} onChange={(e) => setCurrencyId(e.target.value)}>
            <option value="">Hepsi</option>
            {(currencies.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </label>
        <label>
          Satıcı
          <select value={vendorId} onChange={(e) => setVendorId(e.target.value)}>
            <option value="">Hepsi</option>
            {(vendors.data ?? []).map((v) => (
              <option key={v.id} value={v.id}>
                {v.name}
              </option>
            ))}
          </select>
        </label>
      </div>

      {report.isLoading && <p>Yükleniyor…</p>}
      {report.isError && <p className="error">{(report.error as ApiError).message}</p>}

      {data && !report.isLoading && !report.isError && (
        <>
          <div className="report-section">
            <h3>Genel Toplam</h3>
            {data.statuses.length > 0 && (
              <p className="muted">
                Durum: {data.statuses.map((s) => STATUS_LABEL[s]).join(', ')} · {data.from} – {data.to}
              </p>
            )}
            <div className="summary-tiles">
              {data.totalsByCurrency.map((t) => (
                <div className="summary-tile" key={t.currencyId}>
                  <div className="label">{t.currencyName}</div>
                  <div className="value">{fmt(t.total)}</div>
                  <div className="sub">{t.expenseCount} gider</div>
                </div>
              ))}
              {data.totalsByCurrency.length === 0 && (
                <p className="muted">Seçilen aralıkta gider bulunamadı.</p>
              )}
            </div>
          </div>

          <div className="report-section">
            <h3>Dönem Bazında ({GRAN_LABEL[granularity]})</h3>
            <table className="grid">
              <thead>
                <tr>
                  <th>Dönem</th>
                  <th>Para Birimi</th>
                  <th className="right">Adet</th>
                  <th className="right">Toplam</th>
                  <th className="bar-cell">Pay</th>
                </tr>
              </thead>
              <tbody>
                {data.timeSeries.map((p) => {
                  const max = timeSeriesMax.get(p.currencyId) ?? 0;
                  const pct = max > 0 ? Math.round((p.total / max) * 100) : 0;
                  return (
                    <tr key={`${p.periodStart}-${p.currencyId}`}>
                      <td>{p.periodStart}</td>
                      <td>{p.currencyName}</td>
                      <td className="right">{p.expenseCount}</td>
                      <td className="right">{fmt(p.total)}</td>
                      <td className="bar-cell">
                        <div className="bar-track">
                          <div className="bar-fill" style={{ width: `${pct}%` }} />
                        </div>
                      </td>
                    </tr>
                  );
                })}
                {data.timeSeries.length === 0 && (
                  <tr>
                    <td colSpan={5} className="muted center">
                      Kayıt yok.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          <BreakdownTable
            title="Kategori Bazında"
            nameHeader="Kategori"
            rows={data.byCategory.map((c) => ({
              key: `${c.categoryId}-${c.currencyId}`,
              name: c.categoryName,
              currencyId: c.currencyId,
              currencyName: c.currencyName,
              total: c.total,
              expenseCount: c.expenseCount,
            }))}
          />

          {data.byDepartment.length > 0 && (
            <BreakdownTable
              title="Departman Bazında"
              nameHeader="Departman"
              rows={data.byDepartment.map((d) => ({
                key: `${d.departmentId}-${d.currencyId}`,
                name: d.departmentName,
                currencyId: d.currencyId,
                currencyName: d.currencyName,
                total: d.total,
                expenseCount: d.expenseCount,
              }))}
            />
          )}

          {data.byEmployee.length > 0 && (
            <BreakdownTable
              title="Çalışan Bazında"
              nameHeader="Çalışan"
              rows={data.byEmployee.map((em) => ({
                key: `${em.employeeId}-${em.currencyId}`,
                name: em.employeeName,
                currencyId: em.currencyId,
                currencyName: em.currencyName,
                total: em.total,
                expenseCount: em.expenseCount,
              }))}
            />
          )}
        </>
      )}
    </div>
  );
}
