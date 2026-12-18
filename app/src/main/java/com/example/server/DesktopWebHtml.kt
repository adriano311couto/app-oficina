package com.example.server

/**
 * Self-contained responsive Desktop Web App served by [DesktopWebServer].
 *
 * Security notes:
 * - Zero external CDN requests (works on isolated workshop LAN / Wi-Fi).
 * - Auth token is kept exclusively in JavaScript memory (never localStorage/sessionStorage).
 * - All dynamic values are rendered strictly via textContent / createElement (never innerHTML).
 * - Sent via Authorization: Bearer header to authenticated endpoints.
 */
object DesktopWebHtml {

  fun buildPage(appName: String): String {
    val safeApp = escapeHtml(appName.ifBlank { "AutoGest" })
    return """<!DOCTYPE html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>$safeApp — Acesso Desktop</title>
<style>
:root{
  --bg:#0f172a;--bg2:#1e293b;--card:#111827;--line:#334155;
  --text:#f8fafc;--muted:#94a3b8;--accent:#f97316;--accent2:#ea580c;
  --ok:#10b981;--warn:#f59e0b;--crit:#ef4444;--info:#3b82f6;--violet:#8b5cf6;
  --radius:14px;
}
body.light{
  --bg:#f1f5f9;--bg2:#e2e8f0;--card:#ffffff;--line:#cbd5e1;
  --text:#0f172a;--muted:#475569;
}
*{box-sizing:border-box;margin:0;padding:0;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif}
body{background:var(--bg);color:var(--text);min-height:100vh;display:flex;flex-direction:column}
.hidden{display:none!important}
/* Login */
#loginView{flex:1;display:flex;align-items:center;justify-content:center;padding:24px;background:radial-gradient(circle at top,#1e293b 0%,var(--bg) 60%)}
.login-card{width:100%;max-width:420px;background:var(--card);border:1px solid var(--line);border-radius:20px;padding:28px;box-shadow:0 24px 60px rgba(0,0,0,.35)}
.brand-row{display:flex;align-items:center;gap:12px;margin-bottom:20px}
.brand-badge{width:46px;height:46px;border-radius:12px;background:linear-gradient(135deg,var(--accent),#c2410c);display:flex;align-items:center;justify-content:center;font-weight:900;font-size:20px;color:#fff}
.brand-title{font-size:22px;font-weight:900;letter-spacing:.5px}
.brand-sub{font-size:12px;color:var(--muted)}
.field{display:flex;flex-direction:column;gap:6px;margin-bottom:14px}
.field label{font-size:12px;font-weight:700;color:var(--muted)}
.field input,.field select,.field textarea{background:var(--bg2);border:1px solid var(--line);border-radius:10px;padding:11px 12px;color:var(--text);font-size:14px;outline:none}
.field input:focus,.field select:focus{border-color:var(--accent)}
.btn{cursor:pointer;border:none;border-radius:10px;padding:11px 16px;font-size:14px;font-weight:700;transition:.15s;display:inline-flex;align-items:center;justify-content:center;gap:8px}
.btn-primary{background:var(--accent);color:#fff}
.btn-primary:hover{background:var(--accent2)}
.btn-ok{background:var(--ok);color:#fff}
.btn-ghost{background:var(--bg2);color:var(--text);border:1px solid var(--line)}
.btn-crit{background:rgba(239,68,68,.15);color:var(--crit);border:1px solid rgba(239,68,68,.35)}
.btn-sm{padding:6px 10px;font-size:12px;border-radius:8px}
.btn-block{width:100%}
.alert{padding:10px 12px;border-radius:10px;font-size:13px;margin-bottom:12px}
.alert-err{background:rgba(239,68,68,.15);border:1px solid rgba(239,68,68,.4);color:#fca5a5}
body.light .alert-err{color:#b91c1c}
.alert-ok{background:rgba(16,185,129,.15);border:1px solid rgba(16,185,129,.4);color:#6ee7b7}
body.light .alert-ok{color:#047857}
.sec-note{margin-top:14px;font-size:11px;color:var(--muted);line-height:1.4;text-align:center}
/* App Shell */
#appView{flex:1;display:flex;min-height:100vh}
.sidebar{width:248px;background:var(--card);border-right:1px solid var(--line);display:flex;flex-direction:column;padding:16px;flex-shrink:0}
.nav-item{cursor:pointer;display:flex;align-items:center;gap:10px;padding:11px 12px;border-radius:10px;font-size:14px;font-weight:600;color:var(--muted);border:none;background:transparent;width:100%;text-align:left;margin-bottom:4px}
.nav-item:hover{background:var(--bg2);color:var(--text)}
.nav-item.active{background:rgba(249,115,22,.16);color:var(--accent);font-weight:800}
.sidebar-foot{margin-top:auto;padding-top:12px;border-top:1px solid var(--line);display:flex;flex-direction:column;gap:8px}
.main{flex:1;display:flex;flex-direction:column;min-width:0}
.topbar{height:64px;background:var(--card);border-bottom:1px solid var(--line);display:flex;align-items:center;justify-content:space-between;padding:0 22px;gap:12px}
.topbar-title{font-size:18px;font-weight:900;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.topbar-meta{font-size:12px;color:var(--muted)}
.topbar-actions{display:flex;align-items:center;gap:8px}
.content{flex:1;padding:20px 22px;overflow:auto}
.kpi-grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(175px,1fr));gap:12px;margin-bottom:20px}
.kpi{background:var(--card);border:1px solid var(--line);border-radius:var(--radius);padding:16px}
.kpi-label{font-size:12px;color:var(--muted);margin-bottom:6px;font-weight:600}
.kpi-val{font-size:24px;font-weight:900}
.kpi-sub{font-size:11px;margin-top:4px;font-weight:700}
.panel{background:var(--card);border:1px solid var(--line);border-radius:var(--radius);overflow:hidden;margin-bottom:16px}
.panel-head{padding:14px 16px;border-bottom:1px solid var(--line);display:flex;flex-wrap:wrap;gap:10px;align-items:center;justify-content:space-between}
.panel-title{font-size:15px;font-weight:800}
.toolbar{display:flex;flex-wrap:wrap;gap:8px;align-items:center}
.search{background:var(--bg2);border:1px solid var(--line);border-radius:10px;padding:8px 12px;color:var(--text);font-size:13px;min-width:220px;outline:none}
.search:focus{border-color:var(--accent)}
.table-wrap{overflow-x:auto}
table{width:100%;border-collapse:collapse;font-size:13px}
th,td{padding:11px 14px;text-align:left;border-bottom:1px solid var(--line);white-space:nowrap}
th{font-size:11px;text-transform:uppercase;letter-spacing:.4px;color:var(--muted);background:rgba(148,163,184,.06)}
tr:hover td{background:rgba(148,163,184,.05)}
.pill{display:inline-block;padding:3px 9px;border-radius:99px;font-size:11px;font-weight:800}
.pill-ok{background:rgba(16,185,129,.16);color:var(--ok)}
.pill-warn{background:rgba(245,158,11,.16);color:var(--warn)}
.pill-crit{background:rgba(239,68,68,.16);color:var(--crit)}
.pill-info{background:rgba(59,130,246,.16);color:var(--info)}
.pill-violet{background:rgba(139,92,246,.16);color:var(--violet)}
/* Modal */
.modal-bg{position:fixed;inset:0;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;padding:16px;z-index:50}
.modal{width:100%;max-width:460px;background:var(--card);border:1px solid var(--line);border-radius:18px;padding:22px;max-height:90vh;overflow:auto}
.modal h3{font-size:17px;font-weight:900;margin-bottom:14px}
.modal-foot{display:flex;justify-content:flex-end;gap:8px;margin-top:14px}
.empty{padding:28px;text-align:center;color:var(--muted);font-size:13px}
.toast{position:fixed;bottom:20px;right:20px;background:var(--card);border:1px solid var(--ok);color:var(--text);padding:11px 16px;border-radius:12px;font-size:13px;font-weight:700;box-shadow:0 12px 30px rgba(0,0,0,.4);z-index:80}
@media(max-width:820px){
  #appView{flex-direction:column}
  .sidebar{width:100%;border-right:none;border-bottom:1px solid var(--line);flex-direction:row;overflow-x:auto;padding:10px}
  .sidebar .brand-row,.sidebar-foot{display:none}
  .nav-item{white-space:nowrap;width:auto;margin:0 4px 0 0}
}
</style>
</head>
<body>

<div id="loginView">
  <div class="login-card">
    <div class="brand-row">
      <div class="brand-badge">AG</div>
      <div>
        <div class="brand-title">$safeApp</div>
        <div class="brand-sub">Painel Desktop via Navegador</div>
      </div>
    </div>
    <div id="loginError" class="alert alert-err hidden"></div>
    <form id="loginForm">
      <div class="field">
        <label for="usernameInput">Usuário ou E-mail</label>
        <input id="usernameInput" type="text" autocomplete="username" required placeholder="seu@email.com ou login">
      </div>
      <div class="field">
        <label for="passwordInput">Senha</label>
        <input id="passwordInput" type="password" autocomplete="current-password" required placeholder="••••••••">
      </div>
      <button type="submit" id="loginBtn" class="btn btn-primary btn-block">Entrar no Painel Desktop</button>
    </form>
    <div class="sec-note">
      Conectado em tempo real ao banco de dados do aplicativo na mesma rede local (Wi-Fi).<br>
      Nenhum dado é apagado ou resetado.
    </div>
  </div>
</div>

<div id="appView" class="hidden">
  <aside class="sidebar">
    <div class="brand-row" style="margin-bottom:14px">
      <div class="brand-badge" style="width:38px;height:38px;font-size:16px">AG</div>
      <div style="min-width:0">
        <div id="wsNameSide" style="font-weight:900;font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">$safeApp</div>
        <div id="roleSide" class="brand-sub">Online</div>
      </div>
    </div>
    <div id="navContainer"></div>
    <div class="sidebar-foot">
      <div id="userSide" style="font-size:12px;color:var(--muted);padding:0 4px"></div>
      <button class="btn btn-ghost btn-sm" id="themeBtnSide">Alternar Tema</button>
      <button class="btn btn-crit btn-sm" id="logoutBtn">Sair da Sessão</button>
    </div>
  </aside>

  <main class="main">
    <header class="topbar">
      <div style="min-width:0">
        <div id="pageTitle" class="topbar-title">Visão Geral</div>
        <div id="pageMeta" class="topbar-meta">Sincronizado ao vivo com o aplicativo</div>
      </div>
      <div class="topbar-actions">
        <button class="btn btn-ghost btn-sm" id="refreshBtn">Atualizar</button>
        <button class="btn btn-ghost btn-sm" id="themeBtnTop">Tema</button>
      </div>
    </header>
    <div class="content" id="contentArea"></div>
  </main>
</div>

<div id="customerModal" class="modal-bg hidden">
  <div class="modal">
    <h3>Novo Cliente</h3>
    <div id="custErr" class="alert alert-err hidden"></div>
    <form id="customerForm">
      <div class="field"><label>Tipo</label>
        <select id="custType"><option value="false">Pessoa Física (CPF)</option><option value="true">Empresa (CNPJ)</option></select>
      </div>
      <div class="field"><label>Nome Completo / Razão Social *</label><input id="custName" required></div>
      <div class="field"><label>Telefone / WhatsApp *</label><input id="custPhone" required></div>
      <div class="field"><label>CPF ou CNPJ</label><input id="custDoc"></div>
      <div class="field"><label>E-mail</label><input id="custEmail" type="email"></div>
      <div class="field"><label>Endereço</label><input id="custAddr"></div>
      <div class="modal-foot">
        <button type="button" class="btn btn-ghost" id="closeCustModal">Cancelar</button>
        <button type="submit" class="btn btn-primary">Salvar Cliente</button>
      </div>
    </form>
  </div>
</div>

<div id="stockModal" class="modal-bg hidden">
  <div class="modal">
    <h3 id="stockModalTitle">Movimentar Estoque</h3>
    <div id="stockErr" class="alert alert-err hidden"></div>
    <form id="stockForm">
      <input type="hidden" id="stockPartId">
      <div class="field"><label>Operação</label>
        <select id="stockType">
          <option value="ENTRADA">Entrada (+)</option>
          <option value="SAIDA_MANUAL">Saída Manual (-)</option>
        </select>
      </div>
      <div class="field"><label>Quantidade *</label><input id="stockQty" type="number" step="0.01" min="0.01" required></div>
      <div class="field"><label>Observação</label><input id="stockNote" placeholder="Ex.: Compra fornecedor / uso interno"></div>
      <div class="modal-foot">
        <button type="button" class="btn btn-ghost" id="closeStockModal">Cancelar</button>
        <button type="submit" class="btn btn-ok">Confirmar</button>
      </div>
    </form>
  </div>
</div>

<div id="toast" class="toast hidden"></div>

<script>
(function(){
  "use strict";
  // Session token held exclusively in JS memory (never localStorage/sessionStorage).
  var session = { token: null, user: null, isAdmin: false };
  var state = { tab: "dashboard", search: "", data: null };

  var OS_STATUSES = [
    ["ORCAMENTO","Orçamento"],
    ["APROVADO","Aprovado"],
    ["EM_EXECUCAO","Em Execução"],
    ["AGUARDANDO_PECA","Aguard. Peça"],
    ["PRONTO_ENTREGUE","Pronto / Entregue"],
    ["CANCELADO","Cancelado"]
  ];

  function el(tag, attrs, text){
    var node = document.createElement(tag);
    if(attrs){
      Object.keys(attrs).forEach(function(k){
        if(k === "className") node.className = attrs[k];
        else if(k === "onclick") node.addEventListener("click", attrs[k]);
        else if(k === "onchange") node.addEventListener("change", attrs[k]);
        else node.setAttribute(k, attrs[k]);
      });
    }
    if(text !== undefined && text !== null) node.textContent = String(text);
    return node;
  }

  function clear(node){ while(node.firstChild) node.removeChild(node.firstChild); }

  function brl(v){
    var n = Number(v || 0);
    return n.toLocaleString("pt-BR",{style:"currency",currency:"BRL"});
  }

  function fmtDate(ms){
    if(!ms) return "-";
    try{ return new Date(Number(ms)).toLocaleDateString("pt-BR"); }catch(e){ return "-"; }
  }

  var toastTimer = null;
  function showToast(msg){
    var t = document.getElementById("toast");
    t.textContent = msg;
    t.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function(){ t.classList.add("hidden"); }, 3200);
  }

  function statusLabel(raw){
    for(var i=0;i<OS_STATUSES.length;i++) if(OS_STATUSES[i][0]===raw) return OS_STATUSES[i][1];
    return raw || "-";
  }

  function statusPillClass(raw){
    if(raw==="PRONTO_ENTREGUE"||raw==="ATIVO"||raw==="PAGO") return "pill pill-ok";
    if(raw==="ORCAMENTO"||raw==="AGUARDANDO_PECA"||raw==="PENDENTE") return "pill pill-warn";
    if(raw==="CANCELADO"||raw==="BLOQUEADO"||raw==="VENCIDO") return "pill pill-crit";
    if(raw==="TRIAL") return "pill pill-violet";
    return "pill pill-info";
  }

  function api(method, path, body){
    var headers = { "Content-Type": "application/json", "X-Requested-With": "AutoGestDesktop" };
    if(session.token) headers["Authorization"] = "Bearer " + session.token;
    return fetch(path, {
      method: method,
      headers: headers,
      body: body ? JSON.stringify(body) : undefined
    }).then(function(res){
      return res.json().catch(function(){ return {}; }).then(function(json){
        if(!res.ok){
          var err = new Error(json.message || json.error || ("HTTP " + res.status));
          err.status = res.status;
          throw err;
        }
        return json;
      });
    });
  }

  function renderNav(){
    var nav = document.getElementById("navContainer");
    clear(nav);
    var items = [
      ["dashboard","Visão Geral"],
      ["orders","Ordens de Serviço"],
      ["customers","Clientes & Veículos"],
      ["inventory","Estoque de Peças"],
      ["finance","Financeiro"]
    ];
    if(session.isAdmin){
      items.push(["workshops","Unidades / Assinaturas"]);
    }
    items.forEach(function(it){
      var btn = el("button", {
        className: "nav-item" + (state.tab === it[0] ? " active" : ""),
        onclick: function(){ state.tab = it[0]; state.search = ""; renderNav(); renderTab(); }
      }, it[1]);
      nav.appendChild(btn);
    });
  }

  function loadSnapshot(silent){
    return api("GET", "/api/snapshot").then(function(data){
      state.data = data;
      document.getElementById("wsNameSide").textContent = data.scopeLabel || "AutoGest";
      document.getElementById("roleSide").textContent = session.isAdmin ? "Super Admin" : (session.user.roleLabel || "Equipe");
      document.getElementById("userSide").textContent = session.user.fullName || session.user.username;
      document.getElementById("pageMeta").textContent =
        "Atualizado às " + new Date().toLocaleTimeString("pt-BR") + " • " + (data.scopeLabel || "");
      renderTab();
      if(!silent) showToast("Dados atualizados.");
    }).catch(function(err){
      if(err.status === 401){
        doLogout(true);
        showLoginError("Sessão expirada ou desconectada pelo aplicativo. Faça login novamente.");
      } else {
        showToast(err.message || "Falha ao atualizar dados.");
      }
    });
  }

  function showLoginError(msg){
    var box = document.getElementById("loginError");
    box.textContent = msg;
    box.classList.remove("hidden");
  }

  function doLogout(skipApi){
    var oldTok = session.token;
    session = { token: null, user: null, isAdmin: false };
    state.data = null;
    document.getElementById("appView").classList.add("hidden");
    document.getElementById("loginView").classList.remove("hidden");
    document.getElementById("passwordInput").value = "";
    if(!skipApi && oldTok){
      fetch("/api/logout",{method:"POST",headers:{"Authorization":"Bearer "+oldTok,"X-Requested-With":"AutoGestDesktop"}}).catch(function(){});
    }
  }

  function makeKpi(label, value, sub, color){
    var card = el("div",{className:"kpi"});
    card.appendChild(el("div",{className:"kpi-label"},label));
    var val = el("div",{className:"kpi-val"},value);
    if(color) val.style.color = color;
    card.appendChild(val);
    if(sub) card.appendChild(el("div",{className:"kpi-sub",style:"color:"+(color||"var(--muted)")},sub));
    return card;
  }

  function makeToolbar(placeholder, extraBtn){
    var wrap = el("div",{className:"toolbar"});
    var input = el("input",{className:"search",type:"search",placeholder:placeholder,value:state.search});
    input.addEventListener("input",function(e){ state.search = e.target.value; renderTabBody(); });
    wrap.appendChild(input);
    if(extraBtn) wrap.appendChild(extraBtn);
    return wrap;
  }

  function renderTab(){
    var area = document.getElementById("contentArea");
    clear(area);
    var titles = {
      dashboard:"Visão Geral",
      orders:"Ordens de Serviço",
      customers:"Clientes e Veículos",
      inventory:"Estoque de Peças",
      finance:"Financeiro",
      workshops:"Unidades e Assinaturas (Trial / Contratos)"
    };
    document.getElementById("pageTitle").textContent = titles[state.tab] || "Painel";
    if(!state.data){
      area.appendChild(el("div",{className:"empty"},"Carregando dados ao vivo..."));
      return;
    }
    var bodyHost = el("div",{id:"tabBody"});
    if(state.tab==="orders") area.appendChild(makePanelHead("Todas as Ordens de Serviço", makeToolbar("Buscar OS, cliente, placa ou defeito...")));
    if(state.tab==="customers"){
      var addBtn = el("button",{className:"btn btn-primary btn-sm",onclick:openCustomerModal},"+ Novo Cliente");
      area.appendChild(makePanelHead("Clientes Cadastrados", makeToolbar("Buscar nome, telefone, CPF/CNPJ ou placa...", addBtn)));
    }
    if(state.tab==="inventory") area.appendChild(makePanelHead("Peças e Estoque", makeToolbar("Buscar código, peça ou marca...")));
    if(state.tab==="finance") area.appendChild(makePanelHead("Lançamentos Financeiros", makeToolbar("Buscar descrição ou categoria...")));
    if(state.tab==="workshops") area.appendChild(makePanelHead("Oficinas e Contratos", makeToolbar("Buscar empresa, CNPJ ou e-mail...")));
    area.appendChild(bodyHost);
    renderTabBody();
  }

  function makePanelHead(title, toolbar){
    var p = el("div",{className:"panel",style:"margin-bottom:14px"});
    var h = el("div",{className:"panel-head",style:"border-bottom:none"});
    h.appendChild(el("div",{className:"panel-title"},title));
    if(toolbar) h.appendChild(toolbar);
    p.appendChild(h);
    return p;
  }

  function renderTabBody(){
    var host = document.getElementById("tabBody");
    if(!host || !state.data) return;
    clear(host);
    var d = state.data;
    var q = (state.search || "").trim().toLowerCase();

    if(state.tab === "dashboard"){
      var k = d.kpis || {};
      var grid = el("div",{className:"kpi-grid"});
      grid.appendChild(makeKpi("OS Abertas", k.openOrders || 0, (k.inProgressOrders||0)+" em execução", "var(--accent)"));
      grid.appendChild(makeKpi("Orçamentos", k.quotes || 0, "Aguardando aprovação", "var(--warn)"));
      grid.appendChild(makeKpi("Clientes", k.customers || 0, (k.vehicles||0)+" veículos", "var(--info)"));
      grid.appendChild(makeKpi("Estoque Crítico", k.lowStock || 0, "Abaixo do mínimo", (k.lowStock||0)>0?"var(--crit)":"var(--ok)"));
      grid.appendChild(makeKpi("Receitas Pagas", brl(k.revenuePaid || 0), "Lançamentos pagos", "var(--ok)"));
      grid.appendChild(makeKpi("Despesas Pagas", brl(k.expensePaid || 0), "Saídas registradas", "var(--violet)"));
      host.appendChild(grid);

      var p = el("div",{className:"panel"});
      var ph = el("div",{className:"panel-head"});
      ph.appendChild(el("div",{className:"panel-title"},"Últimas Ordens de Serviço"));
      p.appendChild(ph);
      p.appendChild(buildOrdersTable((d.orders||[]).slice(0,10)));
      host.appendChild(p);
    } else if(state.tab === "orders"){
      var list = (d.orders||[]).filter(function(o){
        return !q || String(o.orderNumber).indexOf(q)>=0 ||
          (o.customerName||"").toLowerCase().indexOf(q)>=0 ||
          (o.vehiclePlate||"").toLowerCase().indexOf(q)>=0 ||
          (o.problem||"").toLowerCase().indexOf(q)>=0;
      });
      var p = el("div",{className:"panel"});
      p.appendChild(buildOrdersTable(list));
      host.appendChild(p);
    } else if(state.tab === "customers"){
      var cl = (d.customers||[]).filter(function(c){
        return !q || (c.name||"").toLowerCase().indexOf(q)>=0 ||
          (c.phone||"").indexOf(q)>=0 ||
          (c.document||"").toLowerCase().indexOf(q)>=0 ||
          (c.plates||"").toLowerCase().indexOf(q)>=0;
      });
      var p = el("div",{className:"panel"});
      p.appendChild(buildCustomersTable(cl));
      host.appendChild(p);
    } else if(state.tab === "inventory"){
      var pl = (d.parts||[]).filter(function(x){
        return !q || (x.name||"").toLowerCase().indexOf(q)>=0 ||
          (x.code||"").toLowerCase().indexOf(q)>=0 ||
          (x.brand||"").toLowerCase().indexOf(q)>=0;
      });
      var p = el("div",{className:"panel"});
      p.appendChild(buildInventoryTable(pl));
      host.appendChild(p);
    } else if(state.tab === "finance"){
      var fl = (d.transactions||[]).filter(function(t){
        return !q || (t.description||"").toLowerCase().indexOf(q)>=0 ||
          (t.category||"").toLowerCase().indexOf(q)>=0;
      });
      var p = el("div",{className:"panel"});
      p.appendChild(buildFinanceTable(fl));
      host.appendChild(p);
    } else if(state.tab === "workshops"){
      var wl = (d.workshops||[]).filter(function(w){
        return !q || (w.tradeName||"").toLowerCase().indexOf(q)>=0 ||
          (w.cnpj||"").toLowerCase().indexOf(q)>=0 ||
          (w.email||"").toLowerCase().indexOf(q)>=0;
      });
      var p = el("div",{className:"panel"});
      p.appendChild(buildWorkshopsTable(wl));
      host.appendChild(p);
    }
  }

  function buildOrdersTable(list){
    if(!list.length) return el("div",{className:"empty"},"Nenhuma Ordem de Serviço encontrada.");
    var wrap = el("div",{className:"table-wrap"});
    var t = el("table");
    var hr = el("tr");
    ["OS","Cliente","Veículo","Placa","Total","Data","Status","Atualizar Status"].forEach(function(h){ hr.appendChild(el("th",null,h)); });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    list.forEach(function(o){
      var tr = el("tr");
      tr.appendChild(el("td",null,"#" + o.orderNumber));
      tr.appendChild(el("td",null,o.customerName || "-"));
      tr.appendChild(el("td",null,o.vehicleLabel || "-"));
      tr.appendChild(el("td",null,o.vehiclePlate || "-"));
      tr.appendChild(el("td",null,brl(o.total)));
      tr.appendChild(el("td",null,fmtDate(o.entryDate)));
      var stTd = el("td");
      stTd.appendChild(el("span",{className:statusPillClass(o.status)},statusLabel(o.status)));
      tr.appendChild(stTd);
      var actTd = el("td");
      var sel = el("select",{className:"search",style:"min-width:140px;padding:5px 8px;font-size:12px"});
      OS_STATUSES.forEach(function(st){
        var opt = el("option",{value:st[0]},st[1]);
        if(st[0] === o.status) opt.selected = true;
        sel.appendChild(opt);
      });
      sel.addEventListener("change",function(){
        api("PATCH","/api/orders/status",{orderId:o.id,status:sel.value}).then(function(){
          showToast("OS #" + o.orderNumber + " atualizada.");
          loadSnapshot(true);
        }).catch(function(err){ showToast(err.message); });
      });
      actTd.appendChild(sel);
      tr.appendChild(actTd);
      tb.appendChild(tr);
    });
    t.appendChild(tb);
    wrap.appendChild(t);
    return wrap;
  }

  function buildCustomersTable(list){
    if(!list.length) return el("div",{className:"empty"},"Nenhum cliente encontrado.");
    var wrap = el("div",{className:"table-wrap"});
    var t = el("table");
    var hr = el("tr");
    ["Nome","Tipo","Telefone","CPF / CNPJ","E-mail","Veículos / Placas","OS"].forEach(function(h){ hr.appendChild(el("th",null,h)); });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    list.forEach(function(c){
      var tr = el("tr");
      tr.appendChild(el("td",null,c.name));
      var ty = el("td"); ty.appendChild(el("span",{className:"pill "+(c.isCompany?"pill-info":"pill-violet")},c.isCompany?"PJ":"PF")); tr.appendChild(ty);
      tr.appendChild(el("td",null,c.phone || "-"));
      tr.appendChild(el("td",null,c.document || "-"));
      tr.appendChild(el("td",null,c.email || "-"));
      tr.appendChild(el("td",null,c.plates || "-"));
      tr.appendChild(el("td",null,String(c.ordersCount || 0)));
      tb.appendChild(tr);
    });
    t.appendChild(tb); wrap.appendChild(t);
    return wrap;
  }

  function buildInventoryTable(list){
    if(!list.length) return el("div",{className:"empty"},"Nenhuma peça encontrada.");
    var wrap = el("div",{className:"table-wrap"});
    var t = el("table");
    var hr = el("tr");
    ["Código","Peça","Marca","Qtd Atual","Mínimo","Preço Venda","Situação","Ação"].forEach(function(h){ hr.appendChild(el("th",null,h)); });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    list.forEach(function(x){
      var low = Number(x.currentStock) <= Number(x.minStock);
      var tr = el("tr");
      tr.appendChild(el("td",null,x.code || "-"));
      tr.appendChild(el("td",null,x.name));
      tr.appendChild(el("td",null,x.brand || "-"));
      tr.appendChild(el("td",null,String(x.currentStock)));
      tr.appendChild(el("td",null,String(x.minStock)));
      tr.appendChild(el("td",null,brl(x.salePrice)));
      var st = el("td"); st.appendChild(el("span",{className:"pill "+(low?"pill-crit":"pill-ok")},low?"Crítico":"OK")); tr.appendChild(st);
      var act = el("td");
      act.appendChild(el("button",{className:"btn btn-ghost btn-sm",onclick:function(){ openStockModal(x); }},"Movimentar"));
      tr.appendChild(act);
      tb.appendChild(tr);
    });
    t.appendChild(tb); wrap.appendChild(t);
    return wrap;
  }

  function buildFinanceTable(list){
    if(!list.length) return el("div",{className:"empty"},"Nenhum lançamento encontrado.");
    var wrap = el("div",{className:"table-wrap"});
    var t = el("table");
    var hr = el("tr");
    ["Data","Descrição","Categoria","Tipo","Status","Valor"].forEach(function(h){ hr.appendChild(el("th",null,h)); });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    list.forEach(function(tx){
      var tr = el("tr");
      tr.appendChild(el("td",null,fmtDate(tx.dueDate || tx.timestamp)));
      tr.appendChild(el("td",null,tx.description || "-"));
      tr.appendChild(el("td",null,tx.category || "-"));
      var ty = el("td"); ty.appendChild(el("span",{className:"pill "+(tx.type==="RECEITA"?"pill-ok":"pill-crit")},tx.type==="RECEITA"?"Receita":"Despesa")); tr.appendChild(ty);
      var st = el("td"); st.appendChild(el("span",{className:statusPillClass(tx.status)},tx.status)); tr.appendChild(st);
      tr.appendChild(el("td",null,brl(tx.amount)));
      tb.appendChild(tr);
    });
    t.appendChild(tb); wrap.appendChild(t);
    return wrap;
  }

  function buildWorkshopsTable(list){
    if(!list.length) return el("div",{className:"empty"},"Nenhuma oficina encontrada.");
    var wrap = el("div",{className:"table-wrap"});
    var t = el("table");
    var hr = el("tr");
    ["Empresa / Oficina","CPF / CNPJ","WhatsApp","E-mail","Assinatura","Vencimento","Situação"].forEach(function(h){ hr.appendChild(el("th",null,h)); });
    var thead = el("thead"); thead.appendChild(hr); t.appendChild(thead);
    var tb = el("tbody");
    list.forEach(function(w){
      var tr = el("tr");
      tr.appendChild(el("td",null,w.tradeName));
      tr.appendChild(el("td",null,w.cnpj || "-"));
      tr.appendChild(el("td",null,w.phone || "-"));
      tr.appendChild(el("td",null,w.email || "-"));
      var st = el("td"); st.appendChild(el("span",{className:statusPillClass(w.subscriptionStatus)},w.subscriptionStatus)); tr.appendChild(st);
      tr.appendChild(el("td",null,fmtDate(w.subscriptionDueDate)));
      tr.appendChild(el("td",null,w.statusLabel || "-"));
      tb.appendChild(tr);
    });
    t.appendChild(tb); wrap.appendChild(t);
    return wrap;
  }

  function openCustomerModal(){
    document.getElementById("custErr").classList.add("hidden");
    document.getElementById("customerForm").reset();
    document.getElementById("customerModal").classList.remove("hidden");
  }

  function openStockModal(part){
    document.getElementById("stockErr").classList.add("hidden");
    document.getElementById("stockForm").reset();
    document.getElementById("stockPartId").value = String(part.id);
    document.getElementById("stockModalTitle").textContent = "Estoque: " + part.name;
    document.getElementById("stockModal").classList.remove("hidden");
  }

  document.getElementById("loginForm").addEventListener("submit",function(e){
    e.preventDefault();
    var u = document.getElementById("usernameInput").value.trim();
    var p = document.getElementById("passwordInput").value;
    document.getElementById("loginError").classList.add("hidden");
    document.getElementById("loginBtn").disabled = true;
    api("POST","/api/login",{username:u,password:p}).then(function(res){
      session = { token: res.token, user: res.user, isAdmin: !!res.isAdmin };
      document.getElementById("loginView").classList.add("hidden");
      document.getElementById("appView").classList.remove("hidden");
      state.tab = "dashboard";
      renderNav();
      loadSnapshot(true);
    }).catch(function(err){
      showLoginError(err.message || "Falha no login.");
    }).finally(function(){
      document.getElementById("loginBtn").disabled = false;
    });
  });

  document.getElementById("customerForm").addEventListener("submit",function(e){
    e.preventDefault();
    var payload = {
      isCompany: document.getElementById("custType").value === "true",
      name: document.getElementById("custName").value.trim(),
      phone: document.getElementById("custPhone").value.trim(),
      document: document.getElementById("custDoc").value.trim(),
      email: document.getElementById("custEmail").value.trim(),
      address: document.getElementById("custAddr").value.trim()
    };
    api("POST","/api/customers",payload).then(function(){
      document.getElementById("customerModal").classList.add("hidden");
      showToast("Cliente salvo com sucesso.");
      loadSnapshot(true);
    }).catch(function(err){
      var box = document.getElementById("custErr");
      box.textContent = err.message;
      box.classList.remove("hidden");
    });
  });

  document.getElementById("stockForm").addEventListener("submit",function(e){
    e.preventDefault();
    var payload = {
      partId: Number(document.getElementById("stockPartId").value),
      type: document.getElementById("stockType").value,
      quantity: Number(document.getElementById("stockQty").value),
      note: document.getElementById("stockNote").value.trim()
    };
    api("POST","/api/stock/move",payload).then(function(){
      document.getElementById("stockModal").classList.add("hidden");
      showToast("Estoque atualizado.");
      loadSnapshot(true);
    }).catch(function(err){
      var box = document.getElementById("stockErr");
      box.textContent = err.message;
      box.classList.remove("hidden");
    });
  });

  document.getElementById("closeCustModal").addEventListener("click",function(){
    document.getElementById("customerModal").classList.add("hidden");
  });
  document.getElementById("closeStockModal").addEventListener("click",function(){
    document.getElementById("stockModal").classList.add("hidden");
  });
  document.getElementById("refreshBtn").addEventListener("click",function(){ loadSnapshot(false); });
  document.getElementById("logoutBtn").addEventListener("click",function(){ doLogout(false); });
  function toggleTheme(){ document.body.classList.toggle("light"); }
  document.getElementById("themeBtnSide").addEventListener("click",toggleTheme);
  document.getElementById("themeBtnTop").addEventListener("click",toggleTheme);
})();
</script>
</body>
</html>"""
  }

  private fun escapeHtml(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
      when (ch) {
        '&' -> append("&amp;")
        '<' -> append("&lt;")
        '>' -> append("&gt;")
        '"' -> append("&quot;")
        '\'' -> append("&#39;")
        else -> append(ch)
      }
    }
  }
}
