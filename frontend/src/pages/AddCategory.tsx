import { useState, type FormEvent } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { ApiError, createCategory } from '../api/client';
import type { Category } from '../api/types';

export default function AddCategory() {
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [ok, setOk] = useState<Category | null>(null);

  const mutation = useMutation({
    mutationFn: () => createCategory(name.trim()),
    onSuccess: (created) => {
      setOk(created);
      setName('');
      qc.invalidateQueries({ queryKey: ['categories'] });
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    setOk(null);
    mutation.mutate();
  }

  const err = mutation.error as ApiError | null;

  return (
    <div>
      <h2>Kategori Ekle</h2>
      <form className="card form" onSubmit={submit}>
        <label>
          Kategori Adı
          <input value={name} onChange={(e) => setName(e.target.value)} required maxLength={100} placeholder="örn. Ulaşım" />
        </label>
        <button type="submit" disabled={mutation.isPending || !name.trim()}>
          {mutation.isPending ? 'Kaydediliyor…' : 'Kategoriyi Ekle'}
        </button>
        {ok && <p className="success">✓ Eklendi: {ok.name} (#{ok.id})</p>}
        {err && <p className="error">✕ {err.status} — {err.message}</p>}
      </form>
      <p className="muted">Yalnızca finance_admin kategori ekleyebilir (403 aksi halde).</p>
    </div>
  );
}
