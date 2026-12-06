(function () {
'use strict';
var E = window.ENTRIES || [], META = window.DATA_META || {}, BY = {};
E.forEach(function (e) { BY[e.id] = e; e._h = [e.t.toLowerCase(), e.c.toLowerCase(), [e.f, e.e, e.n, e.u, e.gw, e.d || '', e.s, (e.m || []).join(' '), e.src.map(function (s) { return s[0] + ' ' + s[2] + ' ' + s[3]; }).join(' ')].join(' ').toLowerCase()]; });
var AREAS = [
  ['body', 'Body', 'Sleep, exercise, nutrition, stress, substances, ageing'],
  ['mind', 'Mind', 'Mood, anxiety, treatments and wellbeing'],
  ['think', 'Thinking', 'Learning, memory, judgement and decisions'],
  ['act', 'Behaviour', 'Habits, planning and behaviour change'],
  ['people', 'People', 'Relationships, influence, personality and ability'],
  ['evidence', 'Reading evidence', 'How studies mislead and how to read them'],
  ['revised', 'Revised findings', 'Failed replications, shrunken effects and myths']
];
var AN = {}; AREAS.forEach(function (a) { AN[a[0]] = a; });
var GR = {
  A: ['Strong', 'Meta-analyses, large preregistered replications or large trials agree.'],
  B: ['Moderate', 'Good evidence with real limits: observational, short, unblinded or heterogeneous.'],
  C: ['Limited', 'Few or small studies, or a model-based estimate. Provisional.'],
  D: ['Contested', 'Qualified researchers disagree, or the evidence conflicts.']
};
var DAY = 864e5, RATE = ['Forgot', 'Partly', 'Recalled'];
var $ = function (s) { return document.querySelector(s); };
var view = $('#view'), top = $('#top'), app = $('#app'), root = document.documentElement;
var hostTheme = root.getAttribute('data-theme');
var IC = {
  back: '<svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7"/></svg>',
  save: '<svg viewBox="0 0 24 24"><path d="M6.5 4h11a.5.5 0 0 1 .5.5V20l-6-3.8L6 20V4.5a.5.5 0 0 1 .5-.5z"/></svg>',
  read: '<svg viewBox="0 0 24 24"><path d="M12 6.5C10 5 7.5 4.6 4 5v13c3.5-.4 6 0 8 1.5 2-1.5 4.5-1.9 8-1.5V5c-3.5-.4-6 0-8 1.5zM12 6.5V19.500"/></svg>',
  x: '<svg viewBox="0 0 24 24"><path d="M6 6l12 12M18 6 6 18"/></svg>',
  chev: '<svg class="chev" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg>'
};
function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
var MON = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
function fmtDate(t) { var d = new Date(t); return d.getDate() + ' ' + MON[d.getMonth()] + ' ' + d.getFullYear(); }
function fmtTime(t) { var d = new Date(t); return ('0' + d.getHours()).slice(-2) + ':' + ('0' + d.getMinutes()).slice(-2); }
function iso(t) { var d = new Date(t); return d.getFullYear() + '-' + ('0' + (d.getMonth() + 1)).slice(-2) + '-' + ('0' + d.getDate()).slice(-2); }
function dayStart(t) { var d = new Date(t); d.setHours(4, 0, 0, 0); if (d.getTime() > t) d.setDate(d.getDate() - 1); return d.getTime(); }
function relDay(t) { var n = Math.round((dayStart(t) - dayStart(Date.now())) / DAY); return n <= 0 ? 'today' : n === 1 ? 'tomorrow' : 'in ' + n + ' days'; }

/* ---------- state kept on this device ---------- */
var KEY = 'evidence-ledger.v1';
function blank() { return { v: 1, saved: {}, seen: {}, done: {}, cards: {}, log: [], last: null, prefs: { theme: 'system', size: 18 } }; }
function adopt(o) {
  var b = blank(); if (!o || typeof o !== 'object') return b;
  ['saved', 'seen', 'done', 'cards'].forEach(function (k) { if (o[k] && typeof o[k] === 'object' && !Array.isArray(o[k])) b[k] = o[k]; });
  if (Array.isArray(o.log)) b.log = o.log.slice(-3000);
  if (o.prefs) { if (/^(system|light|dark)$/.test(o.prefs.theme)) b.prefs.theme = o.prefs.theme; var z = +o.prefs.size; if (z >= 15 && z <= 24) b.prefs.size = z; }
  if (typeof o.last === 'string') b.last = o.last;
  return b;
}
var S = blank(), storageOK = true;
try { var raw = localStorage.getItem(KEY); if (raw) S = adopt(JSON.parse(raw)); } catch (e) { storageOK = false; }
function persist() { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) { storageOK = false; } }
function logEvent(k, id, r, q) { var o = { t: Date.now(), k: k, id: id }; if (r != null) { o.r = r; o.q = q; } S.log.push(o); if (S.log.length > 3000) S.log = S.log.slice(-3000); }

function applyPrefs() {
  var t = S.prefs.theme, sys = hostTheme;
  try { if (window.AndroidBridge && AndroidBridge.isNight) sys = AndroidBridge.isNight() ? 'dark' : 'light'; } catch (e) {}
  if (t === 'system') { if (sys) root.setAttribute('data-theme', sys); else root.removeAttribute('data-theme'); }
  else root.setAttribute('data-theme', t);
  root.style.setProperty('--read', S.prefs.size + 'px');
  var dark = t === 'dark' || (t === 'system' && (sys ? sys === 'dark' : !!(window.matchMedia && matchMedia('(prefers-color-scheme: dark)').matches)));
  try { if (window.AndroidBridge && AndroidBridge.setBars) AndroidBridge.setBars(dark); } catch (e) {}
}
try { matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyPrefs); } catch (e) {}

