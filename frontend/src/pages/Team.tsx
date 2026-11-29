import { useQuery } from '@tanstack/react-query';
import { ApiError, listTeam } from '../api/client';

export default function Team() {
  const q = useQuery({ queryKey: ['team'], queryFn: listTeam });

  if (q.isLoading) return <p>Yükleniyor…</p>;
  if (q.isError) return <p className="error">{(q.error as ApiError).message}</p>;

  const rows = q.data!;
  return (
    <div>
      <h2>Takım</h2>
      <p className="muted">Departmanın (ve alt departmanların) çalışanları.</p>
      <table className="grid">
        <thead>
          <tr>
            <th>ID</th><th>Ad Soyad</th><th>Departman</th><th>Rol</th><th>E-posta</th><th>Yönetici ID</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((e) => (
            <tr key={e.id}>
              <td>{e.id}</td>
              <td>{e.firstName} {e.lastName}</td>
              <td>{e.departmentName ?? '—'}</td>
              <td>{e.roleName ?? '—'}</td>
              <td>{e.mail ?? '—'}</td>
              <td>{e.supervisorId ?? '—'}</td>
            </tr>
          ))}
          {rows.length === 0 && (
            <tr><td colSpan={6} className="muted center">Çalışan yok.</td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
