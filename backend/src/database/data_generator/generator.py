"""Smart, realistic Turkish synthetic data generator with automatic cascading across related tables."""

from __future__ import annotations

import random
import time
from dataclasses import dataclass
from datetime import date, datetime, timedelta, timezone
from typing import Callable

from db import DatabaseClient

# Realistic Turkish names (first + last)
FIRST_NAMES = [
    "Ahmet", "Mehmet", "Mustafa", "Ali", "Hüseyin", "Hasan", "İbrahim", "Murat",
    "Emre", "Burak", "Can", "Kaan", "Kerem", "Oğuz", "Serkan", "Tolga",
    "Uğur", "Volkan", "Yusuf", "Ömer", "Furkan", "Onur", "Barış", "Mert",
    "Ayşe", "Fatma", "Zeynep", "Elif", "Merve", "Selin", "Deniz", "Ceren",
    "Büşra", "Ebru", "Esra", "Gamze", "Gizem", "Hande", "İrem", "Melis",
    "Nazlı", "Özge", "Pınar", "Seda", "Tuğçe", "Yağmur", "Aslı", "Derya",
]

LAST_NAMES = [
    "Yılmaz", "Kaya", "Demir", "Çelik", "Şahin", "Yıldız", "Yıldırım", "Öztürk",
    "Aydın", "Özdemir", "Arslan", "Doğan", "Kılıç", "Aslan", "Çetin", "Kara",
    "Koç", "Kurt", "Özkan", "Şimşek", "Polat", "Korkmaz", "Çakır", "Erdoğan",
    "Güneş", "Aksoy", "Acar", "Bozkurt", "Bulut", "Can", "Güler", "Keskin",
    "Taş", "Turan", "Uçar", "Ünal", "Yalçın", "Yavuz", "Aktaş", "Avcı",
]

DEPARTMENT_TEMPLATES = [
    "Genel Müdürlük",
    "Bilgi Teknolojileri",
    "Finans ve Muhasebe",
    "Pazarlama ve İletişim",
    "İnsan Kaynakları",
    "Satış ve İş Geliştirme",
    "Operasyon ve Lojistik",
    "Hukuk ve Uyum",
    "Yazılım Geliştirme",
    "Veri Mühendisliği",
    "Siber Güvenlik",
    "Bulut Altyapı",
    "Kalite Güvence (QA)",
    "Ürün Yönetimi",
    "Bütçe ve Raporlama",
    "Hazine ve Ödemeler",
    "İç Denetim",
    "Dijital Pazarlama",
    "Kurumsal İletişim",
    "Marka Yönetimi",
    "Kurumsal Satış",
    "Müşteri Başarısı",
    "Tedarik Zinciri",
    "İdari İşler",
    "Eğitim ve Gelişim",
    "Yetenek Kazanımı",
    "Mobil Uygulama Ekibi",
    "Backend Sistemleri",
    "Frontend Sistemleri",
    "Yapay Zeka ve Analitik",
]

# Category keyword -> realistic TRY (minor units / kurus) price range (min, max)
CATEGORY_TRY_RANGES: list[tuple[tuple[str, ...], tuple[int, int]]] = [
    (("yiyecek", "içecek", "yemek", "gıda", "food"), (15_000, 180_000)),        # 150 - 1,800 TL
    (("ulaşım", "seyahat", "yol", "yakıt", "travel"), (25_000, 950_000)),      # 250 - 9,500 TL
    (("konaklama", "otel", "hotel"), (250_000, 1_800_000)),                    # 2,500 - 18,000 TL
    (("yazılım", "lisans", "bulut", "software"), (60_000, 2_500_000)),         # 600 - 25,000 TL
    (("donanım", "ekipman", "hardware"), (400_000, 6_500_000)),                # 4,000 - 65,000 TL
    (("eğitim", "kurs", "konferans", "training"), (150_000, 2_200_000)),       # 1,500 - 22,000 TL
    (("ofis", "kırtasiye", "office"), (20_000, 450_000)),                      # 200 - 4,500 TL
    (("pazarlama", "reklam", "marketing"), (300_000, 5_000_000)),              # 3,000 - 50,000 TL
]

APPROVED_NOTES = [
    "Politikaya uygundur, onaylandı.",
    "Fatura ve tutar doğrulandı.",
    "Departman bütçesi dahilinde onaylandı.",
    "Uygundur.",
    "Proje kapsamı ile uyumlu, onaylandı.",
    "Geri ödeme listesine alınabilir.",
]

REJECTED_NOTES = [
    "Fiş/fatura belgesi eksik.",
    "Kategori harcama limiti aşıldı.",
    "Bütçe dışı talep, reddedildi.",
    "Mükerrer harcama şüphesi nedeniyle reddedildi.",
    "Ön onay alınmadan yapılan harcama.",
]