/* ---------- spaced review ---------- */
function cardKey(id, i) { return id + '|' + i; }
function rate(key, r) {
  var now = Date.now(), c = S.cards[key] || { ivl: 0, reps: 0, lapses: 0 };
  if (r === 0) { c.ivl = 0; c.lapses = (c.lapses || 0) + 1; c.due = now + 10 * 60e3; }
  else {
    if (r === 1) c.ivl = Math.max(1, Math.round(c.ivl * 1.2));
    else c.ivl = c.ivl < 1 ? 1 : c.ivl < 2 ? 3 : Math.min(365, Math.round(c.ivl * 2.3));
    c.due = dayStart(now) + c.ivl * DAY;
  }
  c.reps = (c.reps || 0) + 1; c.last = now; S.cards[key] = c;
  var p = key.split('|'); logEvent('rev', p[0], r, +p[1]); persist();
}
function dueKeys() {
  var now = Date.now();
  return Object.keys(S.cards).filter(function (k) { var p = k.split('|'); return BY[p[0]] && BY[p[0]].q[+p[1]] && S.cards[k].due <= now; })
    .sort(function (a, b) { return S.cards[a].due - S.cards[b].due; });
}
function nextDue() { var m = Infinity; Object.keys(S.cards).forEach(function (k) { if (BY[k.split('|')[0]] && S.cards[k].due < m) m = S.cards[k].due; }); return m; }
function markDone(id) {
  var now = Date.now(); S.done[id] = now;
  BY[id].q.forEach(function (_, i) { var k = cardKey(id, i); if (!S.cards[k]) S.cards[k] = { ivl: 0, reps: 0, lapses: 0, due: dayStart(now) + DAY }; });
  logEvent('read', id); persist();
}
function cardCount() { return Object.keys(S.cards).filter(function (k) { return BY[k.split('|')[0]]; }).length; }
function doneCount() { return Object.keys(S.done).filter(function (k) { return BY[k]; }).length; }

/* ---------- small pieces ---------- */
function gpill(g, mini) { return '<span class="g g' + g + (mini ? ' mini' : '') + '" title="Evidence grade ' + g + ': ' + GR[g][0] + '"><b>' + g + '</b><span>' + GR[g][0] + '</span></span>'; }
function item(e, hl) {
  return '<a class="item" href="#e-' + e.id + '"><div class="grow"><h3>' + esc(e.t) + '</h3><p>' + (hl || esc(e.c)) + '</p><div class="sub">' + gpill(e.g) +
    (e.v ? '<span class="tag v">' + esc(e.v) + '</span>' : '') + '<span>' + esc(AN[e.a][1]) + ' · ' + esc(e.s) + '</span>' +
    (S.done[e.id] ? '<span class="tag done">Studied</span>' : '') + (S.saved[e.id] ? '<span class="tag">Saved</span>' : '') + '</div></div>' + IC.chev + '</a>';
}
function list(arr) { return '<div class="list">' + arr.map(function (e) { return item(e); }).join('') + '</div>'; }
function navRow(href, title, sub) { return '<a class="item" href="' + href + '"><div class="grow"><h3>' + esc(title) + '</h3>' + (sub ? '<p>' + esc(sub) + '</p>' : '') + '</div>' + IC.chev + '</a>'; }
function setTop(title, back, actions) {
  top.className = back ? 'sub' : '';
  top.innerHTML = (back ? '<button class="icon" data-a="back" data-fb="' + back + '" aria-label="Back">' + IC.back + '</button>' : '') + '<h1>' + esc(title) + '</h1>' + (actions || '');
}
var toastT;
function toast(msg) { var o = $('.toast'); if (o) o.remove(); var d = document.createElement('div'); d.className = 'toast'; d.setAttribute('role', 'status'); d.textContent = msg; document.body.appendChild(d); clearTimeout(toastT); toastT = setTimeout(function () { d.remove(); }, 2800); }
function inArea(e, k) { return k === 'all' || e.a === k || e.x === k; }

/* ---------- statistics helpers ---------- */
function erf(x) { var s = x < 0 ? -1 : 1; x = Math.abs(x); var t = 1 / (1 + 0.3275911 * x); return s * (1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * Math.exp(-x * x)); }
function Phi(x) { return 0.5 * (1 + erf(x / Math.SQRT2)); }
function pct(x) { return (100 * x).toFixed(x > 0.995 || x < 0.005 ? 1 : 0) + '%'; }
function curves(d) {
  var W = 320, H = 92, x0 = -3.3, x1 = 3.3 + Math.max(d, 0), sx = W / (x1 - x0), pk = 0.3989, sy = (H - 8) / pk;
  function path(mu) { var p = '', i, x, y; for (i = 0; i <= 80; i++) { x = x0 + (x1 - x0) * i / 80; y = Math.exp(-0.5 * (x - mu) * (x - mu)) * pk; p += (i ? 'L' : 'M') + ((x - x0) * sx).toFixed(1) + ' ' + (H - y * sy).toFixed(1); } return p + 'L' + W + ' ' + H + 'L0 ' + H + 'Z'; }
  return '<svg viewBox="0 0 ' + W + ' ' + (H + 2) + '" role="img" aria-label="Two overlapping normal distributions separated by ' + d + ' standard deviations"><path d="' + path(0) + '" style="fill:var(--line);stroke:var(--faint);stroke-width:1.2"/><path d="' + path(d) + '" style="fill:var(--accent-soft);fill-opacity:.8;stroke:var(--accent);stroke-width:1.6"/></svg>';
}
function esBlock(d, label) {
  var cl = Phi(d / Math.SQRT2), u3 = Phi(d), ov = 2 * Phi(-Math.abs(d) / 2), r = d / Math.sqrt(d * d + 4);
  return '<div class="es">' + curves(d) + '<dl><dt>' + esc(label) + '</dt><dd>standardised mean difference between the two groups</dd>' +
    '<dt>' + pct(cl) + '</dt><dd>chance that a random person from one group scores beyond a random person from the other (50% means no difference)</dd>' +
    '<dt>' + pct(u3) + '</dt><dd>of one group lies beyond the other group\'s average</dd>' +
    '<dt>' + pct(ov) + '</dt><dd>overlap of the two distributions</dd>' +
    '<dt>r = ' + r.toFixed(2) + '</dt><dd>the same effect as a correlation (equal group sizes)</dd></dl></div>';
}

