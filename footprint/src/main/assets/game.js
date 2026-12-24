'use strict';
const $ = id => document.getElementById(id);
const W = 360, H = 520, FONT = '"Black Han Sans",sans-serif';
const rnd = (a, b) => a + Math.random() * (b - a), pick = a => a[Math.floor(Math.random() * a.length)];
const shuffle = a => { for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
const load = (k, d) => { try { return JSON.parse(localStorage.getItem('jail-' + k)) ?? d; } catch (e) { return d; } };
const save = (k, v) => { try { localStorage.setItem('jail-' + k, JSON.stringify(v)); } catch (e) {} };

/* ---------- 소리와 진동 ---------- */
let ac, sound = load('sound', true), vibe = load('vibe', true);
function wake() { try { ac = ac || new AudioContext(); if (ac.state === 'suspended') ac.resume(); } catch (e) {} }
function tone(f, d = .12, type = 'triangle', v = .15, to) {
  if (!sound || !ac) return;
  const o = ac.createOscillator(), g = ac.createGain(), t = ac.currentTime;
  o.type = type; o.frequency.setValueAtTime(f, t); if (to) o.frequency.exponentialRampToValueAtTime(to, t + d);
  g.gain.setValueAtTime(v, t); g.gain.exponentialRampToValueAtTime(.001, t + d);
  o.connect(g).connect(ac.destination); o.start(); o.stop(t + d);
}
const note = n => tone(262 * 2 ** ([0, 2, 4, 7, 9][n % 5] / 12 + Math.min(3, Math.floor(n / 5))));
function crash(v = .25) {
  if (!sound || !ac) return;
  const n = ac.sampleRate * .3, b = ac.createBuffer(1, n, ac.sampleRate), d = b.getChannelData(0);
  for (let i = 0; i < n; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / n) ** 3;
  const s = ac.createBufferSource(), g = ac.createGain(); s.buffer = b; g.gain.value = v; s.connect(g).connect(ac.destination); s.start();
}
const buzz = ms => { try { vibe && navigator.vibrate && navigator.vibrate(ms); } catch (e) {} };

/* ---------- 파편, 글자, 흔들림 ---------- */
let bits = [], words = [], shake = 0, jobs = [];
function shatter(x, y, color, n = 7, size = 9, force = 170) {
  if (bits.length > 700) return;
  for (let i = 0; i < n; i++) {
    const a = rnd(0, 6.28), v = rnd(.3, 1) * force;
    bits.push({ x: x + rnd(-8, 8), y: y + rnd(-8, 8), vx: Math.cos(a) * v, vy: Math.sin(a) * v - 90, a, va: rnd(-9, 9), s: rnd(.5, 1.2) * size, c: color, t: rnd(.7, 1.2) });
  }
}
const say = (s, x, y, size = 30, c = '#fff') => words.push({ s, x: clamp(x, 60, W - 60), y: Math.max(y, 80), size, c, t: 1 });
const jolt = v => { if (!calm) shake = Math.max(shake, v); };
const later = (t, f) => jobs.push({ t, f });
function guy(c, x, y, s, color, eye) {
  c.fillStyle = color; c.beginPath(); c.roundRect(x - s / 2, y - s / 2, s, s, s * .34); c.fill();
  c.fillStyle = eye; c.beginPath(); c.arc(x - s * .17, y - s * .03, s * .11, 0, 7); c.arc(x + s * .17, y - s * .03, s * .11, 0, 7); c.fill();
}
function text(c, s, x, y, size, color) { c.font = size + 'px ' + FONT; c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillStyle = color; c.fillText(s, x, y); }

/* ---------- 게임 ---------- */
/* 방 모양: 참이면 구멍(부서지지 않는 빈 곳) */
const ROOMS = [
  () => false,
  (x, y) => (x < 2 || x > 6) && (y < 2 || y > 9),
  (x, y) => x > 2 && x < 6 && y > 3 && y < 7,
  (x, y) => (x < 2 || x > 6) && (y === 5 || y === 6),
  (x, y) => (x === 2 || x === 6) && (y === 2 || y === 3 || y === 8 || y === 9),
  (x, y) => (y === 3 && x < 4) || (y === 7 && x > 4)
];
const stars = load('stars', {});
const trail = {
  CW: 9, CH: 12, S: 40,
  init(s) {
    this.total = Math.min(14, 3 + Math.floor(s * .6));
    const N = this.CW * this.CH, room = ROOMS[s < 3 ? 0 : (s - 3) % 5 + 1], blocks = Math.min(6, Math.max(0, Math.floor((s - 3) / 2)));
    this.hole = new Set([...Array(N).keys()].filter(k => room(k % this.CW, Math.floor(k / this.CW))));
    this.p = N - 5;
    do {
      this.walls = new Set(this.hole);
      while (this.walls.size < this.hole.size + blocks) { const k = Math.floor(Math.random() * N); if (k !== this.p) this.walls.add(k); }
    } while (this.flood(this.p, this.walls).size < (N - this.hole.size - blocks) * .95);
    this.wet = new Set();
    if (s >= 6) { let k = pick([...this.flood(this.p, this.walls)].filter(k => this.dist(k, this.p) > 3)); for (let i = 0; i < 60 && this.wet.size < 9; i++) { this.wet.add(k); const n = this.nb(k).filter(n => !this.walls.has(n)); if (n.length) k = pick(n); } }
    this.path = [this.p]; this.got = 0; this.steps = 0; this.par = 0; this.item = null; this.items = s >= 10 ? 2 : s >= 4 ? 1 : 0;
    this.undos = 1; this.used = false; this.past = null; this.smash = 0; this.time = 0; [this.vx, this.vy] = this.xy(this.p);
    do { this.key1 = pick([...this.flood(this.p, this.walls)].filter(k => this.dist(k, this.p) > 4)); this.next = this.spawn(this.p, this.key1); } while (this.next == null);
    this.addPar(); this.look();
    hint(s === 4 ? '새 장치! 망치를 밟으면 주변 벽이 바로 부서져요.' : s === 6 ? '새 장치! 물 위를 걸으면 발자국이 벽으로 굳지 않아요.' : s < 3 ? '화면을 밀어 열쇠로 가요. 지나온 길은 벽으로 굳으니, 흐린 다음 열쇠로 갈 길을 남겨 두세요.' : '다음 열쇠가 빨갛게 떨리면 길이 막힌 거예요. 온 길로 물러나면 돼요.');
  },
  xy(k) { return [k % this.CW * this.S + 20, Math.floor(k / this.CW) * this.S + 60]; },
  dist(a, b) { return Math.abs(a % this.CW - b % this.CW) + Math.abs(Math.floor(a / this.CW) - Math.floor(b / this.CW)); },
  nb(k) { const x = k % this.CW, r = []; if (x) r.push(k - 1); if (x < this.CW - 1) r.push(k + 1); if (k >= this.CW) r.push(k - this.CW); if (k < this.CW * (this.CH - 1)) r.push(k + this.CW); return r; },
  flood(a, walls) { const seen = new Set([a]), q = [a]; while (q.length) for (const n of this.nb(q.pop())) if (!walls.has(n) && !seen.has(n)) { seen.add(n); q.push(n); } return seen; },
  /* 이 길을 걸은 뒤의 벽. 물 위와 마지막 칸은 굳지 않는다 */
  after(path, walls, end) { const w = new Set(walls); for (const k of path) if (k !== end && !this.wet.has(k)) w.add(k); return w; },
  route(a, b, walls, avoid) {
    const cost = new Map([[a, 0]]), from = new Map(), w = new Map(), open = new Set([a]);
    while (open.size) {
      let k, m = Infinity; for (const o of open) if (cost.get(o) < m) { m = cost.get(o); k = o; }
      open.delete(k);
      if (k === b) { const r = [b]; while (r[0] !== a) r.unshift(from.get(r[0])); return r; }
      for (const n of this.nb(k)) {
        if (walls.has(n) || n === avoid) continue;
        if (!w.has(n)) w.set(n, 1 + Math.random() * 1.5);
        const c = m + w.get(n); if (c < (cost.get(n) ?? Infinity)) { cost.set(n, c); from.set(n, k); open.add(n); }
      }
    }
    return null;
  },
  /* a에서 b로 간 뒤에도 c로 갈 수 있는 길 하나를 찾는다 */
  plan(a, b, c, walls, tries = 14, exit) {
    for (let i = 0; i < tries; i++) {
      const r = this.route(a, b, walls, c); if (!r) return null;
      if (c == null) return r;
      const w = this.after(r, walls, b); if (this.flood(b, w).has(c) && (!exit || this.roomy(c, w))) return r;
    }
    return null;
  },
  /* 들어갔다가 다른 쪽으로 나올 수 있는 칸인가 */
  roomy(k, walls) { const n = this.nb(k).filter(n => !walls.has(n)); return n.length > 1 || (n.length === 1 && this.wet.has(n[0])); },
  spawn(a, b, tries = 14) {
    const exit = this.got + 2 < this.total;
    const all = shuffle([...this.flood(a, this.walls)].filter(k => k !== a && k !== b && k !== this.item));
    for (const min of [4, 1]) for (const k of all.filter(k => this.dist(k, b) >= min).slice(0, 30)) if (this.plan(a, b, k, this.walls, tries, exit)) return k;
    return null;
  },
  /* 지금 열쇠로는 이어 갈 수 없지만 자리가 남았으면 열쇠를 옮긴다 */
  move1() {
    const c = shuffle([...this.flood(this.p, this.walls)].filter(k => k !== this.p && k !== this.key1)).sort((a, b) => this.nb(b).filter(n => !this.walls.has(n)).length - this.nb(a).filter(n => !this.walls.has(n)).length).slice(0, 14);
    for (const k of c) { const n = this.spawn(this.p, k, 5); if (n != null) { this.key1 = k; const [x, y] = this.xy(k); shatter(x, y, '#fff04d', 10, 6); say('열쇠가 옮겨 갔어요', 180, 250, 28, '#fff04d'); return n; } }
    return null;
  },
  /* 별 기준: 찾은 길 중 짧은 것에 여유를 더한다 */
  addPar() { let m = Infinity; for (let i = 0; i < 8; i++) { const r = this.plan(this.p, this.key1, this.next, this.walls, 4); if (r) m = Math.min(m, r.length - 1); } this.par += m < Infinity ? Math.ceil(m * 1.25) : 12; },
  walked() { return this.steps + this.path.length - 1; },
  /* 지금 걸은 길 때문에 못 쓰게 된 칸과 막힌 열쇠를 찾는다 */
  look() {
    const now = new Set(this.walls); for (const k of this.path) if (k !== this.p) now.add(k);
    this.live = this.flood(this.p, this.after(this.path, this.walls, this.p));
    const was = this.bad;
    this.bad1 = this.key1 != null && !this.flood(this.p, now).has(this.key1); this.bad2 = this.next != null && !this.live.has(this.next);
    this.bad = this.bad1 || this.bad2; if (this.bad && !was) { tone(180, .18, 'square', .06, 120); buzz(40); }
  },
  go(dx, dy) {
    const x = this.p % this.CW + dx, y = Math.floor(this.p / this.CW) + dy;
    if (x < 0 || y < 0 || x >= this.CW || y >= this.CH) return;
    const k = y * this.CW + x;
    if (this.path[this.path.length - 2] === k) { this.path.pop(); this.p = k; this.look(); return; }
    if (this.walls.has(k) || this.path.includes(k)) { tone(110, .06, 'square', .05); return; }
    this.p = k; this.path.push(k); tone(330 + this.path.length * 12, .05, 'sine', .08);
    if (k === this.item) this.hammer();
    if (k === this.key1) this.take(); else this.look();
  },
  hammer() {
    const cx = this.p % this.CW, cy = Math.floor(this.p / this.CW); let n = 0; this.item = null;
    for (const k of [...this.walls]) if (!this.hole.has(k) && Math.max(Math.abs(k % this.CW - cx), Math.abs(Math.floor(k / this.CW) - cy)) <= 2) { this.walls.delete(k); const [x, y] = this.xy(k); shatter(x, y, '#ffb3d1', 7, 12, 230); n++; }
    const [x, y] = this.xy(this.p); say(n ? '쾅! ' + n + '칸' : '쾅!', x, y - 34, 30 + n, '#fff04d'); crash(.25); jolt(10); buzz(90); note(9);
  },
  take() {
    this.past = { walls: new Set(this.walls), p: this.path[0], got: this.got, steps: this.steps, par: this.par, key1: this.key1, next: this.next, item: this.item, items: this.items };
    this.steps = this.walked(); this.walls = this.after(this.path, this.walls, this.p);
    this.path = [this.p]; this.got++; note(this.got + 2); buzz(20); jolt(3);
    const [x, y] = this.xy(this.p); shatter(x, y, '#fff04d', 10, 6);
    if (this.got === this.total) return this.finish();
    this.key1 = this.next; this.next = null;
    const stuck = (h, m) => { this.look(); lose(h, m, this.undos ? ['한 라운드 되돌리기', () => this.undo()] : null); };
    if (!this.flood(this.p, this.walls).has(this.key1)) return stuck('갇혔어요', '열쇠까지 가는 길이 내 발자국에 막혔어요.');
    if (this.got < this.total - 1) { this.next = this.spawn(this.p, this.key1) ?? this.move1(); if (this.next == null) return stuck('방이 꽉 찼어요', '벽을 따라 바짝 붙어 걸으면 자리를 아낄 수 있어요.'); }
    if (this.items && this.item == null && this.got >= 2 && this.got < this.total - 1) {
      const c = [...this.flood(this.p, this.walls)].filter(k => k !== this.key1 && k !== this.next && this.dist(k, this.p) > 1), near = k => [...this.walls].filter(w => !this.hole.has(w) && this.dist(w, k) <= 3).length;
      if (c.length) { this.item = c.sort((a, b) => near(b) - near(a))[Math.floor(Math.random() * Math.min(6, c.length))]; this.items--; }
    }
    this.addPar(); this.look();
  },
  undo() {
    if (!this.undos || !this.past) { tone(110, .08, 'square', .05); return; }
    Object.assign(this, this.past, { path: [this.past.p], past: null, undos: this.undos - 1, used: true });
    resume(); this.look(); tone(300, .35, 'triangle', .15, 800); say('되돌리기', 180, 250, 36);
  },
  finish() {
    this.key1 = this.item = null; this.look(); this.live = new Set(Array(this.CW * this.CH).keys()); const from = this.p, list = [...this.walls].filter(k => !this.hole.has(k)).sort((a, b) => this.dist(a, from) - this.dist(b, from)), n = list.length, s = stage;
    list.forEach((k, i) => later(.4 + 1.1 * Math.sqrt((i + 1) / n), () => { this.walls.delete(k); this.smash++; const [x, y] = this.xy(k); shatter(x, y, pick(['#ffb3d1', '#ffb3d1', '#fff']), 6, 13, 230); jolt(4 + 8 * i / n); if (i % 3 === 0) { note(i / 3); crash(.12); } }));
    later(1.55, () => { this.smash = 0; say('와장창!', 180, 250, 62, '#fff04d'); jolt(14); crash(.4); buzz(200); });
    const quick = this.steps <= this.par, got = 1 + quick + !this.used;
    if (got > (stars[s] || 0)) { stars[s] = got; save('stars', stars); }
    win('★'.repeat(got) + '☆'.repeat(3 - got) + '\n벽 ' + n + '개를 한 번에 부쉈어요.' + (got === 3 ? ' 완벽해요!' : '\n' + [!quick && this.par + '걸음 안에', this.used && '되돌리기 없이'].filter(Boolean).join(', ') + ' 깨면 별을 더 받아요.'), 2.5);
  },
  step(dt) { this.time += dt; const [x, y] = this.xy(this.p), k = Math.min(1, dt * 22); this.vx += (x - this.vx) * k; this.vy += (y - this.vy) * k; },
  key(c, k, a, bad) { let [x, y] = this.xy(k); if (bad) x += Math.sin(this.time * 40) * 2; c.globalAlpha = bad ? 1 : a; c.strokeStyle = bad ? '#ff5a4d' : '#fff04d'; c.lineWidth = 4; c.lineCap = 'round'; c.beginPath(); c.arc(x, y - 7, 6, 0, 7); c.moveTo(x, y - 1); c.lineTo(x, y + 13); c.moveTo(x, y + 8); c.lineTo(x + 7, y + 8); c.stroke(); c.globalAlpha = 1; },
  draw(c) {
    c.fillStyle = '#1f2ca3'; c.fillRect(0, 0, W, H);
    text(c, '열쇠 ' + this.got + '/' + this.total, 52, 20, 20, '#fff04d');
    text(c, '걸음 ' + this.walked() + '/' + this.par, 168, 20, 20, this.walked() <= this.par ? '#fff' : '#ffb3d1');
    const can = this.undos && this.past; c.globalAlpha = can ? 1 : .35; c.fillStyle = '#fff'; c.beginPath(); c.roundRect(250, 4, 104, 32, 10); c.fill(); text(c, '되돌리기 ' + this.undos, 302, 21, 17, '#1f2ca3'); c.globalAlpha = 1;
    for (let k = 0; k < this.CW * this.CH; k++) {
      if (this.hole.has(k)) continue;
      const [x, y] = this.xy(k), wall = this.walls.has(k), wet = this.wet.has(k);
      c.fillStyle = wall ? '#ffb3d1' : wet ? '#4cc3f5' : '#3a4ce6'; c.globalAlpha = !wall && !this.live.has(k) && !this.path.includes(k) ? .4 : 1; c.beginPath(); c.roundRect(x - 19, y - 19, 38, 38, 7); c.fill();
      if (wall) { c.fillStyle = '#e07fa8'; c.fillRect(x - 15, y + 11, 30, 4); }
      else if (wet) { c.strokeStyle = '#d8f4ff'; c.lineWidth = 2.5; c.beginPath(); for (const d of [-5, 6]) { c.moveTo(x - 10, y + d); c.quadraticCurveTo(x - 5, y + d - 5, x, y + d); c.quadraticCurveTo(x + 5, y + d + 5, x + 10, y + d); } c.stroke(); }
      c.globalAlpha = 1;
    }
    for (let i = 0; i < this.path.length - 1; i++) { const k = this.path[i], [x, y] = this.xy(k); if (this.wet.has(k)) continue; c.fillStyle = 'rgba(255,179,209,.55)'; c.beginPath(); c.roundRect(x - 16, y - 16, 32, 32, 7); c.fill(); }
    if (this.path.length > 1) { c.strokeStyle = 'rgba(255,255,255,.55)'; c.lineWidth = 6; c.lineCap = c.lineJoin = 'round'; c.beginPath(); for (const k of this.path) c.lineTo(...this.xy(k)); c.stroke(); }
    if (this.item != null) { const [x, y] = this.xy(this.item); c.save(); c.translate(x, y); c.rotate(-.5 + Math.sin(this.time * 4) * .2); c.fillStyle = '#ffb066'; c.fillRect(-3, -6, 6, 21); c.fillStyle = '#fff'; c.beginPath(); c.roundRect(-13, -15, 26, 12, 3); c.fill(); c.restore(); }
    if (this.next != null) this.key(c, this.next, .4, this.bad2);
    if (this.key1 != null) this.key(c, this.key1, 1, this.bad1);
    guy(c, this.vx, this.vy, 30, '#fff', this.bad ? '#e3202f' : '#1c1033');
    if (this.smash) { c.lineJoin = 'round'; c.lineWidth = 8; c.strokeStyle = '#1c1033'; c.font = 60 + this.smash + 'px ' + FONT; c.textAlign = 'center'; c.textBaseline = 'middle'; c.strokeText(this.smash, 180, 250); text(c, this.smash, 180, 250, 60 + this.smash, '#fff04d'); }
  },
  down(x, y) { if (y < 40 && x > 246) return this.undo(); this.d = [x, y]; },
  move(x, y) {
    if (!this.d) return;
    for (let i = 0; i < 12 && live; i++) {
      const dx = x - this.d[0], dy = y - this.d[1], T = 28;
      if (Math.max(Math.abs(dx), Math.abs(dy)) < T) break;
      if (Math.abs(dx) > Math.abs(dy)) { this.go(Math.sign(dx), 0); this.d[0] += Math.sign(dx) * T; this.d[1] = y; }
      else { this.go(0, Math.sign(dy)); this.d[1] += Math.sign(dy) * T; this.d[0] = x; }
    }
  },
  up() { this.d = null; },
  press(k) { const m = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[k]; if (m) this.go(...m); }
};

/* ---------- 진행 ---------- */
let open = load('open', 1), stage = open, live = false, playing = false, last = 0;
const cv = $('cv'), cx = cv.getContext('2d');
const hint = s => { $('hint').textContent = s; };
const badge = n => '★'.repeat(n) + '☆'.repeat(3 - n);

function begin() {
  bits = []; words = []; shake = 0; resume();
  trail.init(stage);
  $('stage').textContent = stage + '단계'; $('best').textContent = badge(stars[stage] || 0);
}
function resume() { jobs = []; live = true; $('over').hidden = true; }
function panel(title, msg, button, action, wait, extra) {
  live = false;
  later(wait, () => {
    $('title').textContent = title; $('msg').textContent = msg; $('go').textContent = button; $('go').onclick = action;
    $('extra').hidden = !extra; if (extra) { $('extra').textContent = extra[0]; $('extra').onclick = extra[1]; }
    $('over').hidden = false;
  });
}
function win(msg, wait) {
  if (stage === open) { open++; save('open', open); }
  panel(stage + '단계 클리어', msg, '다음 단계', () => { stage++; begin(); }, wait);
}
function lose(title, msg, extra) { tone(300, .6, 'triangle', .15, 80); jolt(10); buzz(200); panel(title, msg, '다시 도전', begin, .8, extra); }

/* ---------- 화면 ---------- */
function showHome() {
  playing = live = false; jobs = []; $('play').hidden = true; $('home').hidden = false;
  $('start').textContent = open === 1 ? '시작하기' : open + '단계 도전하기';
  const all = Object.values(stars).reduce((a, b) => a + b, 0);
  $('total').textContent = '별 ' + all + '개';
  const n = Math.max(20, Math.ceil((open + 5) / 5) * 5);
  $('map').innerHTML = Array.from({ length: n }, (_, i) => i + 1).map(k => '<button data-k="' + k + '"' + (k > open ? ' disabled' : '') + (k === open ? ' class="now"' : '') + ' aria-label="' + k + '단계' + (k > open ? ', 잠김' : ', 별 ' + (stars[k] || 0) + '개') + '"><b>' + k + '</b><i>' + (k < open ? badge(stars[k] || 0) : '') + '</i></button>').join('');
  const now = $('map').querySelector('.now'); now.scrollIntoView({ block: 'nearest' });
}
function play(k) { stage = k; playing = true; $('home').hidden = true; $('play').hidden = false; begin(); fit(); }
/* 안드로이드 뒤로 가기: 닫을 게 있으면 true */
window.goBack = () => { if (!playing) return false; showHome(); return true; };

function fit() { const w = Math.round(cv.clientWidth * (devicePixelRatio || 1)); if (w && cv.width !== w) { cv.width = w; cv.height = Math.round(w * H / W); } }
function frame(now) {
  requestAnimationFrame(frame);
  const dt = Math.min(.04, (now - last) / 1000); last = now; if (!playing) return;
  tick(dt);
  const k = cv.width / W; cx.setTransform(k, 0, 0, k, 0, 0); cx.save();
  if (shake > .3) cx.translate(rnd(-shake, shake), rnd(-shake, shake));
  trail.draw(cx);
  for (const b of bits) { cx.globalAlpha = Math.min(1, b.t * 2.5); cx.fillStyle = b.c; const u = Math.cos(b.a) * b.s, v = Math.sin(b.a) * b.s; cx.beginPath(); cx.moveTo(b.x + u, b.y + v); cx.lineTo(b.x - v * .8, b.y + u * .8); cx.lineTo(b.x - u * .6, b.y - v * .9); cx.fill(); }
  for (const w of words) { cx.globalAlpha = Math.min(1, w.t * 2.5); const s = w.size * (1 + Math.max(0, w.t - .85) * 3); cx.font = s + 'px ' + FONT; cx.textAlign = 'center'; cx.textBaseline = 'middle'; cx.lineJoin = 'round'; cx.lineWidth = 7; cx.strokeStyle = w.c === '#2b0a1e' ? '#fff' : '#2b0a1e'; cx.strokeText(w.s, w.x, w.y); cx.fillStyle = w.c; cx.fillText(w.s, w.x, w.y); }
  cx.globalAlpha = 1; cx.restore();
}
function tick(dt) {
  for (const j of jobs) j.t -= dt; const due = jobs.filter(j => j.t <= 0); jobs = jobs.filter(j => j.t > 0); for (const j of due) j.f();
  trail.step(dt); shake *= .02 ** dt;
  for (const b of bits) { b.vy += 620 * dt; b.x += b.vx * dt; b.y += b.vy * dt; b.a += b.va * dt; b.t -= dt; } bits = bits.filter(b => b.t > 0 && b.y < H + 30);
  for (const w of words) { w.t -= dt; w.y -= dt * 22; } words = words.filter(w => w.t > 0);
}
const pos = e => { const r = cv.getBoundingClientRect(); return [(e.clientX - r.left) * W / r.width, (e.clientY - r.top) * H / r.height]; };
let finger = null;
cv.addEventListener('pointerdown', e => { if (!live || finger != null) return; finger = e.pointerId; try { cv.setPointerCapture(e.pointerId); } catch (x) {} trail.down(...pos(e)); });
cv.addEventListener('pointermove', e => { if (live && e.pointerId === finger) trail.move(...pos(e)); });
for (const t of ['pointerup', 'pointercancel']) cv.addEventListener(t, e => { if (e.pointerId === finger) { finger = null; trail.up(); } });
addEventListener('pointerdown', wake, true);
addEventListener('contextmenu', e => e.preventDefault());
addEventListener('keydown', e => { if (!playing || !live || !e.key.startsWith('Arrow')) return; e.preventDefault(); wake(); trail.press(e.key); });
document.addEventListener('visibilitychange', () => { if (!ac) return; if (document.hidden) ac.suspend(); else ac.resume(); });

$('back').onclick = showHome;
$('redo').onclick = begin;
$('start').onclick = () => play(open);
$('map').onclick = e => { const b = e.target.closest('button'); if (b && !b.disabled) play(+b.dataset.k); };
function toggles() {
  for (const [id, on, name] of [['snd', sound, '소리'], ['vib', vibe, '진동']]) { $(id).textContent = name + (on ? ' 켬' : ' 끔'); $(id).setAttribute('aria-pressed', on); }
}
$('snd').onclick = () => { sound = !sound; save('sound', sound); toggles(); wake(); note(4); };
$('vib').onclick = () => { vibe = !vibe; save('vibe', vibe); toggles(); buzz(60); };
addEventListener('resize', fit);

toggles(); showHome(); requestAnimationFrame(frame);
document.fonts.load('30px "Black Han Sans"', '발자국');
