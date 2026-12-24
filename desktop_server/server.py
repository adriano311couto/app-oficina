#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AutoGest Desktop Server (.exe ready) — Pure Python 3 stdlib + SQLite WAL
Zero external dependencies required to run; compile to AutoGestServer.exe via build_exe.bat.
"""
import hashlib
import hmac
import json
import math
import os
import secrets
import socket
import sqlite3
import sys
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

APP_NAME = "AutoGest"
APP_VERSION = "1.0.0"
DEFAULT_PORT = int(os.environ.get("AUTOGEST_PORT", "8080"))
SESSION_TTL_SECONDS = 8 * 3600
MAX_BODY_BYTES = 2 * 1024 * 1024  # 2 MB sync payload cap
ALLOWED_TABLES = frozenset({"customers", "vehicles", "parts", "service_orders", "financial_transactions"})


def _safe_int(val, default: int = 0) -> int:
    try:
        if val is None or isinstance(val, bool):
            return default
        return int(val)
    except (TypeError, ValueError):
        return default


def _safe_float(val, default: float = 0.0) -> float:
    try:
        if val is None or isinstance(val, bool):
            return default
        num = float(val)
        return num if math.isfinite(num) else default
    except (TypeError, ValueError):
        return default

def get_base_dir() -> str:
    if getattr(sys, "frozen", False):
        return os.path.dirname(os.path.abspath(sys.executable))
    return os.path.dirname(os.path.abspath(__file__))

BASE_DIR = get_base_dir()
DB_PATH = os.path.join(BASE_DIR, "autogest_producao.db")

DB_LOCK = threading.RLock()
SESSION_LOCK = threading.Lock()
SESSIONS = {}  # token -> dict(user_id, username, full_name, role, workshop_id, last_seen)
FAIL_LOCK = threading.Lock()
LOGIN_FAILS = {}  # ip -> (count, blocked_until)


def hash_password(password: str, salt_hex: str | None = None) -> tuple[str, str]:
    salt = salt_hex or secrets.token_hex(16)
    dk = hashlib.scrypt(
        password.encode("utf-8"),
        salt=bytes.fromhex(salt),
        n=16384,
        r=8,
        p=1,
        dklen=32,
    )
    return salt, dk.hex()


def verify_password(password: str, salt_hex: str, expected_hex: str) -> bool:
    if not salt_hex or not expected_hex:
        return False
    _, got = hash_password(password, salt_hex)
    return hmac.compare_digest(got, expected_hex)


def get_conn() -> sqlite3.Connection:
    conn = sqlite3.connect(DB_PATH, timeout=15.0, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA journal_mode=WAL;")
    conn.execute("PRAGMA foreign_keys=ON;")
    return conn


def init_db() -> None:
    with DB_LOCK:
        conn = get_conn()
        try:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS workshops (
                    id INTEGER PRIMARY KEY,
                    trade_name TEXT NOT NULL,
                    cnpj TEXT DEFAULT '',
                    phone TEXT DEFAULT '',
                    email TEXT DEFAULT '',
                    plan TEXT DEFAULT 'Profissional',
                    subscription_status TEXT DEFAULT 'ATIVO',
                    subscription_due_date INTEGER DEFAULT 0,
                    active INTEGER DEFAULT 1,
                    updated_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    workshop_id INTEGER,
                    full_name TEXT NOT NULL,
                    username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                    email TEXT DEFAULT '' COLLATE NOCASE,
                    phone TEXT DEFAULT '',
                    role TEXT NOT NULL DEFAULT 'ATENDENTE',
                    password_salt TEXT NOT NULL,
                    password_hash TEXT NOT NULL,
                    active INTEGER DEFAULT 1,
                    created_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS customers (
                    id INTEGER PRIMARY KEY,
                    workshop_id INTEGER NOT NULL,
                    is_company INTEGER DEFAULT 0,
                    name TEXT NOT NULL,
                    document TEXT DEFAULT '',
                    phone TEXT NOT NULL,
                    email TEXT DEFAULT '',
                    address TEXT DEFAULT '',
                    notes TEXT DEFAULT '',
                    updated_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS vehicles (
                    id INTEGER PRIMARY KEY,
                    workshop_id INTEGER NOT NULL,
                    customer_id INTEGER NOT NULL,
                    plate TEXT NOT NULL,
                    brand TEXT NOT NULL,
                    model TEXT NOT NULL,
                    year TEXT DEFAULT '',
                    color TEXT DEFAULT '',
                    fuel_type TEXT DEFAULT '',
                    current_km INTEGER DEFAULT 0,
                    chassis TEXT DEFAULT '',
                    renavam TEXT DEFAULT '',
                    updated_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS parts (
                    id INTEGER PRIMARY KEY,
                    workshop_id INTEGER NOT NULL,
                    sku TEXT DEFAULT '',
                    name TEXT NOT NULL,
                    category TEXT DEFAULT '',
                    brand_application TEXT DEFAULT '',
                    unit TEXT DEFAULT 'UN',
                    cost_price REAL DEFAULT 0,
                    sale_price REAL DEFAULT 0,
                    current_stock REAL DEFAULT 0,
                    min_stock REAL DEFAULT 0,
                    updated_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS service_orders (
                    id INTEGER PRIMARY KEY,
                    workshop_id INTEGER NOT NULL,
                    order_number INTEGER NOT NULL,
                    customer_id INTEGER,
                    vehicle_id INTEGER,
                    status TEXT NOT NULL,
                    entry_km INTEGER DEFAULT 0,
                    entry_date INTEGER DEFAULT 0,
                    customer_complaint TEXT DEFAULT '',
                    technical_diagnosis TEXT DEFAULT '',
                    general_discount REAL DEFAULT 0,
                    notes TEXT DEFAULT '',
                    total REAL DEFAULT 0,
                    updated_at INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS financial_transactions (
                    id INTEGER PRIMARY KEY,
                    workshop_id INTEGER NOT NULL,
                    description TEXT NOT NULL,
                    category TEXT DEFAULT '',
                    type TEXT NOT NULL,
                    status TEXT NOT NULL,
                    amount REAL DEFAULT 0,
                    due_date INTEGER DEFAULT 0,
                    timestamp INTEGER DEFAULT 0
                );

                CREATE TABLE IF NOT EXISTS audit_logs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    workshop_id INTEGER,
                    actor_name TEXT DEFAULT '',
                    action TEXT NOT NULL,
                    target TEXT DEFAULT '',
                    details TEXT DEFAULT '',
                    timestamp INTEGER NOT NULL
                );
                """
            )
            conn.commit()
        finally:
            conn.close()