/* ---------- views ---------- */
var areaFilter = 'all', query = '', openQ = {}, revOpen = false, eraseArmed = false;

function vToday() {
  setTop('Evidence Ledger');
  var due = dueKeys().length, cards = cardCount(), h = '<div class="stack">';
  if (!storageOK) h += '<div class="card"><h2>Progress cannot be stored here</h2><p>This browser blocks on-device storage for the page. Reading works; saved entries and reviews will be lost when you close it.</p></div>';
  h += '<div class="card">';
  if (due) h += '<h2>' + due + (due === 1 ? ' question is' : ' questions are') + ' due</h2><p>Recall each answer before you reveal it. That effort is what makes it stick.</p><div class="btns" style="margin-top:12px"><a class="btn primary" href="#review">Start review</a></div>';
  else if (cards) h += '<h2>Nothing is due</h2><p>' + cards + ' questions are scheduled. The next one comes back ' + relDay(nextDue()) + '.</p>';
  else h += '<h2>How this works</h2><p>Read an entry, then mark it as studied. Its questions return after one day, then three, then a week, and so on, for as long as you keep recalling them.</p><div class="btns" style="margin-top:12px"><a class="btn primary" href="#browse">Choose an area</a><a class="btn" href="#about">How entries are graded</a></div>';
  h += '</div>';
  if (S.last && BY[S.last] && !S.done[S.last]) h += '<p class="label">Continue reading</p>' + list([BY[S.last]]);
  var sug = suggest(); if (sug.length) h += '<p class="label">Next to read</p>' + list(sug);
  var rec = Object.keys(S.done).filter(function (k) { return BY[k]; }).sort(function (a, b) { return S.done[b] - S.done[a]; }).slice(0, 3).map(function (k) { return BY[k]; });
  if (rec.length) h += '<p class="label">Recently studied</p>' + list(rec);
  h += '<p class="fine" style="text-align:center">' + doneCount() + ' of ' + E.length + ' entries studied · ' + cards + ' questions in review<br>Sources checked ' + fmtDate(META.checked) + ' · <a href="#about">method and limits</a></p></div>';
  return h;
}
function suggest() {
  var day = Math.floor(Date.now() / DAY), out = [];
  var order = AREAS.map(function (a) { var all = E.filter(function (e) { return e.a === a[0]; }), left = all.filter(function (e) { return !S.done[e.id] && e.id !== S.last; }); return { left: left, frac: all.length ? 1 - left.length / all.length : 1 }; })
    .filter(function (o) { return o.left.length; }).sort(function (a, b) { return a.frac - b.frac; });
  order.slice(0, 3).forEach(function (o, i) { out.push(o.left[(day + i * 3) % o.left.length]); });
  return out;
}
function vBrowse() {
  setTop('Browse');
  var h = '<div class="stack"><div class="areas">';
  AREAS.forEach(function (a) {
    var all = E.filter(function (e) { return e.a === a[0]; }), dn = all.filter(function (e) { return S.done[e.id]; }).length;
    h += '<a class="area" href="#area-' + a[0] + '"><h3>' + esc(a[1]) + '</h3><p>' + esc(a[2]) + '</p><span class="n">' + all.length + ' entries' + (dn ? ' · ' + dn + ' studied' : '') + '</span><span class="bar"><i style="width:' + (all.length ? 100 * dn / all.length : 0) + '%"></i></span></a>';
  });
  h += '<a class="area wide" href="#area-all"><h3>All ' + E.length + ' entries</h3><span class="n">Filter by evidence grade</span></a></div>';
  h += '<p class="label">Evidence grades</p><div class="list">' + Object.keys(GR).map(function (g) { return '<div class="item">' + gpill(g) + '<div class="grow"><p style="margin:0;-webkit-line-clamp:4">' + esc(GR[g][1]) + '</p></div></div>'; }).join('') + '</div></div>';
  return h;
}
function vArea(k) {
  if (k !== 'all' && !AN[k]) return vBrowse();
  setTop(k === 'all' ? 'All entries' : AN[k][1], 'browse');
  var pool = E.filter(function (e) { return inArea(e, k); });
  var h = '<div class="chips" role="group" aria-label="Filter by grade">' + ['all', 'A', 'B', 'C', 'D'].map(function (g) {
    var n = g === 'all' ? pool.length : pool.filter(function (e) { return e.g === g; }).length;
    return '<button class="chip' + (areaFilter === g ? ' on' : '') + '" data-a="chip" data-g="' + g + '">' + (g === 'all' ? 'All' : g + ' · ' + GR[g][0]) + ' ' + n + '</button>';
  }).join('') + '</div>';
  var shown = pool.filter(function (e) { return areaFilter === 'all' || e.g === areaFilter; });
  if (!shown.length) return h + '<p class="empty">No entries with this grade here.</p>';
  var groups = {}, order = [];
  shown.forEach(function (e) { var s = k === 'all' ? AN[e.a][1] : (e.a === k ? e.s : 'From revised findings'); if (!groups[s]) { groups[s] = []; order.push(s); } groups[s].push(e); });
  h += '<div class="stack">' + order.map(function (s) { return '<p class="label">' + esc(s) + '</p>' + list(groups[s]); }).join('') + '</div>';
  return h;
}
function runSearch(q) {
  var toks = q.toLowerCase().split(/\s+/).filter(function (t) { return t.length > 1; });
  if (!toks.length) return null;
  var res = [];
  E.forEach(function (e) {
    var score = 0, ok = toks.every(function (t) { var s = 0; if (e._h[0].indexOf(t) >= 0) s += 6; if (e._h[1].indexOf(t) >= 0) s += 3; if (e._h[2].indexOf(t) >= 0) s += 1; score += s; return s > 0; });
    if (ok) res.push([score, e]);
  });
  res.sort(function (a, b) { return b[0] - a[0]; });
  return res.slice(0, 40).map(function (r) { return [r[1], snippet(r[1], toks)]; });
}
function snippet(e, toks) {
  var fields = [e.c, e.f, e.e, e.n, e.u, e.d || '', (e.m || []).join(' '), e.src.map(function (s) { return s[0] + ' (' + s[1] + ') ' + s[3]; }).join('; ')], txt = e.c, at = -1, i, j, p;
  for (i = 0; i < fields.length && at < 0; i++) for (j = 0; j < toks.length; j++) { p = fields[i].toLowerCase().indexOf(toks[j]); if (p >= 0) { txt = fields[i]; at = p; break; } }
  var a = Math.max(0, at - 50), b = Math.min(txt.length, a + 150), s = (a ? '…' : '') + txt.slice(a, b) + (b < txt.length ? '…' : '');
  var re = new RegExp('(' + toks.map(function (t) { return t.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'); }).join('|') + ')', 'ig');
  return esc(s).replace(re, '<mark>$1</mark>');
}
function resultsHTML() {
  var r = runSearch(query);
  if (r === null) return '<p class="empty">Search titles, claims, findings, misreadings and authors.<br>Try: sleep, placebo, replication, Kahneman.</p>';
  if (!r.length) return '<p class="empty">Nothing matches “' + esc(query) + '”. Only verified entries are included, so many topics are still missing.</p>';
  return '<p class="count">' + r.length + (r.length === 1 ? ' entry' : ' entries') + '</p><div class="list">' + r.map(function (x) { return item(x[0], x[1]); }).join('') + '</div>';
}
function vSearch() {
  setTop('Search');
  return '<div class="stack"><div class="search"><input id="q" type="search" inputmode="search" autocomplete="off" autocapitalize="off" spellcheck="false" placeholder="Search all entries" aria-label="Search all entries" value="' + esc(query) + '"><button class="icon" data-a="clear" aria-label="Clear search">' + IC.x + '</button></div><div id="results">' + resultsHTML() + '</div></div>';
}
function srcHTML(s) {
  var isUrl = /^https?:\/\//.test(s[4]), href = isUrl ? s[4] : 'https://doi.org/' + s[4], lab = isUrl ? s[4].replace(/^https?:\/\/(www\.)?/, '').split('/')[0] : 'doi:' + s[4];
  return '<li>' + (s[0] ? esc(s[0]) + ' ' : '') + '(' + s[1] + '). ' + esc(s[2]) + '. <em>' + esc(s[3]) + '</em>. <a href="' + esc(href) + '" target="_blank" rel="noopener">' + esc(lab) + '</a></li>';
}
function qHTML(e, i) {
  var k = cardKey(e.id, i), c = S.cards[k], open = openQ[k];
  var h = '<div class="q"><p class="qq">' + esc(e.q[i][0]) + '</p>';
  if (!open) h += '<div class="btns"><button class="btn" data-a="show" data-k="' + k + '">Show answer</button></div>';
  else {
    h += '<p class="ans">' + esc(e.q[i][1]) + '</p>';
    if (open === 1) h += '<div class="btns">' + RATE.map(function (r, n) { return '<button class="btn" data-a="rate" data-k="' + k + '" data-r="' + n + '">' + r + '</button>'; }).join('') + '</div>';
  }
  if (c && c.reps) h += '<p class="when">Next review ' + relDay(c.due) + ' · asked ' + c.reps + (c.reps === 1 ? ' time' : ' times') + '</p>';
  else if (c) h += '<p class="when">First review ' + relDay(c.due) + '</p>';
  return h + '</div>';
}
function vEntry(id) {
  var e = BY[id]; if (!e) { setTop('Not found', 'browse'); return '<p class="empty">This entry does not exist in this version.</p>'; }
  setTop('', 'area-' + e.a, '<button class="icon txt" data-a="size" data-d="-1" aria-label="Smaller text">A−</button><button class="icon txt" data-a="size" data-d="1" aria-label="Larger text">A+</button><button class="icon" data-a="read" aria-label="Reading mode">' + IC.read + '</button><button class="icon' + (S.saved[id] ? ' on' : '') + '" data-a="save" data-id="' + id + '" aria-label="' + (S.saved[id] ? 'Remove from saved' : 'Save entry') + '" aria-pressed="' + (!!S.saved[id]) + '">' + IC.save + '</button>');
  var h = '<article class="entry"><p class="crumb"><a href="#area-' + e.a + '">' + esc(AN[e.a][1]) + '</a> · ' + esc(e.s) + '</p><h1>' + esc(e.t) + '</h1><div class="meta">' + gpill(e.g) + (e.v ? '<span class="tag v">' + esc(e.v) + '</span>' : '') + (S.done[id] ? '<span class="tag done">Studied ' + fmtDate(S.done[id]) + '</span>' : '') + '</div>';
  h += '<p class="claim">' + esc(e.c) + '</p>';
  h += '<section><h2>What was studied and found</h2><p>' + esc(e.f) + '</p></section>';
  h += '<section><h2>How strong is the evidence</h2><div class="scale" aria-hidden="true">' + Object.keys(GR).map(function (g) { return '<i class="' + (g === e.g ? 'on g' + g : '') + '">' + g + (g === e.g ? ' · ' + GR[g][0] : '') + '</i>'; }).join('') + '</div><p>' + esc(e.gw) + '</p></section>';
  h += '<section><h2>How big is the effect</h2><p>' + esc(e.e) + '</p>' + (e.es ? esBlock(e.es.v, e.es.k + ' = ' + e.es.v) : '') + '</section>';
  h += '<section><h2>What it does not show</h2><p>' + esc(e.n) + '</p></section>';
  h += '<section><h2>Common misreadings</h2><ul>' + e.m.map(function (m) { return '<li>' + esc(m) + '</li>'; }).join('') + '</ul></section>';
  h += '<section><h2>What you can do with it</h2><p>' + esc(e.u) + '</p></section>';
  if (e.d) h += '<section class="box dis"><h2>Where researchers disagree</h2><p>' + esc(e.d) + '</p></section>';
  if (e.p) h += '<section class="box pro"><h2>When a professional is the right step</h2><p>' + esc(e.p) + '</p></section>';
  h += '<section><h2>Sources</h2><ol class="src">' + e.src.map(srcHTML).join('') + '</ol><p class="fine">Located by web search on ' + fmtDate(META.checked) + '. Figures were taken from the abstract or an institutional summary; full texts were not read.</p></section>';
  h += '<section><h2>Test yourself</h2><p class="fine" style="margin:0 0 4px">Answer from memory first. Your rating sets when the question returns.</p>' + e.q.map(function (_, i) { return qHTML(e, i); }).join('') + '</section>';
  h += '<div class="endbar">' + (S.done[id] ? '<button class="btn" data-a="undone" data-id="' + id + '">Remove from studied</button>' : '<button class="btn primary" data-a="done" data-id="' + id + '">Mark as studied</button>') + '<a class="btn" href="#area-' + e.a + '">More in ' + esc(AN[e.a][1]) + '</a></div></article>';
  return h;
}
function vReview() {
  setTop('Review');
  var due = dueKeys(), cards = cardCount();
  if (!due.length) {
    return '<div class="stack"><div class="card"><h2>' + (cards ? 'Nothing is due' : 'No questions yet') + '</h2><p>' + (cards ? cards + ' questions are scheduled. The next one comes back ' + relDay(nextDue()) + '.' : 'Mark an entry as studied, or rate a question at the end of an entry, and it will appear here when it is due.') + '</p><div class="btns" style="margin-top:12px"><a class="btn primary" href="#browse">Browse entries</a>' + (cards ? '<a class="btn" href="#log">Study log</a>' : '') + '</div></div></div>';
  }
  var k = due[0], p = k.split('|'), e = BY[p[0]], q = e.q[+p[1]], c = S.cards[k];
  var h = '<div class="rev"><p class="count">' + due.length + ' due' + (c.reps ? ' · last interval ' + (c.ivl || 0) + (c.ivl === 1 ? ' day' : ' days') : ' · first review') + '</p><div class="card"><a class="from" href="#e-' + e.id + '">' + esc(e.t) + '</a><p class="qq">' + esc(q[0]) + '</p>';
  if (!revOpen) h += '<div class="btns"><button class="btn primary" data-a="reveal">Show answer</button></div>';
  else h += '<p class="ans">' + esc(q[1]) + '</p><div class="btns">' + RATE.map(function (r, n) { return '<button class="btn' + (n === 2 ? ' primary' : '') + '" data-a="rrate" data-k="' + k + '" data-r="' + n + '">' + r + '</button>'; }).join('') + '</div>';
  return h + '</div><p class="fine">Forgot: returns in ten minutes. Partly: a slightly longer gap. Recalled: the gap roughly doubles.</p></div>';
}
function vLibrary() {
  setTop('Library');
  var sv = Object.keys(S.saved).filter(function (k) { return BY[k]; }).length;
  return '<div class="stack"><div class="list nav">' + navRow('#saved', 'Saved entries', sv ? sv + ' saved' : 'Nothing saved yet') + navRow('#log', 'Study log', S.log.length ? S.log.length + ' events recorded' : 'Empty') + navRow('#tools', 'Calculators', 'Effect sizes, screening tests, relative and absolute risk') + '</div><div class="list nav">' + navRow('#backup', 'Backup and restore', 'Your progress lives on this device only') + navRow('#prefs', 'Appearance', 'Theme and reading size') + navRow('#about', 'Method and limits', 'Grades, verification, what this is not') + '</div></div>';
}
function vSaved() {
  setTop('Saved entries', 'library');
  var arr = Object.keys(S.saved).filter(function (k) { return BY[k]; }).sort(function (a, b) { return S.saved[b] - S.saved[a]; }).map(function (k) { return BY[k]; });
  return arr.length ? list(arr) : '<p class="empty">Use the bookmark at the top of an entry to keep it here.</p>';
}
function vLog() {
  setTop('Study log', 'library');
  if (!S.log.length) return '<p class="empty">Entries you mark as studied and questions you review are recorded here with the date.</p>';
  var h = '', cur = '', rows = S.log.slice(-300).reverse();
  rows.forEach(function (o) {
    var e = BY[o.id]; if (!e) return; var d = fmtDate(o.t);
    if (d !== cur) { h += (cur ? '</div>' : '') + '<p class="day">' + d + '</p><div class="list">'; cur = d; }
    h += '<a class="logrow" href="#e-' + o.id + '"><time>' + fmtTime(o.t) + '</time><span class="grow">' + esc(e.t) + ' <em>· ' + (o.k === 'read' ? 'studied' : 'question ' + ((o.q || 0) + 1) + ', ' + RATE[o.r].toLowerCase()) + '</em></span></a>';
  });
  return '<p class="count">' + doneCount() + ' entries studied · ' + S.log.filter(function (o) { return o.k === 'rev'; }).length + ' answers rated' + (S.log.length > 300 ? ' · showing the latest 300 events' : '') + '</p>' + h + (cur ? '</div>' : '');
}
function num(id, lab, val, step, min, max) { return '<label class="field" for="' + id + '">' + lab + '<input id="' + id + '" type="number" inputmode="decimal" value="' + val + '" step="' + step + '" min="' + min + '" max="' + max + '"></label>'; }
function vTools() {
  setTop('Calculators', 'library');
  return '<div class="stack"><div class="card"><h2>Effect size translator</h2><p>Turn a standardised mean difference (Cohen\'s d, Hedges\' g) into plainer quantities. Assumes two normal distributions with equal spread.</p><div class="fields">' + num('t-d', 'd or g', '0.5', '0.05', '-3', '3') + '</div><div id="o-d"></div></div>' +
    '<div class="card"><h2>What a positive test means</h2><p>Positive predictive value depends on how common the condition is, as much as on the test.</p><div class="fields">' + num('t-prev', 'Prevalence %', '1', '0.1', '0', '100') + num('t-sens', 'Sensitivity %', '90', '1', '0', '100') + num('t-spec', 'Specificity %', '91', '1', '0', '100') + '</div><div id="o-ppv" class="out"></div></div>' +
    '<div class="card"><h2>Relative and absolute risk</h2><p>A relative risk says little until you know the baseline it multiplies.</p><div class="fields">' + num('t-base', 'Baseline risk %', '2', '0.1', '0', '100') + num('t-rr', 'Relative risk', '1.25', '0.01', '0', '50') + '</div><div id="o-rr" class="out"></div></div></div>';
}
function calc() {
  var el, d, v;
  if ((el = $('#t-d'))) { d = parseFloat(el.value); $('#o-d').innerHTML = isFinite(d) && Math.abs(d) <= 3 ? esBlock(d, 'd = ' + d) + (d ? '<p class="fine">Number needed to treat on the Kraemer and Kupfer conversion: about ' + Math.abs(1 / (2 * Phi(d / Math.SQRT2) - 1)).toFixed(1) + '.</p>' : '') : '<p class="fine">Enter a value between -3 and 3.</p>'; }
  if ((el = $('#t-prev'))) {
    var pv = parseFloat(el.value) / 100, se = parseFloat($('#t-sens').value) / 100, sp = parseFloat($('#t-spec').value) / 100, o = $('#o-ppv');
    if ([pv, se, sp].every(function (x) { return x >= 0 && x <= 1; })) {
      var N = 10000, sick = N * pv, tp = sick * se, fn = sick - tp, fp = (N - sick) * (1 - sp), tn = N - sick - fp, f = function (x) { return Math.round(x).toLocaleString('en-GB'); };
      o.innerHTML = 'Of <b>10,000</b> people tested, <b>' + f(sick) + '</b> have the condition. <b>' + f(tp) + '</b> of them test positive and <b>' + f(fn) + '</b> are missed. Of the <b>' + f(N - sick) + '</b> without it, <b>' + f(fp) + '</b> also test positive.<br><br>A positive result is right <b>' + (tp + fp ? pct(tp / (tp + fp)) : 'n/a') + '</b> of the time (' + f(tp) + ' of ' + f(tp + fp) + '). A negative result is right <b>' + (tn + fn ? (100 * tn / (tn + fn)).toFixed(1) + '%' : 'n/a') + '</b> of the time.';
    } else o.textContent = 'Enter percentages between 0 and 100.';
  }
  if ((el = $('#t-base'))) {
    var b = parseFloat(el.value) / 100, rr = parseFloat($('#t-rr').value), o2 = $('#o-rr');
    if (b >= 0 && b <= 1 && rr >= 0) {
      var nr = Math.min(1, b * rr), diff = nr - b, per = function (x) { return (1000 * x).toFixed(1).replace(/\.0$/, ''); };
      v = 'Out of 1,000 people, <b>' + per(b) + '</b> are affected at baseline and <b>' + per(nr) + '</b> with the exposure: ';
      v += Math.abs(diff) < 1e-9 ? 'no difference.' : '<b>' + per(Math.abs(diff)) + (diff > 0 ? ' more' : ' fewer') + '</b> per 1,000 (' + (Math.abs(diff) * 100).toFixed(2) + ' percentage points). About <b>' + Math.round(1 / Math.abs(diff)).toLocaleString('en-GB') + '</b> people need to be ' + (diff > 0 ? 'exposed for one extra case.' : 'treated to prevent one case.');
      o2.innerHTML = v + '<br><br>The relative change is ' + (rr >= 1 ? '+' : '') + Math.round((rr - 1) * 100) + '%, whatever the baseline.';
    } else o2.textContent = 'Enter a baseline between 0 and 100 and a relative risk of 0 or more.';
  }
}
function vBackup() {
  setTop('Backup and restore', 'library');
  eraseArmed = false;
  return '<div class="stack"><div class="card"><h2>Export</h2><p>Saved entries, the study log and the review schedule are kept on this device and nowhere else. Export them before changing phone or clearing app data.</p><div class="btns" style="margin:12px 0"><button class="btn primary" data-a="savefile">Save backup file</button><button class="btn" data-a="copy">Copy as text</button></div><textarea id="bk-out" readonly aria-label="Backup text">' + esc(JSON.stringify(S)) + '</textarea></div>' +
    '<div class="card"><h2>Restore</h2><p>Choose a backup file or paste backup text. This replaces the progress on this device.</p><div class="btns" style="margin:12px 0"><label class="btn" for="bk-file">Choose file</label><input id="bk-file" type="file" accept=".json,application/json,text/plain" hidden><button class="btn" data-a="restore">Restore from text below</button></div><textarea id="bk-in" placeholder="Paste backup text here" aria-label="Backup text to restore"></textarea></div>' +
    '<div class="card"><h2>Erase progress</h2><p>Removes saved entries, the log and all scheduled reviews from this device. The entries themselves stay.</p><div class="btns" style="margin-top:12px"><button class="btn" data-a="erase" id="erase">Erase all progress</button></div></div></div>';
}
function vPrefs() {
  setTop('Appearance', 'library');
  return '<div class="stack"><div class="card"><h2>Theme</h2><div class="seg" style="margin-top:10px">' + ['system', 'light', 'dark'].map(function (t) { return '<button data-a="theme" data-t="' + t + '" class="' + (S.prefs.theme === t ? 'on' : '') + '">' + t.charAt(0).toUpperCase() + t.slice(1) + '</button>'; }).join('') + '</div></div><div class="card"><h2>Reading size</h2><div class="row" style="margin-top:10px"><button class="btn" data-a="size" data-d="-1" aria-label="Smaller text">A−</button><span class="grow" style="text-align:center;font-variant-numeric:tabular-nums">' + S.prefs.size + ' px</span><button class="btn" data-a="size" data-d="1" aria-label="Larger text">A+</button></div><p style="font-family:var(--serif);font-size:var(--read);line-height:1.55;color:var(--ink);margin-top:14px">Trying to recall material from memory produces better long-term retention than spending the same time re-reading it.</p></div></div>';
}
function vAbout() {
  setTop('Method and limits', 'library');
  var bg = {}; E.forEach(function (e) { bg[e.g] = (bg[e.g] || 0) + 1; });
  return '<div class="prose"><h2 style="margin-top:0">What this is</h2><p>A reference and study tool on findings about health, the mind, thinking, behaviour and social life, with a statement of how far each can be trusted. It holds ' + E.length + ' entries and ' + E.reduce(function (n, e) { return n + e.src.length; }, 0) + ' sources.</p>' +
    '<h2>What it is not</h2><p>Not therapy, diagnosis or medical advice. Nothing here assesses you. Where a topic is clinical, the entry says when a professional is the right step, and that advice outranks anything you conclude from an average effect.</p>' +
    '<h2>How entries are graded</h2><p>The grade describes confidence in the claim as the entry states it. An entry saying that a famous effect failed to replicate can carry an A.</p><ul>' + Object.keys(GR).map(function (g) { return '<li><b>' + g + ' · ' + GR[g][0] + '</b> (' + (bg[g] || 0) + '). ' + esc(GR[g][1]) + '</li>'; }).join('') + '</ul><p>Order of trust: meta-analyses and systematic reviews, large preregistered replications, large cohorts and randomised trials, then single studies. Journal or university prestige plays no part.</p>' +
    '<h2>How entries were checked</h2><p>Every source was located by web search on ' + fmtDate(META.checked) + ', and the figures were taken from the abstract, the publisher\'s page or an institutional summary shown in the results. Claims that could not be confirmed that way were left out. Full texts were not read, so details that appear only in the body of a paper may be missing or simplified.</p>' +
    '<h2>Limits you should know</h2><ul><li>One mainly cited source per entry is common. A single meta-analysis can be wrong.</li><li>Effect-size translations assume normal distributions and equal group sizes.</li><li>The selection is one editor\'s choice of what matters. Absence of a topic means nothing about its evidence.</li><li>Science moves. Treat the check date as a best-before date.</li></ul>' +
    '<h2>How it teaches</h2><p>Retrieval practice and spaced review, the two study techniques with the strongest support (see the entries in Thinking). There are no points or streaks.</p>' +
    '<h2>Typefaces</h2><p>Source Serif 4 and Figtree, both under the SIL Open Font License, bundled with the app.</p></div>';
}

/* ---------- router ---------- */
var TABS = { today: 'today', browse: 'browse', search: 'search', review: 'review', library: 'library', saved: 'library', log: 'library', tools: 'library', backup: 'library', prefs: 'library', about: 'library' };
var scr = {}, cur = '', stack = [];
function routeName() { return (location.hash || '#today').slice(1) || 'today'; }
function render(keepScroll) {
  var r = routeName(), y = view.scrollTop, h, tab;
  if (r.indexOf('e-') === 0) { var id = r.slice(2); h = vEntry(id); tab = 'browse'; if (BY[id]) { if (!S.seen[id]) S.seen[id] = Date.now(); S.last = id; persist(); } }
  else if (r.indexOf('area-') === 0) { h = vArea(r.slice(5)); tab = 'browse'; }
  else { var f = { today: vToday, browse: vBrowse, search: vSearch, review: vReview, library: vLibrary, saved: vSaved, log: vLog, tools: vTools, backup: vBackup, prefs: vPrefs, about: vAbout }[r]; if (!f) { r = 'today'; f = vToday; } h = f(); tab = TABS[r]; }
  if (r.indexOf('e-') !== 0) app.classList.remove('reading');
  view.innerHTML = h;
  Array.prototype.forEach.call(document.querySelectorAll('#tabs a'), function (a) { var on = a.getAttribute('data-tab') === tab; a.classList.toggle('on', on); if (on) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current'); });
  var n = dueKeys().length, dot = $('#duedot'); dot.hidden = !n; dot.textContent = n > 99 ? '99+' : n;
  view.scrollTop = keepScroll ? y : (scr[r] || 0);
  if (r === 'tools') calc();
  cur = r;
}
window.addEventListener('hashchange', function () {
  var r = routeName(); scr[cur] = view.scrollTop;
  if (stack.length > 1 && stack[stack.length - 2] === r) stack.pop(); else stack.push(r);
  openQ = {}; revOpen = false;
  if (!(r.indexOf('area-') === 0 && cur.indexOf('e-') === 0)) areaFilter = 'all';
  render(false); view.focus({ preventScroll: true });
});

/* ---------- actions ---------- */
var dl = null;
try { if (window.claude && claude.use) claude.use('downloads').then(function (n) { dl = n; }, function () {}); } catch (e) {}
function restore(text) {
  var o; try { o = JSON.parse(text); } catch (e) { toast('That is not valid backup text.'); return; }
  if (!o || o.v !== 1 || typeof o.cards !== 'object') { toast('This file is not an Evidence Ledger backup.'); return; }
  S = adopt(o); persist(); applyPrefs(); toast('Progress restored.'); render(false);
}
var ACT = {
  back: function (b) { if (stack.length > 1) history.back(); else { stack = []; location.replace('#' + b.getAttribute('data-fb')); } },
  save: function (b) { var id = b.getAttribute('data-id'); if (S.saved[id]) delete S.saved[id]; else S.saved[id] = Date.now(); persist(); toast(S.saved[id] ? 'Saved' : 'Removed from saved'); render(true); },
  read: function () { app.classList.toggle('reading'); },
  size: function (b) { S.prefs.size = Math.max(15, Math.min(24, S.prefs.size + (+b.getAttribute('data-d')))); persist(); applyPrefs(); if (routeName() === 'prefs') render(true); },
  show: function (b) { openQ[b.getAttribute('data-k')] = 1; render(true); },
  rate: function (b) { var k = b.getAttribute('data-k'), r = +b.getAttribute('data-r'); rate(k, r); openQ[k] = 2; toast(r === 0 ? 'Returns in ten minutes' : 'Returns ' + relDay(S.cards[k].due)); render(true); },
  reveal: function () { revOpen = true; render(true); },
  rrate: function (b) { rate(b.getAttribute('data-k'), +b.getAttribute('data-r')); revOpen = false; render(false); view.scrollTop = 0; },
  done: function (b) { markDone(b.getAttribute('data-id')); toast('Studied. Its questions come back tomorrow.'); render(true); },
  undone: function (b) { delete S.done[b.getAttribute('data-id')]; persist(); render(true); },
  chip: function (b) { areaFilter = b.getAttribute('data-g'); render(false); },
  clear: function () { query = ''; render(false); var q = $('#q'); if (q) q.focus(); },
  theme: function (b) { S.prefs.theme = b.getAttribute('data-t'); persist(); applyPrefs(); render(true); },
  copy: function () { var t = $('#bk-out'); t.focus(); t.select(); var ok = function () { toast('Backup text copied'); }, no = function () { toast('Copy was blocked. Select the text and copy it by hand.'); }; try { navigator.clipboard.writeText(t.value).then(ok, function () { try { document.execCommand('copy') ? ok() : no(); } catch (e) { no(); } }); } catch (e) { try { document.execCommand('copy') ? ok() : no(); } catch (e2) { no(); } } },
  savefile: function () {
    var data = JSON.stringify(S), name = 'evidence-ledger-backup-' + iso(Date.now()) + '.json';
    if (window.AndroidBridge && AndroidBridge.saveBackup) { AndroidBridge.saveBackup(name, data); return; }
    if (dl) { dl.save({ filename: name, data: data }).then(function () { toast('Backup saved'); }, function () { toast('The save was declined. Use Copy as text.'); }); return; }
    try { var a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([data], { type: 'application/json' })); a.download = name; document.body.appendChild(a); a.click(); a.remove(); toast('If no file appeared, use Copy as text.'); } catch (e) { toast('Files cannot be saved here. Use Copy as text.'); }
  },
  restore: function () { var t = $('#bk-in').value.trim(); if (!t) { toast('Paste backup text first, or choose a file.'); return; } restore(t); },
  erase: function (b) { if (!eraseArmed) { eraseArmed = true; b.textContent = 'Tap again to erase everything'; b.classList.add('primary'); return; } var p = S.prefs; S = blank(); S.prefs = p; persist(); toast('Progress erased'); render(false); }
};
document.addEventListener('click', function (ev) { var b = ev.target.closest ? ev.target.closest('[data-a]') : null; if (b && ACT[b.getAttribute('data-a')]) { ev.preventDefault(); ACT[b.getAttribute('data-a')](b); } });
document.addEventListener('input', function (ev) {
  var t = ev.target;
  if (t.id === 'q') { query = t.value; $('#results').innerHTML = resultsHTML(); }
  else if (t.id && t.id.indexOf('t-') === 0) calc();
});
document.addEventListener('change', function (ev) { var t = ev.target; if (t.id === 'bk-file' && t.files && t.files[0]) { var fr = new FileReader(); fr.onload = function () { restore(String(fr.result)); }; fr.onerror = function () { toast('The file could not be read.'); }; fr.readAsText(t.files[0]); } });
document.addEventListener('keydown', function (ev) { if (ev.key === 'Escape' && app.classList.contains('reading')) app.classList.remove('reading'); });
window.ledgerNotify = function (msg) { toast(String(msg)); };

stack = [routeName()];
applyPrefs();
if (!E.length) { view.innerHTML = '<p class="empty">The entry data did not load. Reinstall or reload the app.</p>'; }
else render(false);
})();
