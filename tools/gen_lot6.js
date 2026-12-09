// Lot 6 : textures diverses de MalisisDoors, dessinées directement à chaque niveau de qualité (aucun agrandissement).
//  - « redessin net » des pièces de modèle et icônes : chaque zone de l'ancienne texture (lue dans git HEAD) devient une pièce
//    aux bords nets, avec sa matière (métal brossé, bois, peinture), un biseau et un grain à la résolution du niveau ;
//  - matières procédurales : trappe et poignée rouillées, portillon camouflé, champ de force animé (50 images),
//    rideaux plats (blocs et icônes).
// Usage : node tools/gen_lot6.js
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib'), cp = require('child_process');
const ROOT = path.join(__dirname, '..');
const SIDES = ['src/main/resources', 'fabric/src/main/resources'];
const A = 'assets/malisisdoors/textures/';
const LEVELS = { '': 1, very_low: 0.5, low: 0.5, high: 1, very_high: 2, ultra: 4, realistic: 8 };

//#region PNG
function readPng(buf)
{
	let p = 8, w, h, ct, id = [];
	while (p < buf.length)
	{
		const l = buf.readUInt32BE(p), t = buf.toString('ascii', p + 4, p + 8), d = buf.subarray(p + 8, p + 8 + l);
		if (t === 'IHDR') { w = d.readUInt32BE(0); h = d.readUInt32BE(4); ct = d[9]; }
		else if (t === 'IDAT') id.push(d);
		p += 12 + l;
	}
	const bpp = ct === 6 ? 4 : ct === 2 ? 3 : ct === 4 ? 2 : 1, raw = zlib.inflateSync(Buffer.concat(id)), st = w * bpp;
	const out = Buffer.alloc(w * h * 4), prev = Buffer.alloc(st), cur = Buffer.alloc(st);
	for (let y = 0; y < h; y++)
	{
		const f = raw[y * (st + 1)];
		raw.copy(cur, 0, y * (st + 1) + 1, (y + 1) * (st + 1));
		for (let i = 0; i < st; i++)
		{
			const a = i >= bpp ? cur[i - bpp] : 0, b = prev[i], c = i >= bpp ? prev[i - bpp] : 0;
			let v = cur[i];
			if (f === 1) v += a; else if (f === 2) v += b; else if (f === 3) v += (a + b) >> 1;
			else if (f === 4) { const pp = a + b - c, pa = Math.abs(pp - a), pb = Math.abs(pp - b), pc = Math.abs(pp - c); v += pa <= pb && pa <= pc ? a : pb <= pc ? b : c; }
			cur[i] = v & 255;
		}
		for (let x = 0; x < w; x++)
		{
			const o = (y * w + x) * 4, s = x * bpp;
			if (bpp === 4) cur.copy(out, o, s, s + 4);
			else if (bpp === 3) { out[o] = cur[s]; out[o + 1] = cur[s + 1]; out[o + 2] = cur[s + 2]; out[o + 3] = 255; }
			else if (bpp === 2) { out[o] = out[o + 1] = out[o + 2] = cur[s]; out[o + 3] = cur[s + 1]; }
			else { out[o] = out[o + 1] = out[o + 2] = cur[s]; out[o + 3] = 255; }
		}
		cur.copy(prev);
	}
	return { w, h, d: out };
}
const CRC = (() => { const t = []; for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc(b) { let c = 0xffffffff; for (const x of b) c = CRC[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; }
function chunk(t, d) { const l = Buffer.alloc(4); l.writeUInt32BE(d.length); const td = Buffer.concat([Buffer.from(t), d]); const c = Buffer.alloc(4); c.writeUInt32BE(crc(td)); return Buffer.concat([l, td, c]); }
function png(w, h, px)
{
	const raw = Buffer.alloc((w * 4 + 1) * h);
	for (let i = 0; i < w * h; i++)
		for (let j = 0; j < 4; j++)
			raw[Math.floor(i / w) * (w * 4 + 1) + 1 + (i % w) * 4 + j] = Math.max(0, Math.min(255, Math.round(px[i * 4 + j])));
	const ih = Buffer.alloc(13); ih.writeUInt32BE(w); ih.writeUInt32BE(h, 4); ih[8] = 8; ih[9] = 6;
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ih), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}
function write(rel, w, h, px)
{
	const data = png(w, h, px);
	for (const s of SIDES)
	{
		const f = path.join(ROOT, s, rel);
		fs.mkdirSync(path.dirname(f), { recursive: true });
		fs.writeFileSync(f, data);
	}
}
const head = rel => readPng(cp.execFileSync('git', ['-C', ROOT, 'show', 'HEAD:src/main/resources/' + rel], { maxBuffer: 1 << 26 }));
//#end

//#region bruit, couleurs
function hash(x, y, s) { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
function vn(x, y, s) { const xi = Math.floor(x), yi = Math.floor(y), xf = x - xi, yf = y - yi, u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf); const a = hash(xi, yi, s), b = hash(xi + 1, yi, s), c = hash(xi, yi + 1, s), d = hash(xi + 1, yi + 1, s); return a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v; }
function fbm(x, y, s, o = 4) { let t = 0, a = 0.5, f = 1, n = 0; for (let i = 0; i < o; i++) { t += vn(x * f, y * f, s + i * 13) * a; n += a; a *= 0.5; f *= 2; } return t / n; }
const mul = (c, k) => [c[0] * k, c[1] * k, c[2] * k];
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
function sat(c) { const mx = Math.max(...c), mn = Math.min(...c); return mx ? (mx - mn) / mx : 0; }
//#end

/** Dessine fn(u, v, f) -> [r,g,b,a] | null à tous les niveaux ; size = [w, h] en pixels de base. */
function levels(rel, [bw, bh], fn, only)
{
	for (const [lvl, k] of Object.entries(LEVELS))
	{
		if (only && !only.includes(lvl)) continue;
		const W = Math.max(1, Math.round(bw * k)), H = Math.max(1, Math.round(bh * k)), f = bw / W, px = new Float32Array(W * H * 4);
		for (let y = 0; y < H; y++)
			for (let x = 0; x < W; x++)
			{
				const c = fn((x + 0.5) * f, (y + 0.5) * f, f), i = (y * W + x) * 4;
				if (!c) continue;
				px[i] = c[0]; px[i + 1] = c[1]; px[i + 2] = c[2]; px[i + 3] = c.length > 3 ? c[3] : 255;
			}
		write((lvl ? `lapapeterie_quality/${lvl}/` : '') + rel, W, H, px);
	}
}

//#region redessin net
/**
 * Zones de couleur proche (par rapport au germe) de l'ancienne texture -> pièces nettes. Chaque pièce garde sa couleur moyenne,
 * reçoit sa matière, un biseau (clair en haut/gauche, sombre en bas/droite) et un grain fin dessinés à la résolution du niveau.
 * src : image de référence (souvent la version 16 px d'origine, plus fidèle que la 64 agrandie).
 */
function clean(rel, src, seed, tol = 48)
{
	const { w, h, d } = src, n = w * h, zone = new Int32Array(n).fill(-1), col = [];
	const P = i => [d[i * 4], d[i * 4 + 1], d[i * 4 + 2]];
	for (let i = 0; i < n; i++)
	{
		if (zone[i] >= 0 || d[i * 4 + 3] < 20) continue;
		const id = col.length, c0 = P(i), st = [i], acc = [0, 0, 0, 0];
		zone[i] = id;
		while (st.length)
		{
			const j = st.pop(), c = P(j), x = j % w, y = (j / w) | 0;
			acc[0] += c[0]; acc[1] += c[1]; acc[2] += c[2]; acc[3]++;
			for (const [nx, ny] of [[x + 1, y], [x - 1, y], [x, y + 1], [x, y - 1]])
			{
				if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
				const k = ny * w + nx;
				if (zone[k] >= 0 || d[k * 4 + 3] < 20) continue;
				const q = P(k);
				if (Math.abs(q[0] - c0[0]) + Math.abs(q[1] - c0[1]) + Math.abs(q[2] - c0[2]) < tol) { zone[k] = id; st.push(k); }
			}
		}
		col.push(mul(acc, 1 / acc[3]));
	}
	const Z = (x, y) => x < 0 || y < 0 || x >= w || y >= h ? -1 : zone[y * w + x];
	const scale = w / 64; //pièces exprimées en pixels de base 64
	levels(rel, [w, h], (u, v, f) =>
	{
		const bx = Math.floor(u), by = Math.floor(v), i = by * w + bx, z = zone[i];
		if (z < 0) return null;
		let c = col[z].slice();
		const s = sat(c), l = (c[0] + c[1] + c[2]) / 3, q = Math.min(1, f);
		//matière
		if (s < 0.12) //métal / gris : brossage horizontal
			c = mul(c, 0.95 + 0.06 * vn(u * 0.4 / scale, Math.floor(v / q) * 7.3, seed) + 0.03 * hash(Math.floor(u / q), Math.floor(v / q), seed));
		else if (c[0] > c[2] * 1.3 && l < 170) //bois / rouille : fibres
			c = mul(c, 0.93 + 0.1 * fbm(u * 0.15 / scale, v * 1.2 / scale, seed + 3, 3) + 0.04 * hash(Math.floor(u / q), Math.floor(v / q), seed));
		else //peinture
			c = mul(c, 0.97 + 0.04 * hash(Math.floor(u / q), Math.floor(v / q), seed + 5));
		//biseau sur les bords de la pièce, épaisseur ~0.35 px de base (au moins un pixel fin)
		const e = Math.max(f, 0.35 * scale), lx = u - bx, ly = v - by;
		const diff = (dx, dy) => { const o = Z(bx + dx, by + dy); return o !== z; };
		if (f < 1)
		{
			if ((diff(0, -1) && ly < e) || (diff(-1, 0) && lx < e)) c = mix(c, [255, 255, 255], 0.16);
			else if ((diff(0, 1) && ly > 1 - e) || (diff(1, 0) && lx > 1 - e)) c = mul(c, 0.74);
		}
		return [...c, d[i * 4 + 3]];
	});
}
//#end

//#region procédural
function rustTex(seed, dark = 0)
{
	return (u, v, f) =>
	{
		const q = Math.min(1, f), n = fbm(u * 0.09, v * 0.09, seed, 5), m = fbm(u * 0.4, v * 0.4, seed + 7, 3);
		let c = mix(hex('#7a3418'), hex('#c4692a'), n);
		c = mix(c, hex('#3a1a10'), Math.max(0, m - 0.55) * 2);
		if (fbm(u * 0.05 + 3, v * 0.2, seed + 2, 3) > 0.62) c = mix(c, hex('#d98a3c'), 0.35); //coulures
		if (hash(Math.floor(u / q), Math.floor(v / q), seed) > 0.96) c = mul(c, 0.6); //piqûres
		return mul(c, (1 - dark) * (0.94 + 0.08 * hash(Math.floor(u / q), Math.floor(v / q), seed + 1)));
	};
}
//#end

// ---------- trappe rouillée : plaque rivetée sur cadre sombre ----------
const R = rustTex(101);
levels(A + 'block/rusty_hatch.png', [64, 64], (u, v, f) =>
{
	const dEdge = Math.min(u, v, 64 - u, 64 - v);
	if (dEdge < 6)
	{
		let c = mul(hex('#3b3632'), 0.9 + 0.15 * fbm(u * 0.3, v * 0.3, 5, 3));
		if (dEdge < 0.8) c = mul(c, 0.6);
		return c;
	}
	let c = R(u, v, f);
	if (dEdge < 7.2) c = mul(c, dEdge < 6.6 ? 0.55 : 0.75); //joint
	if (Math.min(u - 6, v - 6) < 1.4) c = mul(c, 1.15); //arête éclairée
	if (Math.min(58 - u, 58 - v) < 1.4) c = mul(c, 0.75);
	for (const x of [10, 22, 32, 42, 54]) for (const y of [10, 54])
		for (const [rx, ry] of [[x, y], [y, x]])
		{
			const r = Math.hypot(u - rx, v - ry);
			if (r < 1.5) return mul(hex('#5b3524'), r < 0.6 && u < rx ? 1.7 : (u - rx) + (v - ry) < 0 ? 1.25 : 0.8);
		}
	//renfort en croix
	if (Math.abs(u - v) < 2.2 || Math.abs(u + v - 64) < 2.2) c = mul(c, Math.abs(u - v) < 1.1 || Math.abs(u + v - 64) < 1.1 ? 1.05 : 0.85);
	return c;
});
levels(A + 'block/rusty_hatch_handle.png', [64, 64], rustTex(102, 0.15));

// ---------- portillon camouflé : pierre, sable, planches ----------
levels(A + 'block/camo_fencegate.png', [64, 64], (u, v, f) =>
{
	const q = Math.min(1, f);
	const n = fbm(u * 0.08, v * 0.08, 111, 4), layer = v + 8 * (fbm(u * 0.05, 0, 112, 2) - 0.5);
	let c;
	if (layer < 22) { c = mix(hex('#8f8a80'), hex('#b8b2a6'), n); if (fbm(u * 0.25, v * 0.25, 113, 3) > 0.6) c = mul(c, 0.8); } //pierre
	else if (layer < 30) c = mix(hex('#a9925a'), hex('#d1b878'), n); //sable
	else
	{
		const plank = Math.floor((v - 30) / 8.5), y = (v - 30) % 8.5;
		c = mix(hex('#b18f55'), hex('#d4b06a'), fbm(u * 0.04, v * 0.9 + plank * 5, 114 + plank, 3));
		if (y < 0.9) c = mul(c, 0.5); else if (y < 1.6) c = mul(c, 1.12);
	}
	return mul(c, 0.95 + 0.08 * hash(Math.floor(u / q), Math.floor(v / q), 115));
});

// ---------- champ de force : énergie bleue animée (50 images en boucle) ----------
function field(t)
{
	return (u, v, f) =>
	{
		const a = t * Math.PI * 2;
		const w1 = fbm(u * 0.05 + Math.cos(a) * 1.5, v * 0.05 + Math.sin(a) * 1.5, 121, 4);
		const w2 = fbm(u * 0.11 - Math.sin(a) * 2, v * 0.11 + Math.cos(a) * 2, 122, 3);
		const band = 0.5 + 0.5 * Math.sin((w1 * 6 + w2 * 3) * Math.PI);
		const hexg = (() => { const s = 8, y = v / (s * 0.866), x = u / s + (Math.floor(y) % 2) * 0.5; const fx = x - Math.floor(x), fy = y - Math.floor(y); return Math.min(fx, 1 - fx, fy * 1.5, (1 - fy) * 1.5); })();
		let c = mix(hex('#0b4fbf'), hex('#46c8ff'), band);
		if (hexg < 0.05 + f * 0.01) c = mix(c, [210, 245, 255], 0.5 + 0.5 * Math.sin(a * 2 + u * 0.1));
		const alpha = 110 + 90 * band;
		return [...c, alpha];
	};
}
for (let i = 0; i < 50; i++)
	levels(A + `block/forcefield/forcefield${String(i).padStart(2, '0')}.png`, [64, 64], field(i / 50));
levels(A + 'block/forcefield.png', [64, 64], field(0));

// ---------- rideaux plats (blocs : haut, bas, tranche ; icônes) ----------
const DYE = { white: '#e9ecec', orange: '#f07613', magenta: '#bd44b3', light_blue: '#3aafd9', yellow: '#f8c627', lime: '#70b919', pink: '#ed8dac',
	gray: '#3e4447', silver: '#8e8e86', light_gray: '#8e8e86', cyan: '#158991', purple: '#792aac', blue: '#35399d', brown: '#724728',
	green: '#546d1b', red: '#a12722', black: '#141519', curtain: '#a12722' };
function cloth(color, part, seed)
{
	const b = hex(color);
	return (u, v, f) =>
	{
		const q = Math.min(1, f);
		const ph = (u + 1.2 * Math.sin(v * 0.07 + seed)) / 16 * Math.PI * 2;
		let k = 0.8 + 0.2 * Math.cos(ph) + 0.05 * Math.sin(ph * 2);
		if (Math.abs(((u + 1.2 * Math.sin(v * 0.07 + seed)) % 16) - 8) > 7) k *= 0.88;
		if (part === 'upper' && v < 6) k = 0.86 + 0.14 * Math.cos(u * Math.PI * 2 / 5) - (v < 2 ? 0.12 : 0); //tête froncée
		if (part === 'lower' && v > 58) k *= v > 61 ? 0.72 : 0.9; //ourlet
		if (part === 'side') k = 0.85 + 0.1 * Math.cos(v * 0.4);
		k *= 1 + (f < 0.5 ? ((Math.floor(u / q / 2) + Math.floor(v / q / 2)) % 2 ? 0.02 : -0.02) : 0) + 0.04 * (hash(Math.floor(u / q), Math.floor(v / q), seed) - 0.5);
		return mul(b, k);
	};
}
let cs = 130;
for (const name of fs.readdirSync(path.join(ROOT, 'src/main/resources', A, 'block/curtains')).filter(f => f.endsWith('.png')))
{
	const m = name.match(/^curtain_(.+)_(lower|upper|side)\.png$/);
	levels(A + 'block/curtains/' + name, [64, 64], cloth(DYE[m[1]] || '#a12722', m[2], cs++));
}
// icônes de rideau : un pan plissé tenu par une tringle, fond transparent
for (const name of fs.readdirSync(path.join(ROOT, 'src/main/resources', A, 'item/curtains')).filter(f => f.endsWith('.png')))
{
	const c = DYE[name.replace(/^curtain_|\.png$/g, '')] || '#a12722', fn = cloth(c, 'lower', cs++);
	levels(A + 'item/curtains/' + name, [64, 64], (u, v, f) =>
	{
		if (v >= 6 && v < 9 && u >= 6 && u < 58) return mul(hex('#8a8d92'), v < 7 ? 1.25 : 0.85); //tringle
		const half = (u < 32 ? u - 12 : 52 - u), flare = (v - 9) / 52 * 6; //deux pans légèrement évasés
		if (v < 9 || v >= 61 || u < 12 - flare || u >= 52 + flare || (u >= 30 && u < 34)) return null;
		return mul(fn(u * 2, v, f), half < 1 ? 0.75 : 1);
	});
}

// ---------- pièces de modèle et icônes : redessin net ----------
const CLEAN = ['block/doorbell', 'block/vertical_hatch', 'block/door_factory', 'block/door_factory_side', 'block/iron_trapdoor', 'block/sliding_trapdoor', 'gui/doorfactory_tabicons'];
const items = fs.readdirSync(path.join(ROOT, 'src/main/resources', A, 'item')).filter(f => f.endsWith('.png')).map(f => 'item/' + f.slice(0, -4));
let sd = 200;
for (const t of [...CLEAN, ...items])
{
	//référence : la version d'origine 16/32 px si elle existe (avant agrandissement), sinon la texture de base
	let src;
	for (const lvl of ['very_low', 'low', null])
	{
		try { src = head((lvl ? `lapapeterie_quality/${lvl}/` : '') + A + t + '.png'); break; } catch { /* suivant */ }
	}
	//le redessin travaille en coordonnées de la référence ; la taille finale suit le niveau (base 64)
	const ratio = 64 / src.w, wrap = { w: src.w, h: src.h, d: src.d };
	const fnLevels = LEVELS;
	if (ratio !== 1)
	{
		//on exprime les niveaux par rapport à la référence pour garder les mêmes tailles finales (64 de base)
		for (const k of Object.keys(LEVELS)) LEVELS[k] = fnLevels[k] * ratio;
		clean(A + t + '.png', wrap, sd++);
		for (const k of Object.keys(LEVELS)) LEVELS[k] = fnLevels[k] / ratio;
	}
	else
		clean(A + t + '.png', wrap, sd++);
}
console.log('lot 6 : ' + (CLEAN.length + items.length) + ' textures redessinées, + trappe, poignée, camouflage, champ de force, rideaux plats');