def has_super_admin() -> bool:
    with DB_LOCK:
        conn = get_conn()
        try:
            row = conn.execute(
                "SELECT COUNT(*) AS c FROM users WHERE role = 'SUPER_ADMIN' AND active = 1"
            ).fetchone()
            return bool(row and row["c"] > 0)
        finally:
            conn.close()


def log_audit(conn: sqlite3.Connection, workshop_id, actor_name: str, action: str, target: str, details: str):
    conn.execute(
        "INSERT INTO audit_logs (workshop_id, actor_name, action, target, details, timestamp) VALUES (?, ?, ?, ?, ?, ?)",
        (workshop_id, actor_name, action, target, details, int(time.time() * 1000)),
    )


def resolve_local_ip() -> str:
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("8.8.8.8", 80))
            return s.getsockname()[0]
    except Exception:
        try:
            return socket.gethostbyname(socket.gethostname())
        except Exception:
            return "127.0.0.1"


def build_web_html() -> bytes:
    html = """<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>AutoGest Server — Desktop</title>
<style>
:root{--bg:#0f172a;--bg2:#1e293b;--card:#111827;--line:#334155;--text:#f8fafc;--muted:#94a3b8;--accent:#f97316;--ok:#10b981;--warn:#f59e0b;--crit:#ef4444;--info:#3b82f6}
*{box-sizing:border-box;margin:0;padding:0;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif}
body{background:var(--bg);color:var(--text);min-height:100vh;display:flex;flex-direction:column}
.hidden{display:none!important}
.center{flex:1;display:flex;align-items:center;justify-content:center;padding:24px}
.card{width:100%;max-width:440px;background:var(--card);border:1px solid var(--line);border-radius:18px;padding:26px}
.brand{display:flex;align-items:center;gap:12px;margin-bottom:18px}
.badge{width:44px;height:44px;border-radius:12px;background:var(--accent);display:flex;align-items:center;justify-content:center;font-weight:900;font-size:18px;color:#fff}
.field{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.field label{font-size:12px;color:var(--muted);font-weight:700}
.field input{background:var(--bg2);border:1px solid var(--line);border-radius:10px;padding:10px 12px;color:var(--text);font-size:14px}
.btn{cursor:pointer;border:none;border-radius:10px;padding:11px 16px;font-weight:700;font-size:14px}
.btn-p{background:var(--accent);color:#fff;width:100%}
.btn-g{background:var(--bg2);color:var(--text);border:1px solid var(--line)}
.alert{padding:10px;border-radius:10px;font-size:13px;margin-bottom:12px;background:rgba(239,68,68,.15);border:1px solid rgba(239,68,68,.4);color:#fca5a5}
.ok{background:rgba(16,185,129,.15);border-color:rgba(16,185,129,.4);color:#6ee7b7}
.shell{display:flex;min-height:100vh}
.side{width:240px;background:var(--card);border-right:1px solid var(--line);padding:16px;display:flex;flex-direction:column;gap:6px}
.nav{cursor:pointer;background:transparent;border:none;color:var(--muted);text-align:left;padding:10px 12px;border-radius:10px;font-weight:700;font-size:14px}
.nav.active,.nav:hover{background:rgba(249,115,22,.16);color:var(--accent)}
.main{flex:1;padding:22px;overflow:auto}
.kpis{display:grid;grid-template-columns:repeat(auto-fit,minmax(165px,1fr));gap:12px;margin:16px 0}
.kpi{background:var(--card);border:1px solid var(--line);border-radius:14px;padding:14px}
.kpi small{color:var(--muted);font-weight:600}.kpi h2{margin-top:4px;font-size:22px}
.panel{background:var(--card);border:1px solid var(--line);border-radius:14px;overflow-x:auto;margin-top:12px}
table{width:100%;border-collapse:collapse;font-size:13px}
th,td{padding:10px 12px;border-bottom:1px solid var(--line);text-align:left;white-space:nowrap}
th{color:var(--muted);font-size:11px;text-transform:uppercase}
.pill{padding:2px 8px;border-radius:99px;font-size:11px;font-weight:800;background:rgba(59,130,246,.18);color:var(--info)}
.pill-ok{background:rgba(16,185,129,.18);color:var(--ok)}
.pill-crit{background:rgba(239,68,68,.18);color:var(--crit)}
.note{font-size:12px;color:var(--muted);margin-top:12px;line-height:1.4}
</style>
</head>
<body>
<div id="setupView" class="center hidden">
  <div class="card">
    <div class="brand"><div class="badge">AG</div><div><strong>AutoGest Server</strong><div style="font-size:12px;color:var(--muted)">Configuração Inicial do Servidor Local</div></div></div>
    <div id="setupErr" class="alert hidden"></div>
    <p style="font-size:13px;color:var(--muted);margin-bottom:14px">Crie a conta principal de <strong>Administrador</strong> para proteger o banco de dados SQLite deste computador.</p>
    <form id="setupForm">
      <div class="field"><label>Nome Completo</label><input id="suName" required></div>
      <div class="field"><label>Login ou E-mail</label><input id="suUser" required></div>
      <div class="field"><label>Senha (mín. 6 caracteres)</label><input id="suPass" type="password" minlength="6" required></div>
      <button class="btn btn-p" type="submit">Criar Administrador e Iniciar</button>
    </form>
  </div>
</div>

<div id="loginView" class="center hidden">
  <div class="card">
    <div class="brand"><div class="badge">AG</div><div><strong>AutoGest Server Desktop</strong><div style="font-size:12px;color:var(--muted)">Banco SQLite Local (autogest_producao.db)</div></div></div>
    <div id="loginErr" class="alert hidden"></div>
    <form id="loginForm">
      <div class="field"><label>Usuário ou E-mail</label><input id="lu" required></div>
      <div class="field"><label>Senha</label><input id="lp" type="password" required></div>
      <button class="btn btn-p" type="submit">Entrar no Servidor</button>
    </form>
    <div class="note" id="serverInfoNote"></div>
  </div>
</div>

<div id="appView" class="shell hidden">
  <aside class="side">
    <div class="brand" style="margin-bottom:8px"><div class="badge" style="width:36px;height:36px;font-size:15px">AG</div><strong>AutoGest</strong></div>
    <div id="navBox"></div>
    <div style="margin-top:auto;display:flex;flex-direction:column;gap:8px">
      <div id="userLbl" style="font-size:12px;color:var(--muted)"></div>
      <button class="btn btn-g" id="refreshBtn">Atualizar</button>
      <button class="btn btn-g" id="logoutBtn">Sair</button>
    </div>
  </aside>
  <main class="main">
    <div style="display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap">
      <div><h1 id="pageTitle" style="font-size:22px">Visão Geral</h1><div id="dbPathLbl" class="note" style="margin-top:2px"></div></div>
    </div>
    <div id="content"></div>
  </main>
</div>

<script>
(function(){
  "use strict";
  var session = { token: null, user: null };
  var state = { tab: "dash", data: null };
  function el(t,a,tx){var n=document.createElement(t);if(a)Object.keys(a).forEach(function(k){if(k==="className")n.className=a[k];else if(k==="onclick")n.addEventListener("click",a[k]);else n.setAttribute(k,a[k]);});if(tx!==undefined&&tx!==null)n.textContent=String(tx);return n;}
  function clr(n){while(n.firstChild)n.removeChild(n.firstChild);}
  function brl(v){return Number(v||0).toLocaleString("pt-BR",{style:"currency",currency:"BRL"});}
  function dt(ms){if(!ms)return"-";try{return new Date(Number(ms)).toLocaleDateString("pt-BR");}catch(e){return"-";}}
  function api(m,p,b){
    var h={"Content-Type":"application/json"};
    if(session.token)h["Authorization"]="Bearer "+session.token;
    return fetch(p,{method:m,headers:h,body:b?JSON.stringify(b):undefined}).then(function(r){
      return r.json().catch(function(){return{};}).then(function(j){if(!r.ok)throw new Error(j.message||("HTTP "+r.status));return j;});
    });
  }
  function show(id){["setupView","loginView","appView"].forEach(function(x){document.getElementById(x).classList.toggle("hidden",x!==id);});}
  function boot(){
    api("GET","/api/health").then(function(h){
      document.getElementById("serverInfoNote").textContent="Banco: "+(h.database||"autogest_producao.db")+" • Endereço: "+(h.url||location.origin);
      document.getElementById("dbPathLbl").textContent="SQLite: "+(h.database||"autogest_producao.db")+" • Celulares devem apontar para "+location.origin;
      show(h.needsSetup?"setupView":"loginView");
    }).catch(function(){show("loginView");});
  }
  function renderNav(){
    var b=document.getElementById("navBox");clr(b);
    [["dash","Visão Geral"],["orders","Ordens de Serviço"],["customers","Clientes"],["vehicles","Veículos"],["parts","Estoque"],["finance","Financeiro"],["workshops","Oficinas"]].forEach(function(it){
      b.appendChild(el("button",{className:"nav"+(state.tab===it[0]?" active":""),onclick:function(){state.tab=it[0];renderTab();renderNav();}},it[1]));
    });
  }
  function load(){
    api("GET","/api/snapshot").then(function(d){state.data=d;renderTab();}).catch(function(e){
      session.token=null;show("loginView");
      var er=document.getElementById("loginErr");er.textContent=e.message;er.classList.remove("hidden");
    });
  }
  function table(cols,rows){
    var p=el("div",{className:"panel"});
    if(!rows.length){p.appendChild(el("div",{style:"padding:22px;color:var(--muted)"},"Nenhum registro encontrado ainda. Sincronize a partir do app no celular."));return p;}
    var t=el("table"),th=el("thead"),hr=el("tr");
    cols.forEach(function(c){hr.appendChild(el("th",null,c));});th.appendChild(hr);t.appendChild(th);
    var tb=el("tbody");
    rows.forEach(function(r){var tr=el("tr");r.forEach(function(v){tr.appendChild(el("td",null,v));});tb.appendChild(tr);});
    t.appendChild(tb);p.appendChild(t);return p;
  }
  function renderTab(){
    var c=document.getElementById("content");clr(c);
    var d=state.data;if(!d)return;
    var t={dash:"Visão Geral",orders:"Ordens de Serviço",customers:"Clientes",vehicles:"Veículos",parts:"Estoque",finance:"Financeiro",workshops:"Oficinas"};
    document.getElementById("pageTitle").textContent=t[state.tab]||"AutoGest";
    if(state.tab==="dash"){
      var g=el("div",{className:"kpis"});
      [["Oficinas",d.workshops.length],["Clientes",d.customers.length],["Veículos",d.vehicles.length],["Ordens de Serviço",d.orders.length],["Peças em Estoque",d.parts.length],["Lançamentos",d.transactions.length]].forEach(function(k){
        var box=el("div",{className:"kpi"});box.appendChild(el("small",null,k[0]));box.appendChild(el("h2",null,k[1]));g.appendChild(box);
      });
      c.appendChild(g);
      c.appendChild(table(["OS","Status","Total","Data"],d.orders.slice(0,15).map(function(o){return["#"+o.order_number,o.status,brl(o.total),dt(o.entry_date)];})));
    }else if(state.tab==="orders"){
      c.appendChild(table(["OS","Oficina","Status","KM","Total","Data","Problema"],d.orders.map(function(o){return["#"+o.order_number,o.workshop_id,o.status,o.entry_km,brl(o.total),dt(o.entry_date),o.customer_complaint||"-"];})));
    }else if(state.tab==="customers"){
      c.appendChild(table(["ID","Nome","Tipo","Telefone","CPF/CNPJ","E-mail"],d.customers.map(function(x){return[x.id,x.name,x.is_company?"PJ":"PF",x.phone,x.document||"-",x.email||"-"];})));
    }else if(state.tab==="vehicles"){
      c.appendChild(table(["Placa","Marca","Modelo","Ano","Cor","KM"],d.vehicles.map(function(v){return[v.plate,v.brand,v.model,v.year,v.color,v.current_km];})));
    }else if(state.tab==="parts"){
      c.appendChild(table(["SKU","Peça","Aplicação","Estoque","Mínimo","Venda"],d.parts.map(function(p){return[p.sku||"-",p.name,p.brand_application||"-",p.current_stock,p.min_stock,brl(p.sale_price)];})));
    }else if(state.tab==="finance"){
      c.appendChild(table(["Data","Descrição","Categoria","Tipo","Status","Valor"],d.transactions.map(function(f){return[dt(f.due_date||f.timestamp),f.description,f.category||"-",f.type,f.status,brl(f.amount)];})));
    }else if(state.tab==="workshops"){
      c.appendChild(table(["ID","Oficina","CNPJ/CPF","WhatsApp","E-mail","Assinatura","Vencimento"],d.workshops.map(function(w){return[w.id,w.trade_name,w.cnpj||"-",w.phone||"-",w.email||"-",w.subscription_status,dt(w.subscription_due_date)];})));
    }
  }
  document.getElementById("setupForm").addEventListener("submit",function(e){
    e.preventDefault();
    api("POST","/api/setup-admin",{fullName:document.getElementById("suName").value.trim(),username:document.getElementById("suUser").value.trim(),password:document.getElementById("suPass").value})
    .then(function(){boot();}).catch(function(err){var er=document.getElementById("setupErr");er.textContent=err.message;er.classList.remove("hidden");});
  });
  document.getElementById("loginForm").addEventListener("submit",function(e){
    e.preventDefault();
    api("POST","/api/login",{username:document.getElementById("lu").value.trim(),password:document.getElementById("lp").value})
    .then(function(r){session={token:r.token,user:r.user};document.getElementById("userLbl").textContent=r.user.fullName;document.getElementById("loginErr").classList.add("hidden");show("appView");renderNav();load();})
    .catch(function(err){var er=document.getElementById("loginErr");er.textContent=err.message;er.classList.remove("hidden");});
  });
  document.getElementById("refreshBtn").addEventListener("click",load);
  document.getElementById("logoutBtn").addEventListener("click",function(){api("POST","/api/logout").catch(function(){});session={token:null,user:null};show("loginView");});
  boot();
})();
</script>
</body>
</html>"""
    return html.encode("utf-8")


