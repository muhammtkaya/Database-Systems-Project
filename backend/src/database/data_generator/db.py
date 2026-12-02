"""PostgreSQL connection, metadata inspection, reference CRUD and ultra-fast COPY bulk loader."""

from __future__ import annotations

import io
from dataclasses import dataclass
from typing import Iterable, Sequence

import psycopg2
from psycopg2 import sql


@dataclass
class DbConfig:
    host: str = "localhost"
    port: int = 5432
    dbname: str = "expense_db"
    user: str = "postgres"
    password: str = "231101010"
    schema: str = "expense_management"


class DatabaseClient:
    """Thin wrapper around psycopg2 with schema-qualified queries and COPY FROM STDIN bulk insert."""

    TABLES = (
        "role",
        "department",
        "employee",
        "category",
        "vendor",
        "currency",
        "payout_batch",
        "expense",
        "expense_approval",
    )

    def __init__(self, cfg: DbConfig):
        self.cfg = cfg

    def connect(self):
        conn = psycopg2.connect(
            host=self.cfg.host,
            port=self.cfg.port,
            dbname=self.cfg.dbname,
            user=self.cfg.user,
            password=self.cfg.password,
            connect_timeout=5,
        )
        with conn.cursor() as cur:
            cur.execute(sql.SQL("SET search_path TO {}").format(sql.Identifier(self.cfg.schema)))
        conn.commit()
        return conn

    def test_connection(self) -> dict[str, int]:
        with self.connect() as conn:
            return self.get_table_counts(conn)

    def get_table_counts(self, conn) -> dict[str, int]:
        counts: dict[str, int] = {}
        with conn.cursor() as cur:
            for tbl in self.TABLES:
                cur.execute(
                    sql.SQL("SELECT COUNT(*) FROM {}.{}").format(
                        sql.Identifier(self.cfg.schema), sql.Identifier(tbl)
                    )
                )
                counts[tbl] = int(cur.fetchone()[0])
        return counts

    # --- Reference table helpers ---
    def list_categories(self) -> list[tuple[int, str]]:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("SELECT category_id, name FROM category ORDER BY category_id")
            return list(cur.fetchall())

    def add_category(self, name: str) -> int:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("INSERT INTO category (name) VALUES (%s) RETURNING category_id", (name.strip(),))
            new_id = int(cur.fetchone()[0])
            conn.commit()
            return new_id

    def list_vendors(self) -> list[tuple[int, str]]:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("SELECT vendor_id, name FROM vendor ORDER BY vendor_id")
            return list(cur.fetchall())

    def add_vendor(self, name: str) -> int:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("INSERT INTO vendor (name) VALUES (%s) RETURNING vendor_id", (name.strip(),))
            new_id = int(cur.fetchone()[0])
            conn.commit()
            return new_id

    def list_currencies(self) -> list[tuple[int, str, str]]:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("SELECT currency_id, name, decimal_name FROM currency ORDER BY currency_id")
            return list(cur.fetchall())

    def add_currency(self, name: str, decimal_name: str) -> int:
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute(
                "INSERT INTO currency (name, decimal_name) VALUES (%s, %s) RETURNING currency_id",
                (name.strip(), decimal_name.strip()),
            )
            new_id = int(cur.fetchone()[0])
            conn.commit()
            return new_id

    def ensure_default_references(self) -> dict[str, int]:
        """Inserts sensible Turkish defaults if role/category/vendor/currency tables are empty."""
        added = {"role": 0, "category": 0, "vendor": 0, "currency": 0}
        default_roles = [
            (1, "employee", "Sadece kendi harcamalarını ekleyebilir ve görüntüleyebilir."),
            (2, "manager", "Kendi departmanındaki ve alt departmanlarındaki harcamaları görüntüleyip onaylayabilir."),
            (3, "admin", "Yönetici izinlerine ek olarak departmanına yeni çalışan ekleyebilir."),
            (4, "finance_admin", "Tüm departmanları görüntüleyebilir, onaylayabilir, çalışan ve kategori ekleyebilir."),
        ]
        default_categories = [
            "Yiyecek & İçecek",
            "Ulaşım",
            "Konaklama",
            "Yazılım & Lisans",
            "Donanım",
            "Eğitim",
            "Ofis Giderleri",
            "Pazarlama",
        ]
        default_currencies = [
            ("Türk Lirası", "Kuruş"),
            ("Amerikan Doları", "Sent"),
            ("Euro", "Sent"),
        ]
        default_vendors = [
            "AWS Cloud Services",
            "Türk Hava Yolları",
            "Ofis Kırtasiye A.Ş.",
            "Google Ads",
            "Microsoft Azure",
            "Pegasus Hava Yolları",
            "Hilton Otelleri",
            "Meta Business",
            "LinkedIn Talent Solutions",
            "Turkcell Kurumsal",
            "Hepsiburada Kurumsal",
            "Trendyol Kurumsal",
            "Yurtiçi Kargo",
            "Aras Kargo",
            "Shell Filo Yönetimi",
            "Opet Kurumsal",
            "Sodexo Yemek Kartı",
            "Multinet Up",
            "Atlassian Software",
            "Zoom Video Communications",
        ]
        with self.connect() as conn, conn.cursor() as cur:
            cur.execute("SELECT COUNT(*) FROM role")
            if cur.fetchone()[0] == 0:
                for rid, rname, rdesc in default_roles:
                    cur.execute(
                        "INSERT INTO role (role_id, name, description) VALUES (%s, %s, %s) ON CONFLICT DO NOTHING",
                        (rid, rname, rdesc),
                    )
                    added["role"] += cur.rowcount

            cur.execute("SELECT COUNT(*) FROM category")
            if cur.fetchone()[0] == 0:
                for cname in default_categories:
                    cur.execute("INSERT INTO category (name) VALUES (%s) ON CONFLICT DO NOTHING", (cname,))
                    added["category"] += cur.rowcount

            cur.execute("SELECT COUNT(*) FROM currency")
            if cur.fetchone()[0] == 0:
                for name, dec in default_currencies:
                    cur.execute("INSERT INTO currency (name, decimal_name) VALUES (%s, %s)", (name, dec))
                    added["currency"] += cur.rowcount

            cur.execute("SELECT COUNT(*) FROM vendor")
            if cur.fetchone()[0] == 0:
                for vname in default_vendors:
                    cur.execute("INSERT INTO vendor (name) VALUES (%s) ON CONFLICT DO NOTHING", (vname,))
                    added["vendor"] += cur.rowcount

            self.sync_sequences(conn)
            conn.commit()
        return added

    # --- Fast Bulk COPY helper ---
    @staticmethod
    def _escape_copy_value(val) -> str:
        if val is None:
            return r"\N"
        s = str(val)
        return (
            s.replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
        )

    def copy_rows(
        self,
        conn,
        table: str,
        columns: Sequence[str],
        rows: Iterable[Sequence],
        chunk_size: int = 25_000,
    ) -> int:
        """Streams rows into PostgreSQL using COPY ... FROM STDIN in memory-bounded chunks."""
        col_list = ", ".join(columns)
        copy_sql = f"COPY {self.cfg.schema}.{table} ({col_list}) FROM STDIN"
        total = 0
        buf = io.StringIO()
        in_chunk = 0

        with conn.cursor() as cur:
            for row in rows:
                buf.write("\t".join(self._escape_copy_value(v) for v in row))
                buf.write("\n")
                in_chunk += 1
                total += 1
                if in_chunk >= chunk_size:
                    buf.seek(0)
                    cur.copy_expert(copy_sql, buf)
                    buf = io.StringIO()
                    in_chunk = 0
            if in_chunk > 0:
                buf.seek(0)
                cur.copy_expert(copy_sql, buf)
        return total

    def sync_sequences(self, conn) -> None:
        """Aligns all GENERATED BY DEFAULT AS IDENTITY sequences with current MAX(id)."""
        seq_targets = [
            ("department", "department_id"),
            ("employee", "employee_id"),
            ("category", "category_id"),
            ("currency", "currency_id"),
            ("vendor", "vendor_id"),
            ("payout_batch", "batch_id"),
            ("expense", "expense_id"),
        ]
        with conn.cursor() as cur:
            for tbl, col in seq_targets:
                cur.execute(
                    f"SELECT setval(pg_get_serial_sequence('{self.cfg.schema}.{tbl}', '{col}'), "
                    f"COALESCE((SELECT MAX({col}) FROM {self.cfg.schema}.{tbl}), 1))"
                )
