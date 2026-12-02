import { useQuery } from '@tanstack/react-query';
import { Link } from 'react-router-dom';
import { getMe } from '../api/client';
import { isAdmin, isFinanceAdmin, isManager } from '../api/roles';

export default function Dashboard() {
  const me = useQuery({ queryKey: ['me'], queryFn: getMe });

  if (me.isLoading) return <p>Yükleniyor…</p>;
  if (me.isError) return <p className="error">Kimlik alınamadı: {(me.error as Error).message}</p>;

  const e = me.data!;
  return (
    <div>
      <h2>Panel</h2>
      <div className="card">
        <div className="kv"><span>Ad Soyad</span><b>{e.firstName} {e.lastName}</b></div>
        <div className="kv"><span>Çalışan ID</span><b>{e.id}</b></div>
        <div className="kv"><span>E-posta</span><b>{e.mail ?? '—'}</b></div>
        <div className="kv"><span>Departman</span><b>{e.departmentName ?? '—'}</b></div>
        <div className="kv"><span>Rol</span><b>{e.roleName ?? '—'}</b></div>
        <div className="kv"><span>İşe Başlama</span><b>{e.startDate}</b></div>
      </div>

      <div className="tiles">
        <Link className="tile" to="/expenses/new">
          <h3>Gider Aç</h3>
          <p>Yeni bir harcama kaydı oluştur.</p>
        </Link>
        <Link className="tile" to="/expenses/my">
          <h3>Taleplerim</h3>
          <p>Kendi giderlerin ve onay durumları.</p>
        </Link>
        <Link className="tile" to="/reports">
          <h3>Raporlar</h3>
          <p>Harcama özetleri: dönem, kategori ve kırılımlar.</p>
        </Link>

        {isManager(e) && (
          <>
            <Link className="tile" to="/admin/pending">
              <h3>Onay Bekleyen</h3>
              <p>Departmanının onay bekleyen giderleri.</p>
            </Link>
            <Link className="tile" to="/admin/history">
              <h3>Geçmiş</h3>
              <p>Onaylanmış/ödenmiş giderler, filtreli.</p>
            </Link>
            <Link className="tile" to="/admin/team">
              <h3>Takım</h3>
              <p>Departmanındaki çalışanlar.</p>
            </Link>
          </>
        )}
        {isAdmin(e) && (
          <Link className="tile" to="/admin/employees/new">
            <h3>Çalışan Ekle</h3>
            <p>Yeni çalışan kaydı oluştur.</p>
          </Link>
        )}
        {isFinanceAdmin(e) && (
          <>
            <Link className="tile" to="/admin/categories/new">
              <h3>Kategori Ekle</h3>
              <p>Yeni harcama kategorisi tanımla.</p>
            </Link>
            <Link className="tile" to="/admin/payouts">
              <h3>Toplu Ödeme</h3>
              <p>Onaylı giderleri topluca öde.</p>
            </Link>
          </>
        )}
      </div>
    </div>
  );
}
