import { useState, type FormEvent } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ApiError, createEmployee, listDepartments, listRoles } from '../api/client';
import type { Employee } from '../api/types';

export default function AddEmployee() {
  const qc = useQueryClient();
  const departments = useQuery({ queryKey: ['departments'], queryFn: listDepartments });
  const roles = useQuery({ queryKey: ['roles'], queryFn: listRoles });

  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [departmentId, setDepartmentId] = useState('');
  const [roleId, setRoleId] = useState('');
  const [supervisorId, setSupervisorId] = useState('');
  const [mail, setMail] = useState('');
  const [password, setPassword] = useState('');
  const [ok, setOk] = useState<Employee | null>(null);

  const mutation = useMutation({
    mutationFn: createEmployee,
    onSuccess: (created) => {
      setOk(created);
      setFirstName(''); setLastName(''); setMail(''); setPassword(''); setSupervisorId('');
      qc.invalidateQueries({ queryKey: ['team'] });
    },
  });

  function submit(e: FormEvent) {
    e.preventDefault();
    setOk(null);
    mutation.mutate({
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      departmentId: parseInt(departmentId, 10),
      roleId: parseInt(roleId, 10),
      supervisorId: supervisorId ? parseInt(supervisorId, 10) : undefined,
      mail: mail.trim(),
      password,
    });
  }

  const err = mutation.error as ApiError | null;

  return (
    <div>
      <h2>Çalışan Ekle</h2>
      <form className="card form" onSubmit={submit}>
        <label>
          Ad
          <input value={firstName} onChange={(e) => setFirstName(e.target.value)} required maxLength={100} />
        </label>
        <label>
          Soyad
          <input value={lastName} onChange={(e) => setLastName(e.target.value)} required maxLength={100} />
        </label>
        <label>
          Departman
          <select value={departmentId} onChange={(e) => setDepartmentId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {departments.data?.map((d) => <option key={d.id} value={d.id}>{d.name}</option>)}
          </select>
        </label>
        <label>
          Rol
          <select value={roleId} onChange={(e) => setRoleId(e.target.value)} required>
            <option value="" disabled>Seçiniz…</option>
            {roles.data?.map((r) => <option key={r.id} value={r.id}>{r.name}</option>)}
          </select>
        </label>
        <label>
          Yönetici Id (opsiyonel)
          <input type="number" min={1} value={supervisorId} onChange={(e) => setSupervisorId(e.target.value)} />
        </label>
        <label>
          E-posta
          <input type="email" value={mail} onChange={(e) => setMail(e.target.value)} required maxLength={255} />
        </label>
        <label>
          Parola
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required minLength={6} maxLength={100} />
        </label>

        <button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? 'Kaydediliyor…' : 'Çalışanı Ekle'}
        </button>

        {ok && <p className="success">✓ Eklendi: {ok.firstName} {ok.lastName} (#{ok.id}) · {ok.roleName}</p>}
        {err && <p className="error">✕ {err.status} — {err.message}</p>}
      </form>
      <p className="muted">
        admin yalnız kendi departman ağacına ekleyebilir; finance_admin tüm şirkete. Tekrar eden e-posta → 409.
      </p>
    </div>
  );
}
