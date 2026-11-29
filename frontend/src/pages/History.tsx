import { useState } from 'react';
import { useInfiniteQuery } from '@tanstack/react-query';
import { ApiError, listExpenseHistory } from '../api/client';
import type { ExpenseStatus } from '../api/types';

const PAGE_SIZE = 10;

const STATUS_LABEL: Record<ExpenseStatus, string> = {
  PENDING: 'Onay bekliyor',
  APPROVED: 'Onaylandı',
  REJECTED: 'Reddedildi',
  PAID: 'Ödendi',
};

type StatusFilter = '' | ExpenseStatus;

export default function History() {
  const [status, setStatus] = useState<StatusFilter>('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');

  const filters = {
    status: status || undefined,
    from: from || undefined,
    to: to || undefined,
    size: PAGE_SIZE,
  };

  const q = useInfiniteQuery({
    queryKey: ['history', filters],
    queryFn: ({ pageParam }) => listExpenseHistory({ ...filters, cursor: pageParam }),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => (last.hasNext ? last.nextCursor ?? undefined : undefined),
  });

  const rows = q.data?.pages.flatMap((p) => p.content) ?? [];

  return (
    <div>
      <h2>Gider Geçmişi</h2>
      <p className="muted">
        Onaylanmış/ödenmiş giderler (varsayılan). Büyük veri için keyset sayfalama: toplam sayaç yerine
        “Daha fazla yükle”.
      </p>

      <div className="card form filters">
        <label>
          Durum
          <select value={status} onChange={(e) => setStatus(e.target.value as StatusFilter)}>
            <option value="">Onaylı + Ödenen</option>
            <option value="APPROVED">Onaylandı</option>
            <option value="PAID">Ödendi</option>
            <option value="REJECTED">Reddedildi</option>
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
      </div>

      {q.isLoading && <p>Yükleniyor…</p>}
      {q.isError && <p className="error">{(q.error as ApiError).message}</p>}

      {!q.isLoading && !q.isError && (
        <>
          <table className="grid">
            <thead>
              <tr>
                <th>Çalışan</th><th>Dept</th><th>Satıcı</th><th>Kategori</th><th>Tarih</th>
                <th className="right">Tutar</th><th>Durum</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((e) => (
                <tr key={e.id}>
                  <td>{e.employeeName} <span className="muted">#{e.employeeId}</span></td>
                  <td>{e.departmentName}</td>
                  <td>{e.vendorName}</td>
                  <td>{e.categoryName}</td>
                  <td>{e.expenseDate}</td>
                  <td className="right">{e.amount} {e.currencyName}</td>
                  <td><span className={`badge ${e.status.toLowerCase()}`}>{STATUS_LABEL[e.status]}</span></td>
                </tr>
              ))}
              {rows.length === 0 && (
                <tr><td colSpan={7} className="muted center">Kayıt yok.</td></tr>
              )}
            </tbody>
          </table>

          <div className="pager">
            <button
              type="button"
              disabled={!q.hasNextPage || q.isFetchingNextPage}
              onClick={() => q.fetchNextPage()}
            >
              {q.isFetchingNextPage ? 'Yükleniyor…' : q.hasNextPage ? 'Daha fazla yükle' : 'Hepsi yüklendi'}
            </button>
            <span className="muted">{rows.length} kayıt gösteriliyor</span>
          </div>
        </>
      )}
    </div>
  );
}
