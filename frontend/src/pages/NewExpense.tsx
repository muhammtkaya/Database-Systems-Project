import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError, createExpense, listCategories, listCurrencies, listVendors } from '../api/client';
import type { Expense } from '../api/types';

const today = () => new Date().toISOString().slice(0, 10);

export default function NewExpense() {
  const qc = useQueryClient();
  const categories = useQuery({ queryKey: ['categories'], queryFn: listCategories });
  const currencies = useQuery({ queryKey: ['currencies'], queryFn: listCurrencies });

  // Vendor: aranabilir seçici (sunucu tarafı q filtresi + cap).
  const [vendorQuery, setVendorQuery] = useState('');
  const [vendorId, setVendorId] = useState<number | null>(null);
  const [vendorName, setVendorName] = useState('');
  const [vendorOpen, setVendorOpen] = useState(false);
  const vendors = useQuery({
    queryKey: ['vendors', vendorQuery],
    queryFn: () => listVendors(vendorQuery || undefined),
    enabled: vendorOpen,
  });

  const [categoryId, setCategoryId] = useState('');
  const [currencyId, setCurrencyId] = useState('');
  const [amount, setAmount] = useState('');
  const [expenseDate, setDate] = useState(today());
  const [ok, setOk] = useState<Expense | null>(null);

  const mutation = useMutation({
    mutationFn: createExpense,
    onSuccess: (created) => {
      setOk(created);
      setAmount('');
      qc.invalidateQueries({ queryKey: ['my-expenses'] });
      qc.invalidateQueries({ queryKey: ['pending'] });
    },
  });

  function pickVendor(id: number, name: string) {
    setVendorId(id);
    setVendorName(name);
    setVendorOpen(false);
  }

  function clearVendor() {
    setVendorId(null);
    setVendorName('');
    setVendorQuery('');
    setVendorOpen(true);
  }

  function submit(e: FormEvent) {
    e.preventDefault();
    if (vendorId == null) return;
    setOk(null);
    mutation.mutate({
      vendorId,
      categoryId: parseInt(categoryId, 10),
      currencyId: parseInt(currencyId, 10),
      amount: parseFloat(amount),
      expenseDate,
    });
  }

  const err = mutation.error as ApiError | null;

  return (
    <div>
      <h2>Gider Aç</h2>
      <form className="card form" onSubmit={submit}>
        <div className="field">
          <span className="field-label">Satıcı (Vendor)</span>
          {vendorId != null ? (
            <span className="combo-selected">
              <b>{vendorName}</b>
              <button type="button" onClick={clearVendor}>Değiştir</button>
            </span>
          ) : (
            <div className="combo">
              <input
                type="text"
                value={vendorQuery}
                onChange={(e) => { setVendorQuery(e.target.value); setVendorOpen(true); }}
                onFocus={() => setVendorOpen(true)}
                placeholder="Satıcı ara…"
              />
              {vendorOpen && (
                <ul className="combo-results">
                  {vendors.isLoading && <li className="muted">Aranıyor…</li>}
                  {vendors.data?.map((v) => (
                    <li
                      key={v.id}
                      onMouseDown={(e) => { e.preventDefault(); pickVendor(v.id, v.name); }}
                    >
                      {v.name}
                    </li>
                  ))}
                  {vendors.data?.length === 0 && <li className="muted">Eşleşen satıcı yok.</li>}
                </ul>
              )}
            </div>
          )}
        </div>

        <label>
          Kategori
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>

        <label>
          Para Birimi
          <select value={currencyId} onChange={(e) => setCurrencyId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {currencies.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </label>

        <label>
          Tutar
          <input type="number" step="0.01" min="0.01" value={amount}
                 onChange={(e) => setAmount(e.target.value)} required placeholder="örn. 1250.75" />
        </label>

        <label>
          Tarih
          <input type="date" value={expenseDate} max={today()}
                 onChange={(e) => setDate(e.target.value)} required />
        </label>

        <button type="submit" disabled={mutation.isPending || vendorId == null}>
          {mutation.isPending ? 'Gönderiliyor…' : 'Gideri Oluştur'}
        </button>

        {ok && (
          <p className="success">
            ✓ Gider oluşturuldu: {ok.vendorName} · {ok.categoryName} · {ok.amount} {ok.currencyName} · {ok.expenseDate} (onay bekliyor)
          </p>
        )}
        {err && <p className="error">✕ {err.status} — {err.message}</p>}
      </form>
      <p className="muted">
        Departman sunucuda senin kaydından alınır. Olmayan satıcı → 404, işe giriş tarihinden önce → 400.
      </p>
    </div>
  );
}