TR_ASCII_MAP = str.maketrans("çğıöşüÇĞİÖŞÜ ", "cgiosuCGIOSU.")
PLACEHOLDER_BCRYPT = "$2a$10$DEVPLACEHOLDERhashNOTREAL0000000000000000000000000"
TZ_IST = timezone(timedelta(hours=3))


@dataclass
class GenerationOptions:
    expense_count: int = 300_000
    target_departments: int = 25
    target_employees: int = 400
    target_batches: int = 24
    months_back: int = 24
    run_analyze: bool = True
    seed: int = 42


def _slug(text: str) -> str:
    return text.translate(TR_ASCII_MAP).lower()


def _price_range_for(category_name: str, currency_name: str) -> tuple[int, int]:
    cname = category_name.lower()
    low, high = (50_000, 600_000)  # fallback: 500 - 6,000 TL
    for keywords, rng in CATEGORY_TRY_RANGES:
        if any(k in cname for k in keywords):
            low, high = rng
            break
    # Scale down for USD / EUR so prices stay realistic in foreign currency
    cur = currency_name.lower()
    if "dolar" in cur or "usd" in cur or "euro" in cur or "eur" in cur:
        low = max(500, low // 35)
        high = max(2_500, high // 35)
    return low, high


class SyntheticDataGenerator:
    """Orchestrates automatic, referentially intact bulk generation across all schema tables."""

    def __init__(self, db: DatabaseClient):
        self.db = db

    def generate(
        self,
        opts: GenerationOptions,
        progress_cb: Callable[[int, str], None] | None = None,
    ) -> dict[str, int | float]:
        t0 = time.perf_counter()
        rng = random.Random(opts.seed)

        def report(pct: int, msg: str) -> None:
            if progress_cb:
                progress_cb(pct, msg)

        report(2, "Referans tabloları (role, category, vendor, currency) kontrol ediliyor...")
        self.db.ensure_default_references()

        inserted_summary: dict[str, int | float] = {
            "department": 0,
            "employee": 0,
            "payout_batch": 0,
            "expense": 0,
            "expense_approval": 0,
        }

        with self.db.connect() as conn:
            with conn.cursor() as cur:
                # Read existing references
                cur.execute("SELECT category_id, name FROM category ORDER BY category_id")
                categories = list(cur.fetchall())
                cur.execute("SELECT vendor_id, name FROM vendor ORDER BY vendor_id")
                vendors = list(cur.fetchall())
                cur.execute("SELECT currency_id, name FROM currency ORDER BY currency_id")
                currencies = list(cur.fetchall())

                if not categories or not vendors or not currencies:
                    raise RuntimeError("Kategori, satıcı veya para birimi tablosu boş.")

                # 1. Departments (ensure target_departments with realistic 3-4 level hierarchy)
                cur.execute("SELECT department_id FROM department ORDER BY department_id")
                existing_depts = [int(r[0]) for r in cur.fetchall()]
                cur.execute("SELECT COALESCE(MAX(department_id), 0) FROM department")
                next_dept_id = int(cur.fetchone()[0]) + 1

                need_depts = max(0, opts.target_departments - len(existing_depts))
                if need_depts > 0:
                    report(8, f"{need_depts} yeni departman (hiyerarşik ağaç) oluşturuluyor...")
                    dept_rows = []
                    all_dept_ids = list(existing_depts)
                    for i in range(need_depts):
                        did = next_dept_id + i
                        if i < len(DEPARTMENT_TEMPLATES):
                            dname = f"{DEPARTMENT_TEMPLATES[i]} #{did}" if existing_depts else DEPARTMENT_TEMPLATES[i]
                        else:
                            dname = f"Birim {did}"
                        if not all_dept_ids:
                            parent_id = None
                        else:
                            # Keep tree realistic (depth 1..3) by picking from earlier departments
                            pool = all_dept_ids[: max(1, min(len(all_dept_ids), 10))]
                            parent_id = rng.choice(pool)
                        dept_rows.append((did, dname, None, parent_id))
                        all_dept_ids.append(did)
                    inserted_summary["department"] = self.db.copy_rows(
                        conn,
                        "department",
                        ("department_id", "name", "manager_id", "super_department_id"),
                        dept_rows,
                    )
                    existing_depts = all_dept_ids

                # 2. Employees (ensure target_employees with realistic Turkish names & role hierarchy)
                cur.execute("SELECT employee_id, department_id, role_id FROM employee ORDER BY employee_id")
                existing_emps = [(int(r[0]), int(r[1]), int(r[2])) for r in cur.fetchall()]
                cur.execute("SELECT LOWER(mail) FROM employee")
                used_mails = {r[0] for r in cur.fetchall()}
                cur.execute("SELECT COALESCE(MAX(employee_id), 100) FROM employee")
                next_emp_id = int(cur.fetchone()[0]) + 1

                need_emps = max(0, opts.target_employees - len(existing_emps))
                if need_emps > 0:
                    report(16, f"{need_emps} yeni çalışan (gerçekçi isim & rol dağılımı) oluşturuluyor...")
                    emp_rows = []
                    managers_by_dept: dict[int, list[int]] = {}
                    for eid, did, rid in existing_emps:
                        if rid >= 2:
                            managers_by_dept.setdefault(did, []).append(eid)

                    today = date.today()
                    for i in range(need_emps):
                        eid = next_emp_id + i
                        fn = rng.choice(FIRST_NAMES)
                        ln = rng.choice(LAST_NAMES)
                        did = existing_depts[i % len(existing_depts)]

                        # Role distribution: ~2% finance_admin, ~8% admin, ~15% manager, ~75% employee
                        roll = rng.random()
                        if roll < 0.02:
                            rid = 4
                        elif roll < 0.10:
                            rid = 3
                        elif roll < 0.25:
                            rid = 2
                        else:
                            rid = 1

                        super_pool = managers_by_dept.get(did) or [e[0] for e in existing_emps if e[2] >= 2]
                        super_id = rng.choice(super_pool) if (super_pool and rid < 4) else None

                        base_mail = f"{_slug(fn)}.{_slug(ln)}"
                        mail = f"{base_mail}.{eid}@sirket.com"
                        while mail in used_mails:
                            mail = f"{base_mail}.{eid}.{rng.randint(10, 99)}@sirket.com"
                        used_mails.add(mail)

                        start_dt = today - timedelta(days=rng.randint(90, 2100))
                        emp_rows.append((eid, fn, ln, did, super_id, rid, start_dt.isoformat(), mail, PLACEHOLDER_BCRYPT))
                        existing_emps.append((eid, did, rid))
                        if rid >= 2:
                            managers_by_dept.setdefault(did, []).append(eid)

                    inserted_summary["employee"] = self.db.copy_rows(
                        conn,
                        "employee",
                        (
                            "employee_id",
                            "first_name",
                            "last_name",
                            "department_id",
                            "super_id",
                            "role_id",
                            "start_date",
                            "mail",
                            "password_hash",
                        ),
                        emp_rows,
                    )

                    # Assign department.manager_id for departments that don't have one yet (respecting UNIQUE)
                    cur.execute("SELECT manager_id FROM department WHERE manager_id IS NOT NULL")
                    assigned_mgrs = {int(r[0]) for r in cur.fetchall()}
                    cur.execute("SELECT department_id FROM department WHERE manager_id IS NULL ORDER BY department_id")
                    unmanaged_depts = [int(r[0]) for r in cur.fetchall()]
                    mgr_candidates = [e[0] for e in existing_emps if e[2] >= 2 and e[0] not in assigned_mgrs]
                    for did in unmanaged_depts:
                        if not mgr_candidates:
                            break
                        chosen = mgr_candidates.pop(0)
                        cur.execute("UPDATE department SET manager_id = %s WHERE department_id = %s", (chosen, did))

                # 3. Payout batches (automatically created so PAID expenses have realistic monthly batches)
                cur.execute("SELECT batch_id FROM payout_batch WHERE status = 'COMPLETED' ORDER BY batch_id")
                completed_batches = [int(r[0]) for r in cur.fetchall()]
                cur.execute("SELECT COALESCE(MAX(batch_id), 0) FROM payout_batch")
                next_batch_id = int(cur.fetchone()[0]) + 1

                need_batches = max(0, opts.target_batches - len(completed_batches))
                if need_batches > 0:
                    report(24, f"{need_batches} toplu ödeme listesi (payout_batch) oluşturuluyor...")
                    now_dt = datetime.now(TZ_IST)
                    batch_rows = []
                    for i in range(need_batches):
                        bid = next_batch_id + i
                        pay_dt = now_dt - timedelta(days=30 * (need_batches - i))
                        desc = f"{pay_dt.year}-{pay_dt.month:02d} Dönemi Toplu Geri Ödeme #{bid}"
                        batch_rows.append((bid, desc, pay_dt.isoformat(), "COMPLETED"))
                        completed_batches.append(bid)
                    inserted_summary["payout_batch"] = self.db.copy_rows(
                        conn,
                        "payout_batch",
                        ("batch_id", "description", "payment_date", "status"),
                        batch_rows,
                    )

                # 4. Expenses + cascading ExpenseApprovals in streaming COPY chunks
                if opts.expense_count > 0:
                    cur.execute("SELECT COALESCE(MAX(expense_id), 0) FROM expense")
                    start_exp_id = int(cur.fetchone()[0]) + 1

                    # Precompute category/currency price ranges for speed
                    price_ranges: dict[tuple[int, int], tuple[int, int]] = {}
                    for cid, cname in categories:
                        for cur_id, cur_name in currencies:
                            price_ranges[(cid, cur_id)] = _price_range_for(cname, cur_name)

                    cat_ids = [c[0] for c in categories]
                    ven_ids = [v[0] for v in vendors]
                    cur_ids = [c[0] for c in currencies]
                    # Weight first currency (typically TRY) higher (~75%)
                    cur_weights = [0.75] + [0.25 / max(1, len(cur_ids) - 1)] * (len(cur_ids) - 1) if len(cur_ids) > 1 else [1.0]

                    reviewers = [e[0] for e in existing_emps if e[2] >= 2]
                    if not reviewers:
                        reviewers = [existing_emps[0][0]]

                    now_ts = datetime.now(TZ_IST)
                    span_seconds = max(86_400, opts.months_back * 30 * 86_400)

                    chunk = 25_000
                    total_exp = opts.expense_count
                    total_appr = 0

                    for offset in range(0, total_exp, chunk):
                        size = min(chunk, total_exp - offset)
                        pct = 28 + int(62 * (offset / total_exp))
                        report(pct, f"Harcama ve onay kayıtları toplu yükleniyor ({offset:,} / {total_exp:,})...")

                        exp_chunk = []
                        appr_chunk = []

                        for j in range(size):
                            exp_id = start_exp_id + offset + j
                            emp_id, dept_id, _ = existing_emps[rng.randrange(len(existing_emps))]
                            ven_id = ven_ids[rng.randrange(len(ven_ids))]
                            cat_id = cat_ids[rng.randrange(len(cat_ids))]
                            cur_id = rng.choices(cur_ids, weights=cur_weights, k=1)[0]

                            low, high = price_ranges[(cat_id, cur_id)]
                            # Round to realistic 50-kurus increments
                            price = (rng.randint(low, high) // 50) * 50

                            exp_dt = now_ts - timedelta(seconds=rng.randint(3600, span_seconds))

                            # Status distribution: 12% PENDING, 18% APPROVED, 10% REJECTED, 60% PAID
                            s_roll = rng.random()
                            if s_roll < 0.12:
                                status = "PENDING"
                            elif s_roll < 0.30:
                                status = "APPROVED"
                            elif s_roll < 0.40:
                                status = "REJECTED"
                            else:
                                status = "PAID"

                            exp_chunk.append((exp_id, emp_id, dept_id, ven_id, cat_id, cur_id, exp_dt.isoformat(), price, status))

                            if status != "PENDING":
                                rev_id = reviewers[rng.randrange(len(reviewers))]
                                if rev_id == emp_id and len(reviewers) > 1:
                                    rev_id = reviewers[(reviewers.index(rev_id) + 1) % len(reviewers)]
                                rev_dt = min(now_ts, exp_dt + timedelta(hours=rng.randint(1, 120)))
                                if status == "PAID":
                                    batch_id = completed_batches[rng.randrange(len(completed_batches))]
                                    note = APPROVED_NOTES[rng.randrange(len(APPROVED_NOTES))]
                                elif status == "APPROVED":
                                    batch_id = None
                                    note = APPROVED_NOTES[rng.randrange(len(APPROVED_NOTES))]
                                else:
                                    batch_id = None
                                    note = REJECTED_NOTES[rng.randrange(len(REJECTED_NOTES))]
                                appr_chunk.append((exp_id, rev_id, rev_dt.isoformat(), batch_id, note))

                        self.db.copy_rows(
                            conn,
                            "expense",
                            (
                                "expense_id",
                                "employee_id",
                                "department_id",
                                "vendor_id",
                                "category_id",
                                "currency_id",
                                "date",
                                "price",
                                "status",
                            ),
                            exp_chunk,
                            chunk_size=chunk,
                        )
                        if appr_chunk:
                            total_appr += self.db.copy_rows(
                                conn,
                                "expense_approval",
                                ("expense_id", "reviewed_by", "reviewed_at", "batch_id", "note"),
                                appr_chunk,
                                chunk_size=chunk,
                            )

                    inserted_summary["expense"] = total_exp
                    inserted_summary["expense_approval"] = total_appr

                report(93, "IDENTITY sekansları hizalanıyor...")
                self.db.sync_sequences(conn)
                conn.commit()

                if opts.run_analyze:
                    report(96, "PostgreSQL ANALYZE çalıştırılıyor (istatistik güncelleme)...")
                    cur.execute("ANALYZE")
                    conn.commit()

        inserted_summary["elapsed_sec"] = round(time.perf_counter() - t0, 2)
        report(100, f"Tamamlandı! ({inserted_summary['elapsed_sec']} sn)")
        return inserted_summary
