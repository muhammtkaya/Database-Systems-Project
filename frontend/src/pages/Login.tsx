import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { setEmployeeId } from '../api/client';

/**
 * GECICI dev giris: gercek sifre/JWT yerine employee id girilir ve X-Dev-Employee-Id
 * olarak her istege eklenir. (Mock roller: 101 finance_admin, 102-104 admin,
 * 105-108 manager, 109-120 employee)
 */
export default function Login() {
  const navigate = useNavigate();
  const [id, setId] = useState('');

  function submit(e: FormEvent) {
    e.preventDefault();
    const n = parseInt(id.trim(), 10);
    if (!Number.isInteger(n) || n <= 0) return;
    setEmployeeId(String(n));
    navigate('/');
  }

  return (
    <div className="login-wrap">
      <form className="card login-card" onSubmit={submit}>
        <h1>Harcama Yönetimi</h1>
        <p className="muted">Geçici geliştirme girişi — çalışan numaranı gir.</p>
        <label>
          Çalışan ID
          <input
            autoFocus
            type="number"
            min={1}
            value={id}
            onChange={(e) => setId(e.target.value)}
            placeholder="örn. 101 (finance_admin) veya 109 (employee)"
          />
        </label>
        <button type="submit" disabled={!id.trim()}>
          Giriş
        </button>
      </form>
    </div>
  );
}