class AutoGestHandler(BaseHTTPRequestHandler):
    server_version = "AutoGestServer/1.0"

    def log_message(self, fmt, *args):
        print(f"[{time.strftime('%H:%M:%S')}] {self.address_string()} - {fmt % args}")

    def _send_json(self, code: int, payload: dict):
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.end_headers()
        self.wfile.write(data)

    def _send_html(self, data: bytes):
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Content-Security-Policy", "default-src 'self'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'")
        self.end_headers()
        self.wfile.write(data)

    def _read_json(self) -> tuple[dict | None, bool]:
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            return None, False
        if length > MAX_BODY_BYTES:
            return None, True
        if length <= 0:
            return None, False
        raw = self.rfile.read(length)
        try:
            val = json.loads(raw.decode("utf-8"))
            return (val if isinstance(val, dict) else None), False
        except Exception:
            return None, False

    def _require_auth(self) -> dict | None:
        auth = self.headers.get("Authorization", "")
        if not auth.lower().startswith("bearer "):
            self._send_json(401, {"message": "Autenticação obrigatória."})
            return None
        tok = auth[7:].strip()
        now = time.time()
        with SESSION_LOCK:
            expired = [k for k, v in SESSIONS.items() if now - v["last_seen"] > SESSION_TTL_SECONDS]
            for k in expired:
                SESSIONS.pop(k, None)
            sess = SESSIONS.get(tok)
            if not sess:
                self._send_json(401, {"message": "Sessão expirada. Entre novamente."})
                return None
            sess["last_seen"] = now
            return dict(sess)

    def do_GET(self):
        path = urlparse(self.path).path
        if path in ("/", "/index.html"):
            self._send_html(build_web_html())
            return

        if path == "/api/health":
            ip = resolve_local_ip()
            self._send_json(200, {
                "status": "ok",
                "app": APP_NAME,
                "version": APP_VERSION,
                "database": os.path.basename(DB_PATH),
                "url": f"http://{ip}:{self.server.server_port}",
                "needsSetup": not has_super_admin(),
            })
            return

        if path in ("/api/snapshot", "/api/sync/pull"):
            sess = self._require_auth()
            if not sess:
                return
            is_admin = sess["role"] == "SUPER_ADMIN"
            wid = sess["workshop_id"]
            with DB_LOCK:
                conn = get_conn()
                try:
                    def fetch(tbl, scoped=True):
                        if tbl not in ALLOWED_TABLES:
                            return []
                        if is_admin or not scoped:
                            return [dict(r) for r in conn.execute(f"SELECT * FROM {tbl}").fetchall()]
                        return [dict(r) for r in conn.execute(f"SELECT * FROM {tbl} WHERE workshop_id = ?", (wid,)).fetchall()]

                    workshops = [dict(r) for r in conn.execute(
                        "SELECT * FROM workshops" if is_admin else "SELECT * FROM workshops WHERE id = ?",
                        () if is_admin else (wid,),
                    ).fetchall()]
                    payload = {
                        "serverTime": int(time.time() * 1000),
                        "workshops": workshops,
                        "customers": fetch("customers"),
                        "vehicles": fetch("vehicles"),
                        "parts": fetch("parts"),
                        "orders": fetch("service_orders"),
                        "transactions": fetch("financial_transactions"),
                    }
                    self._send_json(200, payload)
                finally:
                    conn.close()
            return

        self._send_json(404, {"message": "Rota não encontrada."})

    def do_POST(self):
        path = urlparse(self.path).path

        if path == "/api/setup-admin":
            body, too_large = self._read_json()
            if too_large:
                self._send_json(413, {"message": "Payload muito grande."})
                return
            if not body:
                self._send_json(400, {"message": "Dados inválidos."})
                return
            full_name = str(body.get("fullName", "")).strip()[:120]
            username = str(body.get("username", "")).strip().lower()[:120]
            password = str(body.get("password", ""))
            if not full_name or not username or len(password) < 6:
                self._send_json(400, {"message": "Preencha nome, login e senha (mín. 6 caracteres)."})
                return
            with DB_LOCK:
                conn = get_conn()
                try:
                    count = conn.execute("SELECT COUNT(*) FROM users WHERE role = 'SUPER_ADMIN'").fetchone()[0]
                    if count > 0:
                        self._send_json(409, {"message": "O Administrador inicial já foi configurado."})
                        return
                    salt, pw_hash = hash_password(password)
                    conn.execute(
                        """INSERT INTO users (workshop_id, full_name, username, email, role, password_salt, password_hash, active, created_at)
                           VALUES (NULL, ?, ?, ?, 'SUPER_ADMIN', ?, ?, 1, ?)""",
                        (full_name, username, username if "@" in username else "", salt, pw_hash, int(time.time() * 1000)),
                    )
                    log_audit(conn, None, full_name, "SETUP_ADMIN", username, "Administrador inicial criado no servidor local.")
                    conn.commit()
                    self._send_json(201, {"ok": True})
                finally:
                    conn.close()
            return

        if path == "/api/login":
            ip = self.address_string()
            now = time.time()
            with FAIL_LOCK:
                expired_ips = [k for k, (_, until_ts) in LOGIN_FAILS.items() if now >= until_ts]
                for k in expired_ips:
                    LOGIN_FAILS.pop(k, None)
                cnt, until = LOGIN_FAILS.get(ip, (0, 0))
                if cnt >= 8 and now < until:
                    self._send_json(429, {"message": "Muitas tentativas. Aguarde 1 minuto."})
                    return
            body, too_large = self._read_json()
            if too_large:
                self._send_json(413, {"message": "Payload muito grande."})
                return
            if not body:
                self._send_json(400, {"message": "Informe usuário e senha."})
                return
            username = str(body.get("username", "")).strip().lower()
            password = str(body.get("password", ""))
            with DB_LOCK:
                conn = get_conn()
                try:
                    row = conn.execute(
                        "SELECT * FROM users WHERE LOWER(username) = ? OR LOWER(email) = ? LIMIT 1",
                        (username, username),
                    ).fetchone()
                finally:
                    conn.close()
            if not row or not row["active"] or not verify_password(password, row["password_salt"], row["password_hash"]):
                with FAIL_LOCK:
                    cnt, until = LOGIN_FAILS.get(ip, (0, 0))
                    cnt = cnt + 1 if now < until else 1
                    LOGIN_FAILS[ip] = (cnt, now + 60)
                self._send_json(401, {"message": "Usuário ou senha inválidos."})
                return
            with FAIL_LOCK:
                LOGIN_FAILS.pop(ip, None)
            tok = secrets.token_hex(32)
            with SESSION_LOCK:
                SESSIONS[tok] = {
                    "user_id": row["id"],
                    "username": row["username"],
                    "full_name": row["full_name"],
                    "role": row["role"],
                    "workshop_id": row["workshop_id"],
                    "last_seen": now,
                }
            self._send_json(200, {
                "token": tok,
                "user": {
                    "id": row["id"],
                    "username": row["username"],
                    "fullName": row["full_name"],
                    "role": row["role"],
                    "workshopId": row["workshop_id"],
                },
            })
            return

        if path == "/api/logout":
            auth = self.headers.get("Authorization", "")
            if auth.lower().startswith("bearer "):
                with SESSION_LOCK:
                    SESSIONS.pop(auth[7:].strip(), None)
            self._send_json(200, {"ok": True})
            return

        if path == "/api/sync/push":
            sess = self._require_auth()
            if not sess:
                return
            body, too_large = self._read_json()
            if too_large:
                self._send_json(413, {"message": "Pacote de sincronização excede o limite de 2 MB."})
                return
            if not body:
                self._send_json(400, {"message": "Payload de sincronização inválido."})
                return
            is_admin = sess["role"] == "SUPER_ADMIN"
            user_wid = sess["workshop_id"]
            now_ms = int(time.time() * 1000)
            counts = {"workshops": 0, "customers": 0, "vehicles": 0, "parts": 0, "orders": 0, "transactions": 0}

            with DB_LOCK:
                conn = get_conn()
                try:
                    for w in body.get("workshops", []) if isinstance(body.get("workshops"), list) else []:
                        if not isinstance(w, dict):
                            continue
                        wid = _safe_int(w.get("id"))
                        if wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO workshops (id, trade_name, cnpj, phone, email, plan, subscription_status, subscription_due_date, active, updated_at)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 trade_name=excluded.trade_name, cnpj=excluded.cnpj, phone=excluded.phone,
                                 email=excluded.email, plan=excluded.plan, subscription_status=excluded.subscription_status,
                                 subscription_due_date=excluded.subscription_due_date, active=excluded.active, updated_at=excluded.updated_at""",
                            (wid, str(w.get("tradeName", ""))[:140], str(w.get("cnpj", ""))[:32], str(w.get("phone", ""))[:32],
                             str(w.get("email", ""))[:120], str(w.get("plan", "Profissional"))[:40],
                             str(w.get("subscriptionStatus", "ATIVO"))[:24], _safe_int(w.get("subscriptionDueDate")),
                             1 if w.get("active", True) else 0, now_ms),
                        )
                        counts["workshops"] += 1

                    for c in body.get("customers", []) if isinstance(body.get("customers"), list) else []:
                        if not isinstance(c, dict):
                            continue
                        cid = _safe_int(c.get("id"))
                        wid = _safe_int(c.get("workshopId"))
                        if cid <= 0 or wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO customers (id, workshop_id, is_company, name, document, phone, email, address, notes, updated_at)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 is_company=excluded.is_company, name=excluded.name, document=excluded.document,
                                 phone=excluded.phone, email=excluded.email, address=excluded.address, notes=excluded.notes, updated_at=excluded.updated_at""",
                            (cid, wid, 1 if c.get("isCompany", False) else 0, str(c.get("name", ""))[:140],
                             str(c.get("document", ""))[:32], str(c.get("phone", ""))[:32], str(c.get("email", ""))[:120],
                             str(c.get("address", ""))[:220], str(c.get("notes", ""))[:400], now_ms),
                        )
                        counts["customers"] += 1

                    for v in body.get("vehicles", []) if isinstance(body.get("vehicles"), list) else []:
                        if not isinstance(v, dict):
                            continue
                        vid = _safe_int(v.get("id"))
                        wid = _safe_int(v.get("workshopId"))
                        if vid <= 0 or wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO vehicles (id, workshop_id, customer_id, plate, brand, model, year, color, fuel_type, current_km, chassis, renavam, updated_at)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 plate=excluded.plate, brand=excluded.brand, model=excluded.model, year=excluded.year,
                                 color=excluded.color, fuel_type=excluded.fuel_type, current_km=excluded.current_km,
                                 chassis=excluded.chassis, renavam=excluded.renavam, updated_at=excluded.updated_at""",
                            (vid, wid, _safe_int(v.get("customerId")), str(v.get("plate", ""))[:16],
                             str(v.get("brand", ""))[:60], str(v.get("model", ""))[:80], str(v.get("year", ""))[:10],
                             str(v.get("color", ""))[:40], str(v.get("fuelType", ""))[:30], _safe_int(v.get("currentKm")),
                             str(v.get("chassis", ""))[:40], str(v.get("renavam", ""))[:30], now_ms),
                        )
                        counts["vehicles"] += 1

                    for p in body.get("parts", []) if isinstance(body.get("parts"), list) else []:
                        if not isinstance(p, dict):
                            continue
                        pid = _safe_int(p.get("id"))
                        wid = _safe_int(p.get("workshopId"))
                        if pid <= 0 or wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO parts (id, workshop_id, sku, name, category, brand_application, unit, cost_price, sale_price, current_stock, min_stock, updated_at)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 sku=excluded.sku, name=excluded.name, category=excluded.category,
                                 brand_application=excluded.brand_application, unit=excluded.unit,
                                 cost_price=excluded.cost_price, sale_price=excluded.sale_price,
                                 current_stock=excluded.current_stock, min_stock=excluded.min_stock, updated_at=excluded.updated_at""",
                            (pid, wid, str(p.get("sku", ""))[:60], str(p.get("name", ""))[:140], str(p.get("category", ""))[:60],
                             str(p.get("brandApplication", ""))[:120], str(p.get("unit", "UN"))[:12],
                             _safe_float(p.get("costPrice")), _safe_float(p.get("salePrice")),
                             _safe_float(p.get("currentStock")), _safe_float(p.get("minStock")), now_ms),
                        )
                        counts["parts"] += 1

                    for o in body.get("orders", []) if isinstance(body.get("orders"), list) else []:
                        if not isinstance(o, dict):
                            continue
                        oid = _safe_int(o.get("id"))
                        wid = _safe_int(o.get("workshopId"))
                        if oid <= 0 or wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO service_orders (id, workshop_id, order_number, customer_id, vehicle_id, status, entry_km, entry_date, customer_complaint, technical_diagnosis, general_discount, notes, total, updated_at)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 status=excluded.status, entry_km=excluded.entry_km,
                                 customer_complaint=excluded.customer_complaint, technical_diagnosis=excluded.technical_diagnosis,
                                 general_discount=excluded.general_discount, notes=excluded.notes, total=excluded.total, updated_at=excluded.updated_at""",
                            (oid, wid, _safe_int(o.get("orderNumber")), _safe_int(o.get("customerId")),
                             _safe_int(o.get("vehicleId")), str(o.get("status", "ORCAMENTO"))[:32],
                             _safe_int(o.get("entryKm")), _safe_int(o.get("entryDate")),
                             str(o.get("customerComplaint", ""))[:500], str(o.get("technicalDiagnosis", ""))[:500],
                             _safe_float(o.get("generalDiscount")), str(o.get("notes", ""))[:500],
                             _safe_float(o.get("total")), now_ms),
                        )
                        counts["orders"] += 1

                    for tx in body.get("transactions", []) if isinstance(body.get("transactions"), list) else []:
                        if not isinstance(tx, dict):
                            continue
                        tid = _safe_int(tx.get("id"))
                        wid = _safe_int(tx.get("workshopId"))
                        if tid <= 0 or wid <= 0 or (not is_admin and wid != user_wid):
                            continue
                        conn.execute(
                            """INSERT INTO financial_transactions (id, workshop_id, description, category, type, status, amount, due_date, timestamp)
                               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                               ON CONFLICT(id) DO UPDATE SET
                                 description=excluded.description, category=excluded.category, type=excluded.type,
                                 status=excluded.status, amount=excluded.amount, due_date=excluded.due_date, timestamp=excluded.timestamp""",
                            (tid, wid, str(tx.get("description", ""))[:180], str(tx.get("category", ""))[:60],
                             str(tx.get("type", "RECEITA"))[:20], str(tx.get("status", "PENDENTE"))[:20],
                             _safe_float(tx.get("amount")), _safe_int(tx.get("dueDate")), _safe_int(tx.get("timestamp"))),
                        )
                        counts["transactions"] += 1

                    log_audit(conn, user_wid, sess["full_name"], "SYNC_PUSH", "MOBILE", f"Registros sincronizados: {counts}")
                    conn.commit()
                    self._send_json(200, {"ok": True, "synced": counts, "serverTime": now_ms})
                finally:
                    conn.close()
            return

        self._send_json(404, {"message": "Rota não encontrada."})


def main():
    init_db()
    port = DEFAULT_PORT
    ip = resolve_local_ip()
    server = None
    for candidate in range(port, port + 11):
        try:
            server = ThreadingHTTPServer(("0.0.0.0", candidate), AutoGestHandler)
            port = candidate
            break
        except OSError:
            continue
    if server is None:
        print("ERRO: Nenhuma porta livre encontrada entre 8080 e 8090.")
        sys.exit(1)

    print("=" * 60)
    print(f"  {APP_NAME} Server Desktop v{APP_VERSION}")
    print(f"  Banco SQLite: {DB_PATH}")
    print(f"  Acesso neste PC:       http://127.0.0.1:{port}")
    print(f"  Acesso pelos celulares: http://{ip}:{port}")
    print("  Pressione Ctrl+C para encerrar com seguranca.")
    print("=" * 60)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\nEncerrando servidor...")
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
