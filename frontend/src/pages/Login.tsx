import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { ApiError, login } from '../api/client';

/**
 * Mail + şifre ile giriş. POST /api/auth/login çağrılır, dönen JWT saklanır
 * (client.ts) ve sonraki tüm isteklere "Authorization: Bearer <token>" olarak eklenir.
 * Kayıt ekranı yoktur; yeni çalışanları yetkili kullanıcılar ekler (REQ-01/REQ-04).
 */
export default function Login() {
  const navigate = useNavigate();
  const [mail, setMail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    if (!mail.trim() || !password) return;
    setBusy(true);
    setError(null);
    try {
      await login(mail.trim(), password);
      navigate('/', { replace: true });
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Giriş başarısız');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="login-wrap">
      <form className="card login-card" onSubmit={submit}>
        <h1>Harcama Yönetimi</h1>
        <p className="muted">Kurumsal mail ve şifrenizle giriş yapın.</p>
        <label>
          <p>E-posta</p>
          <input
            autoFocus
            type="email"
            autoComplete="username"
            value={mail}
            onChange={(e) => setMail(e.target.value)}
            placeholder="ad.soyad@sirket.com"
          />
        </label>
        <label>
          Şifre
          <input
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
          />
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit" disabled={busy || !mail.trim() || !password}>
          {busy ? 'Giriş yapılıyor…' : 'Giriş'}
        </button>
      </form>
    </div>
  );
}
