import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ApiError,
  cancelPayoutBatch,
  completePayoutBatch,
  createPayoutBatch,
  listEligibleExpenses,
  listPayoutBatches,
} from '../api/client';
import type { PayoutBatchStatus } from '../api/types';

const STATUS_LABEL: Record<PayoutBatchStatus, string> = {
  DRAFT: 'Taslak',
  COMPLETED: 'Tamamlandı',
  CANCELLED: 'İptal',
};

export default function Payout() {
  const qc = useQueryClient();
  const [selected, setSelected] = useState<Set<number>>(new Set());
  const [description, setDescription] = useState('');
  const [msg, setMsg] = useState<string | null>(null);

  const eligible = useQuery({ queryKey: ['eligible-expenses'], queryFn: listEligibleExpenses });
  const batches = useQuery({ queryKey: ['payout-batches'], queryFn: listPayoutBatches });

  const refresh = () => {
    qc.invalidateQueries({ queryKey: ['eligible-expenses'] });
    qc.invalidateQueries({ queryKey: ['payout-batches'] });
    qc.invalidateQueries({ queryKey: ['history'] });
  };

  const onError = (e: unknown) => setMsg(`✕ ${(e as ApiError).status} — ${(e as ApiError).message}`);

  const create = useMutation({
    mutationFn: () => createPayoutBatch(description.trim(), [...selected]),
    onSuccess: (b) => { setMsg(`✓ Parti #${b.id} oluşturuldu (${b.itemCount} gider)`); setSelected(new Set()); setDescription(''); refresh(); },
    onError,
  });
  const complete = useMutation({
    mutationFn: (id: number) => completePayoutBatch(id),
    onSuccess: () => { setMsg('✓ Parti tamamlandı (giderler PAID)'); refresh(); },
    onError,
  });
  const cancel = useMutation({
    mutationFn: (id: number) => cancelPayoutBatch(id),
    onSuccess: () => { setMsg('✓ Parti iptal edildi (giderler tekrar uygun)'); refresh(); },
    onError,
  });

  const toggle = (id: number) => {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id); else next.add(id);
      return next;
    });
  };

  const busy = create.isPending || complete.isPending || cancel.isPending;
  const rows = eligible.data ?? [];

  return (
    <div>
      <h2>Toplu Ödeme</h2>
      {msg && <p className="banner">{msg}</p>}

      <h3>Uygun Giderler (onaylı, partiye alınmamış)</h3>
      {eligible.isLoading && <p>Yükleniyor…</p>}
      {eligible.isError && <p className="error">{(eligible.error as ApiError).message}</p>}
      {!eligible.isLoading && !eligible.isError && (
        <>
          <table className="grid">
            <thead>
              <tr>
                <th></th><th>Çalışan</th><th>Dept</th><th>Satıcı</th><th>Kategori</th>
                <th>Tarih</th><th className="right">Tutar</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((e) => (
                <tr key={e.id}>
                  <td><input type="checkbox" checked={selected.has(e.id)} onChange={() => toggle(e.id)} /></td>
                  <td>{e.employeeName} <span className="muted">#{e.employeeId}</span></td>
                  <td>{e.departmentName}</td>
                  <td>{e.vendorName}</td>
                  <td>{e.categoryName}</td>
                  <td>{e.expenseDate}</td>
                  <td className="right">{e.amount} {e.currencyName}</td>
                </tr>
              ))}
              {rows.length === 0 && (
                <tr><td colSpan={7} className="muted center">Uygun gider yok.</td></tr>
              )}
            </tbody>
          </table>

          <form className="card form" onSubmit={(e) => { e.preventDefault(); setMsg(null); create.mutate(); }}>
            <label>
              Parti Açıklaması
              <input value={description} onChange={(e) => setDescription(e.target.value)} required maxLength={500}
                     placeholder="örn. Kasım 2026 ödemeleri" />
            </label>
            <button type="submit" disabled={busy || selected.size === 0 || !description.trim()}>
              {create.isPending ? 'Oluşturuluyor…' : `Parti Oluştur (${selected.size} seçili)`}
            </button>
          </form>
        </>
      )}

      <h3>Partiler</h3>
      {batches.isLoading && <p>Yükleniyor…</p>}
      {batches.isError && <p className="error">{(batches.error as ApiError).message}</p>}
      {!batches.isLoading && !batches.isError && (
        <table className="grid">
          <thead>
            <tr>
              <th>No</th><th>Açıklama</th><th>Durum</th><th className="right">Gider</th>
              <th>Ödeme Tarihi</th><th>İşlem</th>
            </tr>
          </thead>
          <tbody>
            {batches.data!.map((b) => (
              <tr key={b.id}>
                <td>{b.id}</td>
                <td>{b.description}</td>
                <td><span className={`badge ${b.status.toLowerCase()}`}>{STATUS_LABEL[b.status]}</span></td>
                <td className="right">{b.itemCount}</td>
                <td>{b.paymentDate ?? '—'}</td>
                <td className="actions">
                  {b.status === 'DRAFT' ? (
                    <>
                      <button type="button" className="ok" disabled={busy}
                              onClick={() => { setMsg(null); complete.mutate(b.id); }}>Tamamla</button>
                      <button type="button" className="no" disabled={busy}
                              onClick={() => { setMsg(null); cancel.mutate(b.id); }}>İptal</button>
                    </>
                  ) : <span className="muted">—</span>}
                </td>
              </tr>
            ))}
            {batches.data!.length === 0 && (
              <tr><td colSpan={6} className="muted center">Henüz parti yok.</td></tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
