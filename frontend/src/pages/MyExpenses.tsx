import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { ApiError, listMyExpenses } from '../api/client';
import type { ExpenseStatus } from '../api/types';

const STATUS_LABEL: Record<ExpenseStatus, string> = {
  PENDING: 'Onay bekliyor',
  APPROVED: 'Onaylandı',
  REJECTED: 'Reddedildi',
  PAID: 'Ödendi',
};

export default function MyExpenses() {
  const [page, setPage] = useState(0);
  const PAGE_SIZE = 5; // demo: sayfalamanin gorunur calismasi icin kucuk tutuldu
  const q = useQuery({ queryKey: ['my-expenses', page], queryFn: () => listMyExpenses(page, PAGE_SIZE) });

  if (q.isLoading) return <p>Yükleniyor…</p>;
  if (q.isError) return <p className="error">{(q.error as ApiError).message}</p>;

  const data = q.data!;
  return (
    <div>
      <h2>Taleplerim</h2>
      <table className="grid">
        <thead>
          <tr>
            <th>Satıcı</th><th>Kategori</th><th>Tarih</th>
            <th className="right">Tutar</th><th>Durum</th><th>Not</th>
          </tr>
        </thead>
        <tbody>
          {data.content.map((e) => (
            <tr key={e.id}>
              <td>{e.vendorName}</td>
              <td>{e.categoryName}</td>
              <td>{e.expenseDate}</td>
              <td className="right">{e.amount} {e.currencyName}</td>
              <td><span className={`badge ${e.status.toLowerCase()}`}>{STATUS_LABEL[e.status]}</span></td>
              <td className="muted">{e.decisionNote ?? '—'}</td>
            </tr>
          ))}
          {data.content.length === 0 && (
            <tr><td colSpan={6} className="muted center">Henüz gider talebin yok.</td></tr>
          )}
        </tbody>
      </table>

      <div className="pager">
        <button type="button" disabled={data.first} onClick={() => setPage((p) => p - 1)}>← Önceki</button>
        <span>Sayfa {data.number + 1} / {Math.max(data.totalPages, 1)} · {data.totalElements} kayıt</span>
        <button type="button" disabled={data.last} onClick={() => setPage((p) => p + 1)}>Sonraki →</button>
      </div>
    </div>
  );
}
