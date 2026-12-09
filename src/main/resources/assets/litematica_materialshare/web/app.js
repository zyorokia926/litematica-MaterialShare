"use strict";
// The read-only progress page of Litematica MaterialShare. Everything is built with textContent (never HTML from data).
(function () {
  var JA = (navigator.language || "").toLowerCase().indexOf("ja") === 0;
  var T = JA ? {
    loading: "読み込み中…", nokey: "リンクの合言葉がありません。ゲームで /materialshare web と打って、出たリンクを開いてください。",
    badkey: "このリンクは使えません(作り直された可能性があります)。ゲームで /materialshare web と打って、新しいリンクを開いてください。",
    offline: "サーバーにつながりません。あとで自動で読み直します。", none: "あなたが参加している設計図はありません。",
    updated: "更新", viewer: "見ている人", admin: "(管理者: すべての設計図)", archived: "アーカイブ済み",
    total: "全体", zones: "ゾーン", layers: "段", items: "素材", people: "人ごと", all: "すべて", missing: "足りない",
    mine: "自分の担当", done: "完了", search: "素材を探す", item: "素材", need: "必要", got: "集めた", who: "担当",
    nobody: "担当なし", placed: "置いた数", collected: "集めた数", kinds: "担当の種類", finished: "完了", share: "割合", priority: "優先",
    lastActive: "最後の操作", eta: "このままだと揃う日", perDay: "1日に", readOnly: "見るだけのページです。30 秒ごとに新しくなります。", target: "目標"
  } : {
    loading: "Loading…", nokey: "This link has no key. Type /materialshare web in the game and open the link it shows.",
    badkey: "This link does not work (it may have been replaced). Type /materialshare web in the game and open the new link.",
    offline: "Cannot reach the server. Trying again by itself.", none: "You take part in no schematic yet.",
    updated: "Updated", viewer: "Viewer", admin: "(operator: every schematic)", archived: "archived",
    total: "Overall", zones: "Zones", layers: "layers", items: "Items", people: "Players", all: "All", missing: "Missing",
    mine: "Mine", done: "Done", search: "Find an item", item: "Item", need: "Needed", got: "Collected", who: "Taken by",
    nobody: "nobody", placed: "Placed", collected: "Collected", kinds: "Items", finished: "Done", share: "Share", priority: "priority",
    lastActive: "Last action", eta: "Complete at this pace", perDay: "a day", readOnly: "Read-only page. Refreshes every 30 seconds.", target: "target"
  };
  document.documentElement.lang = JA ? "ja" : "en";

  var KEY = "materialshare_web_key";
  var m = /[#&]t=([A-Za-z0-9_-]{32})/.exec(location.hash);
  if (m) {
    try { localStorage.setItem(KEY, m[1]); } catch (e) { /* private mode: keep it in memory */ }
    history.replaceState(null, "", location.pathname);
  }
  var key = m ? m[1] : (function () { try { return localStorage.getItem(KEY); } catch (e) { return null; } })();

  var state = { data: null, project: null, filter: "all", query: "" };
  var main = document.getElementById("main");
  var tabs = document.getElementById("tabs");
  var status = document.getElementById("status");
  document.getElementById("foot").textContent = T.readOnly;

  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text !== undefined && text !== null) e.textContent = String(text);
    return e;
  }
  function num(n) { return Number(n).toLocaleString(JA ? "ja-JP" : "en-US"); }
  function pct(a, b) { return b > 0 ? Math.min(100, Math.floor(100 * a / b)) : 100; }
  function bar(a, b) {
    var outer = el("div", "bar"), inner = el("span");
    inner.style.width = pct(a, b) + "%";
    outer.appendChild(inner);
    return outer;
  }
  function time(ms) { return ms > 0 ? new Date(ms).toLocaleString(JA ? "ja-JP" : "en-US") : "-"; }
  function message(text, cls) { main.replaceChildren(el("div", "card " + (cls || ""), text)); }

  function load() {
    if (!key) { message(T.nokey, "error"); return; }
    fetch("/api/data", { headers: { "X-MS-Token": key }, cache: "no-store" }).then(function (r) {
      if (r.status === 401) { throw new Error("key"); }
      if (!r.ok) { throw new Error("http"); }
      return r.json();
    }).then(function (data) {
      state.data = data;
      render();
    }).catch(function (e) {
      if (e.message === "key") { message(T.badkey, "error"); return; }
      status.textContent = T.offline;
      status.className = "error";
    });
  }

  function render() {
    var d = state.data;
    status.className = "muted";
    status.textContent = T.viewer + ": " + d.viewer + (d.admin ? " " + T.admin : "") + " · " + T.updated + " " + time(d.time);
    var list = d.projects.slice().sort(function (a, b) { return (a.archived - b.archived) || (b.lastActive - a.lastActive); });
    if (!list.length) { tabs.replaceChildren(); message(T.none); return; }
    if (!state.project || !list.some(function (p) { return p.name === state.project; })) state.project = list[0].name;
    tabs.replaceChildren();
    list.forEach(function (p) {
      var b = el("button", p.name === state.project ? "on" : "", p.name + (p.archived ? " (" + T.archived + ")" : ""));
      b.addEventListener("click", function () { state.project = p.name; render(); });
      tabs.appendChild(b);
    });
    var p = list.filter(function (x) { return x.name === state.project; })[0];
    var out = [];

    var head = el("div", "card");
    var row = el("div", "row");
    row.appendChild(el("h2", "", p.name));
    row.appendChild(el("span", "big", pct(p.collected, p.required) + "%"));
    head.appendChild(row);
    head.appendChild(bar(p.collected, p.required));
    head.appendChild(el("div", "muted", T.total + ": " + num(Math.min(p.collected, p.required)) + " / " + num(p.required)
      + " · " + T.lastActive + ": " + time(p.lastActive)
      + (p.placed > 0 ? " · " + T.placed + ": " + num(p.placed) + " (" + pct(p.placed, p.required) + "%)" : "")));
    if (p.etaAt > 0) {
      head.appendChild(el("div", "muted", T.eta + ": " + new Date(p.etaAt).toLocaleDateString(JA ? "ja-JP" : "en-US")
        + " (" + (JA ? T.perDay + " " + num(p.etaPerDay) : num(p.etaPerDay) + " " + T.perDay) + ")"));
    }
    if (p.note) head.appendChild(el("div", "", p.note));
    out.push(head);

    if (p.zones.length) {
      var zc = el("div", "card");
      zc.appendChild(el("h2", "", T.zones));
      p.zones.forEach(function (z) {
        var r = el("div", "row");
        r.appendChild(el("span", "", z.name + " (" + z.from + "–" + z.to + " " + T.layers + ")"));
        r.appendChild(el("span", "", pct(z.collected, z.required) + "%"));
        zc.appendChild(r);
        zc.appendChild(bar(z.collected, z.required));
      });
      out.push(zc);
    }

    var ic = el("div", "card");
    ic.appendChild(el("h2", "", T.items));
    var filters = el("div", "filters");
    [["all", T.all], ["missing", T.missing], ["mine", T.mine], ["done", T.done]].forEach(function (f) {
      var b = el("button", state.filter === f[0] ? "on" : "", f[1]);
      b.addEventListener("click", function () { state.filter = f[0]; render(); });
      filters.appendChild(b);
    });
    ic.appendChild(filters);
    var search = el("input");
    search.type = "search";
    search.placeholder = T.search;
    search.value = state.query;
    ic.appendChild(search);
    var table = el("table");
    var hr = el("tr");
    [T.item, T.need, T.got, T.who].forEach(function (h, i) { hr.appendChild(el("th", i === 1 || i === 2 ? "n" : "", h)); });
    var thead = el("thead"); thead.appendChild(hr); table.appendChild(thead);
    var tbody = el("tbody");
    table.appendChild(tbody);
    function fill() {
      var q = state.query.toLowerCase();
      var items = p.items.filter(function (i) {
        var done = i.collected >= i.required;
        if (state.filter === "missing" && done) return false;
        if (state.filter === "done" && !done) return false;
        if (state.filter === "mine" && !i.mine) return false;
        return !q || i.name.toLowerCase().indexOf(q) >= 0 || i.id.toLowerCase().indexOf(q) >= 0;
      }).sort(function (a, b) {
        return (b.priority - a.priority) || ((a.collected >= a.required) - (b.collected >= b.required))
          || ((b.required - b.collected) - (a.required - a.collected));
      });
      tbody.replaceChildren();
      items.forEach(function (i) {
        var tr = el("tr");
        var name = el("td", i.mine ? "mine" : "", i.name);
        if (i.priority) name.appendChild(el("span", "pill todo", T.priority));
        tr.appendChild(name);
        tr.appendChild(el("td", "n", num(i.required)));
        tr.appendChild(el("td", "n " + (i.collected >= i.required ? "done" : "todo"), num(i.collected)));
        var who = el("td");
        if (!i.people.length) who.appendChild(el("span", "muted", T.nobody));
        i.people.forEach(function (w) {
          who.appendChild(el("span", "pill", w.name + " " + num(w.collected) + (w.target > 0 ? " / " + num(w.target) : "")));
        });
        tr.appendChild(who);
        tbody.appendChild(tr);
      });
    }
    search.addEventListener("input", function () { state.query = search.value; fill(); });
    fill();
    ic.appendChild(table);
    out.push(ic);

    if (p.people.length) {
      var pc = el("div", "card");
      pc.appendChild(el("h2", "", T.people));
      var pt = el("table");
      var ph = el("tr");
      ["", T.collected, T.kinds, T.finished, T.share].forEach(function (h, i) { ph.appendChild(el("th", i ? "n" : "", h)); });
      pt.appendChild(ph);
      p.people.forEach(function (s) {
        var tr = el("tr");
        tr.appendChild(el("td", "", s.name));
        tr.appendChild(el("td", "n", num(s.collected)));
        tr.appendChild(el("td", "n", num(s.items)));
        tr.appendChild(el("td", "n", num(s.done)));
        tr.appendChild(el("td", "n", s.share + "%"));
        pt.appendChild(tr);
      });
      pc.appendChild(pt);
      out.push(pc);
    }
    main.replaceChildren.apply(main, out);
  }

  message(T.loading);
  load();
  setInterval(function () { if (!document.hidden) load(); }, 30000);
})();
