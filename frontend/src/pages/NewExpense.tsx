import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError, createExpense, listCategories, listCurrencies, listVendors } from '../api/client';
import type { Expense } from '../api/types';

const today = () => new Date().toISOString().slice(0, 10);

export default function NewExpense() {
  const qc = useQueryClient();
  const vendors = useQuery({ queryKey: ['vendors'], queryFn: listVendors });
  const categories = useQuery({ queryKey: ['categories'], queryFn: listCategories });
  const currencies = useQuery({ queryKey: ['currencies'], queryFn: listCurrencies });

  const [vendorId, setVendorId] = useState('');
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

  function submit(e: FormEvent) {
    e.preventDefault();
    setOk(null);
    mutation.mutate({
      vendorId: parseInt(vendorId, 10),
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
        <label>
          Satıcı (Vendor)
          <select value={vendorId} onChange={(e) => setVendorId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {vendors.data?.map((v) => (
              <option key={v.id} value={v.id}>{v.name}</option>
            ))}
          </select>
        </label>

        <label>
          Kategori
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {categories.data?.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
        </label>

        <label>
          Para Birimi
          <select value={currencyId} onChange={(e) => setCurrencyId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {currencies.data?.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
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

        <button type="submit" disabled={mutation.isPending}>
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
