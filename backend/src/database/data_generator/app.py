"""Tkinter GUI application for reference data management and high-speed bulk synthetic data generation."""

from __future__ import annotations

import threading
import tkinter as tk
from tkinter import messagebox, ttk

from db import DatabaseClient, DbConfig
from generator import GenerationOptions, SyntheticDataGenerator


class DataGeneratorApp(tk.Tk):
    def __init__(self) -> None:
        super().__init__()
        self.title("Harcama Yönetimi — Sentetik Veri Üretici (PostgreSQL COPY)")
        self.geometry("820x640")
        self.minsize(760, 580)

        self._busy = False
        self._build_ui()

    def _current_client(self) -> DatabaseClient:
        cfg = DbConfig(
            host=self.var_host.get().strip() or "localhost",
            port=int(self.var_port.get().strip() or "5432"),
            dbname=self.var_db.get().strip() or "expense_db",
            user=self.var_user.get().strip() or "postgres",
            password=self.var_pass.get(),
            schema=self.var_schema.get().strip() or "expense_management",
        )
        return DatabaseClient(cfg)

    def _build_ui(self) -> None:
        pad = {"padx": 10, "pady": 6}

        # --- Connection bar ---
        conn_frame = ttk.LabelFrame(self, text="PostgreSQL Bağlantı Ayarları")
        conn_frame.pack(fill="x", **pad)

        self.var_host = tk.StringVar(value="localhost")
        self.var_port = tk.StringVar(value="5432")
        self.var_db = tk.StringVar(value="expense_db")
        self.var_user = tk.StringVar(value="postgres")
        self.var_pass = tk.StringVar(value="231101010")
        self.var_schema = tk.StringVar(value="expense_management")

        fields = [
            ("Host:", self.var_host, 12, False),
            ("Port:", self.var_port, 6, False),
            ("DB:", self.var_db, 12, False),
            ("Kullanıcı:", self.var_user, 10, False),
            ("Şifre:", self.var_pass, 12, True),
            ("Şema:", self.var_schema, 16, False),
        ]
        for idx, (lbl, var, width, is_pw) in enumerate(fields):
            ttk.Label(conn_frame, text=lbl).grid(row=0, column=idx * 2, padx=(6, 2), pady=6, sticky="e")
            ent = ttk.Entry(conn_frame, textvariable=var, width=width, show="*" if is_pw else "")
            ent.grid(row=0, column=idx * 2 + 1, padx=(0, 6), pady=6, sticky="w")

        self.btn_test = ttk.Button(conn_frame, text="Bağlantıyı Test Et / Yenile", command=self._refresh_all)
        self.btn_test.grid(row=1, column=0, columnspan=12, padx=6, pady=(0, 6), sticky="w")

        # --- Tabs ---
        self.notebook = ttk.Notebook(self)
        self.notebook.pack(fill="both", expand=True, **pad)

        self._build_generate_tab()
        self._build_reference_tab()

    def _build_generate_tab(self) -> None:
        tab = ttk.Frame(self.notebook)
        self.notebook.add(tab, text="1. Sentetik Veri Üret (Bulk COPY)")

        # Options
        opt_frame = ttk.LabelFrame(tab, text="Üretim Seçenekleri (İlişkili Tablolar Otomatik Doldurulur)")
        opt_frame.pack(fill="x", padx=10, pady=8)

        self.var_expenses = tk.StringVar(value="300000")
        self.var_depts = tk.StringVar(value="25")
        self.var_emps = tk.StringVar(value="400")
        self.var_batches = tk.StringVar(value="24")
        self.var_months = tk.StringVar(value="24")
        self.var_seed = tk.StringVar(value="42")
        self.var_analyze = tk.BooleanVar(value=True)

        rows = [
            ("Üretilecek Harcama (expense) Sayısı:", self.var_expenses, "Örn. 300000 (onay kayıtları otomatik üretilir)"),
            ("Hedef Departman Sayısı:", self.var_depts, "Eksikse hiyerarşik ağaç olarak tamamlanır"),
            ("Hedef Çalışan Sayısı:", self.var_emps, "Gerçekçi Türkçe isimler, benzersiz e-posta, roller 1–4"),
            ("Hedef Toplu Ödeme (payout_batch) Sayısı:", self.var_batches, "PAID harcamalar otomatik olarak gruplanır"),
            ("Tarih Aralığı (Son Kaç Ay):", self.var_months, "Harcama tarihleri bu döneme gerçekçi yayılır"),
            ("Rastgelelik Tohumu (Seed):", self.var_seed, "Aynı seed ile tekrarlanabilir veri seti"),
        ]
        for r_idx, (label, var, hint) in enumerate(rows):
            ttk.Label(opt_frame, text=label).grid(row=r_idx, column=0, padx=8, pady=4, sticky="e")
            ttk.Entry(opt_frame, textvariable=var, width=14).grid(row=r_idx, column=1, padx=4, pady=4, sticky="w")
            ttk.Label(opt_frame, text=hint, foreground="#4B5563").grid(row=r_idx, column=2, padx=8, pady=4, sticky="w")

        ttk.Checkbutton(
            opt_frame,
            text="Yükleme sonunda PostgreSQL ANALYZE çalıştır (önerilir)",
            variable=self.var_analyze,
        ).grid(row=len(rows), column=0, columnspan=3, padx=8, pady=6, sticky="w")

        # Action + Progress
        act_frame = ttk.Frame(tab)
        act_frame.pack(fill="x", padx=10, pady=4)

        self.btn_generate = ttk.Button(
            act_frame, text="Sentetik Veri Üret ve Yükle", command=self._start_generation
        )
        self.btn_generate.pack(side="left", padx=(0, 10))

        self.progress = ttk.Progressbar(act_frame, orient="horizontal", mode="determinate", maximum=100)
        self.progress.pack(side="left", fill="x", expand=True)

        self.var_status = tk.StringVar(value="Hazır. Önce 'Bağlantıyı Test Et' ile tabloları kontrol edebilirsin.")
        ttk.Label(tab, textvariable=self.var_status).pack(fill="x", padx=12, pady=(2, 6))

        # Live table counts
        cnt_frame = ttk.LabelFrame(tab, text="Mevcut Tablo Satır Sayıları")
        cnt_frame.pack(fill="both", expand=True, padx=10, pady=(2, 10))

        self.tree_counts = ttk.Treeview(cnt_frame, columns=("table", "rows"), show="headings", height=9)
        self.tree_counts.heading("table", text="Tablo Adı")
        self.tree_counts.heading("rows", text="Satır Sayısı")
        self.tree_counts.column("table", width=260, anchor="w")
        self.tree_counts.column("rows", width=160, anchor="e")
        self.tree_counts.pack(fill="both", expand=True, padx=6, pady=6)

    def _build_reference_tab(self) -> None:
        tab = ttk.Frame(self.notebook)
        self.notebook.add(tab, text="2. Referans Verileri Yönet (Kategori / Satıcı / Para Birimi)")

        top = ttk.Frame(tab)
        top.pack(fill="x", padx=10, pady=8)
        ttk.Button(
            top,
            text="Varsayılan Referans Verileri Doldur (Boş Tablolar İçin)",
            command=self._seed_defaults,
        ).pack(side="left")
        ttk.Button(top, text="Listeleri Yenile", command=self._refresh_references).pack(side="left", padx=8)

        grid = ttk.Frame(tab)
        grid.pack(fill="both", expand=True, padx=10, pady=4)
        grid.columnconfigure(0, weight=1)
        grid.columnconfigure(1, weight=1)
        grid.columnconfigure(2, weight=1)
        grid.rowconfigure(0, weight=1)

        # Category panel
        f_cat = ttk.LabelFrame(grid, text="Kategoriler (category)")
        f_cat.grid(row=0, column=0, sticky="nsew", padx=4, pady=4)
        self.lb_cat = tk.Listbox(f_cat, height=14)
        self.lb_cat.pack(fill="both", expand=True, padx=6, pady=6)
        self.var_new_cat = tk.StringVar()
        ttk.Entry(f_cat, textvariable=self.var_new_cat).pack(fill="x", padx=6, pady=(0, 4))
        ttk.Button(f_cat, text="Kategori Ekle", command=self._add_category).pack(fill="x", padx=6, pady=(0, 6))

        # Vendor panel
        f_ven = ttk.LabelFrame(grid, text="Satıcılar (vendor)")
        f_ven.grid(row=0, column=1, sticky="nsew", padx=4, pady=4)
        self.lb_ven = tk.Listbox(f_ven, height=14)
        self.lb_ven.pack(fill="both", expand=True, padx=6, pady=6)
        self.var_new_ven = tk.StringVar()
        ttk.Entry(f_ven, textvariable=self.var_new_ven).pack(fill="x", padx=6, pady=(0, 4))
        ttk.Button(f_ven, text="Satıcı Ekle", command=self._add_vendor).pack(fill="x", padx=6, pady=(0, 6))

        # Currency panel
        f_cur = ttk.LabelFrame(grid, text="Para Birimleri (currency)")
        f_cur.grid(row=0, column=2, sticky="nsew", padx=4, pady=4)
        self.lb_cur = tk.Listbox(f_cur, height=11)
        self.lb_cur.pack(fill="both", expand=True, padx=6, pady=6)
        self.var_new_cur = tk.StringVar()
        self.var_new_dec = tk.StringVar()
        ttk.Label(f_cur, text="Ad (örn. İngiliz Sterlini):").pack(anchor="w", padx=6)
        ttk.Entry(f_cur, textvariable=self.var_new_cur).pack(fill="x", padx=6, pady=(0, 4))
        ttk.Label(f_cur, text="Alt Birim (örn. Peni):").pack(anchor="w", padx=6)
        ttk.Entry(f_cur, textvariable=self.var_new_dec).pack(fill="x", padx=6, pady=(0, 4))
        ttk.Button(f_cur, text="Para Birimi Ekle", command=self._add_currency).pack(fill="x", padx=6, pady=(0, 6))

    # --- Actions ---
    def _refresh_all(self) -> None:
        try:
            client = self._current_client()
            counts = client.test_connection()
            self._populate_counts(counts)
            self._refresh_references()
            self.var_status.set("Bağlantı başarılı. Tablo satır sayıları güncellendi.")
        except Exception as exc:
            messagebox.showerror("Bağlantı Hatası", str(exc))

    def _populate_counts(self, counts: dict[str, int]) -> None:
        for item in self.tree_counts.get_children():
            self.tree_counts.delete(item)
        for tbl, cnt in counts.items():
            self.tree_counts.insert("", "end", values=(tbl, f"{cnt:,}"))

    def _refresh_references(self) -> None:
        try:
            client = self._current_client()
            self.lb_cat.delete(0, tk.END)
            for cid, name in client.list_categories():
                self.lb_cat.insert(tk.END, f"{cid}: {name}")

            self.lb_ven.delete(0, tk.END)
            for vid, name in client.list_vendors():
                self.lb_ven.insert(tk.END, f"{vid}: {name}")

            self.lb_cur.delete(0, tk.END)
            for cid, name, dec in client.list_currencies():
                self.lb_cur.insert(tk.END, f"{cid}: {name} ({dec})")
        except Exception as exc:
            messagebox.showerror("Hata", str(exc))

    def _seed_defaults(self) -> None:
        try:
            client = self._current_client()
            added = client.ensure_default_references()
            self._refresh_all()
            messagebox.showinfo(
                "Referans Verileri",
                f"Eklenen kayıtlar:\nRol: {added['role']}, Kategori: {added['category']}, "
                f"Satıcı: {added['vendor']}, Para Birimi: {added['currency']}",
            )
        except Exception as exc:
            messagebox.showerror("Hata", str(exc))

    def _add_category(self) -> None:
        name = self.var_new_cat.get().strip()
        if not name:
            return
        try:
            self._current_client().add_category(name)
            self.var_new_cat.set("")
            self._refresh_all()
        except Exception as exc:
            messagebox.showerror("Kategori Eklenemedi", str(exc))

    def _add_vendor(self) -> None:
        name = self.var_new_ven.get().strip()
        if not name:
            return
        try:
            self._current_client().add_vendor(name)
            self.var_new_ven.set("")
            self._refresh_all()
        except Exception as exc:
            messagebox.showerror("Satıcı Eklenemedi", str(exc))

    def _add_currency(self) -> None:
        name = self.var_new_cur.get().strip()
        dec = self.var_new_dec.get().strip()
        if not name or not dec:
            messagebox.showwarning("Eksik Bilgi", "Para birimi adı ve alt birimi zorunludur.")
            return
        try:
            self._current_client().add_currency(name, dec)
            self.var_new_cur.set("")
            self.var_new_dec.set("")
            self._refresh_all()
        except Exception as exc:
            messagebox.showerror("Para Birimi Eklenemedi", str(exc))

    def _start_generation(self) -> None:
        if self._busy:
            return
        try:
            opts = GenerationOptions(
                expense_count=int(self.var_expenses.get().strip()),
                target_departments=int(self.var_depts.get().strip()),
                target_employees=int(self.var_emps.get().strip()),
                target_batches=int(self.var_batches.get().strip()),
                months_back=int(self.var_months.get().strip()),
                seed=int(self.var_seed.get().strip()),
                run_analyze=bool(self.var_analyze.get()),
            )
            if opts.expense_count < 0 or opts.target_departments < 1 or opts.target_employees < 2:
                raise ValueError("Departman >= 1, çalışan >= 2 ve harcama >= 0 olmalıdır.")
            client = self._current_client()
        except Exception as exc:
            messagebox.showerror("Geçersiz Parametre", str(exc))
            return

        self._busy = True
        self.btn_generate.config(state="disabled")
        self.btn_test.config(state="disabled")
        self.progress["value"] = 0

        def worker() -> None:
            try:
                gen = SyntheticDataGenerator(client)
                summary = gen.generate(
                    opts,
                    progress_cb=lambda pct, msg: self.after(0, self._update_progress, pct, msg),
                )
                counts = client.test_connection()
                self.after(0, self._on_generation_done, summary, counts, None)
            except Exception as exc:
                self.after(0, self._on_generation_done, None, None, exc)

        threading.Thread(target=worker, daemon=True).start()

    def _update_progress(self, pct: int, msg: str) -> None:
        self.progress["value"] = pct
        self.var_status.set(msg)

    def _on_generation_done(self, summary, counts, error) -> None:
        self._busy = False
        self.btn_generate.config(state="normal")
        self.btn_test.config(state="normal")
        if error is not None:
            self.var_status.set(f"Hata: {error}")
            messagebox.showerror("Üretim Hatası", str(error))
            return
        if counts is not None:
            self._populate_counts(counts)
        messagebox.showinfo(
            "Sentetik Veri Yüklendi",
            f"İşlem {summary['elapsed_sec']} saniyede tamamlandı.\n\n"
            f"Eklenen Departman: {summary['department']:,}\n"
            f"Eklenen Çalışan: {summary['employee']:,}\n"
            f"Eklenen Ödeme Grubu: {summary['payout_batch']:,}\n"
            f"Eklenen Harcama: {summary['expense']:,}\n"
            f"Eklenen Onay Kaydı: {summary['expense_approval']:,}",
        )


if __name__ == "__main__":
    app = DataGeneratorApp()
    app.mainloop()
