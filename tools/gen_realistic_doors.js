// Génère les portes réalistes : modèle OBJ, texture 64x64, icône 16x16 et aperçu Blockbench.
// Usage : node tools/gen_realistic_doors.js
//
// Coordonnées des modèles en pixels de bloc : x 0..16 (charnière en x = 0, poignée vers x = 16),
// y 0..32 (deux blocs), z 0..3 (face avant en z = 0, la porte s'ouvre vers +z).
// Texture 64x64 :
//  - zone A (0,0)-(32,64) : la porte vue de face, 2 px par pixel de bloc ; partagée par la face avant
//    et la face arrière (en miroir), colonne c <-> x = 16 - c/2, ligne r <-> y = 32 - r/2 ;
//  - à droite, 8 bandes de matière de 32x8 (tranches, quincaillerie).
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const ROOT = path.join(__dirname, '..');
const ASSETS = path.join(ROOT, 'src/main/resources/assets/malisisdoors');
const PREVIEW = path.join(ROOT, 'build/realistic_doors');
const S = 64;
// Niveau « Réaliste » (La Papeterie - Qualité) : REAL=1 dessine les mêmes portes en 512x512 (K = 8 pixels fins par pixel),
// dans lapapeterie_quality/realistic/ ; les modèles OBJ et les icônes ne changent pas.
// Niveaux de La Papeterie - Qualité, chacun dessiné directement à sa résolution (pas d'agrandissement) :
// LEVEL=realistic|ultra|very_high|high|low|very_low (sans LEVEL : texture de base 64 px, modèles OBJ et icônes).
const LEVEL_K = { realistic: 8, ultra: 4, very_high: 2, high: 1, low: 0.5, very_low: 0.5 };
const LEVEL = process.env.REAL ? 'realistic' : process.env.LEVEL || '';
const K = LEVEL ? LEVEL_K[LEVEL] : 1;
const OUT_ASSETS = LEVEL ? path.join(ROOT, 'src/main/resources/lapapeterie_quality', LEVEL, 'assets/malisisdoors') : null;

//#region utilitaires
function rng(seed)
{
	let s = seed >>> 0 || 1;
	return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296);
}
function hash(x, y, seed)
{
	let h = (x * 374761393 + y * 668265263 + seed * 2147483647) >>> 0;
	h = ((h ^ (h >>> 13)) * 1274126177) >>> 0;
	return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
}
function smooth1(t, seed)
{
	const i = Math.floor(t), f = t - i, u = f * f * (3 - 2 * f);
	return hash(i, 0, seed) * (1 - u) + hash(i + 1, 0, seed) * u;
}
function hex(c)
{
	const n = parseInt(c.slice(1), 16);
	return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}
function mul(c, k)
{
	return [c[0] * k, c[1] * k, c[2] * k];
}
function mix(a, b, t)
{
	return [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
}

class Canvas
{
	constructor(w, h, k = 1)
	{
		this.k = k;
		this.w = w * k;
		this.h = h * k;
		this.d = new Float32Array(this.w * this.h * 4);
	}
	/** Pixel logique (bloc de k x k pixels fins). */
	set(x, y, c, a = 255)
	{
		for (let j = 0; j < Math.max(1, this.k); j++)
			for (let i = 0; i < Math.max(1, this.k); i++)
				this.setF(x * this.k + i, y * this.k + j, c, a);
	}
	get(x, y)
	{
		return this.getF(Math.floor(x * this.k + this.k / 2), Math.floor(y * this.k + this.k / 2));
	}
	shade(x, y, k)
	{
		for (let j = 0; j < Math.max(1, this.k); j++)
			for (let i = 0; i < Math.max(1, this.k); i++)
				this.shadeF(x * this.k + i, y * this.k + j, k);
	}
	setF(x, y, c, a = 255)
	{
		x = Math.floor(x); y = Math.floor(y);
		if (x < 0 || y < 0 || x >= this.w || y >= this.h)
			return;
		const i = (y * this.w + x) * 4;
		this.d[i] = c[0];
		this.d[i + 1] = c[1];
		this.d[i + 2] = c[2];
		this.d[i + 3] = a;
	}
	getF(x, y)
	{
		x = Math.max(0, Math.min(this.w - 1, Math.floor(x))); y = Math.max(0, Math.min(this.h - 1, Math.floor(y)));
		const i = (y * this.w + x) * 4;
		return [this.d[i], this.d[i + 1], this.d[i + 2], this.d[i + 3]];
	}
	shadeF(x, y, k)
	{
		x = Math.floor(x); y = Math.floor(y);
		if (x < 0 || y < 0 || x >= this.w || y >= this.h)
			return;
		const i = (y * this.w + x) * 4;
		for (let j = 0; j < 3; j++)
			this.d[i + j] *= k;
	}
	png()
	{
		const raw = Buffer.alloc((this.w * 4 + 1) * this.h);
		for (let y = 0; y < this.h; y++)
		{
			raw[y * (this.w * 4 + 1)] = 0;
			for (let x = 0; x < this.w * 4; x++)
				raw[y * (this.w * 4 + 1) + 1 + x] = Math.max(0, Math.min(255, Math.round(this.d[y * this.w * 4 + x])));
		}
		const chunk = (type, data) =>
		{
			const len = Buffer.alloc(4);
			len.writeUInt32BE(data.length);
			const td = Buffer.concat([Buffer.from(type), data]);
			const crc = Buffer.alloc(4);
			crc.writeUInt32BE(crc32(td) >>> 0);
			return Buffer.concat([len, td, crc]);
		};
		const ihdr = Buffer.alloc(13);
		ihdr.writeUInt32BE(this.w, 0);
		ihdr.writeUInt32BE(this.h, 4);
		ihdr[8] = 8;
		ihdr[9] = 6;
		return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)),
			chunk('IEND', Buffer.alloc(0))]);
	}
}
const CRC = (() =>
{
	const t = new Uint32Array(256);
	for (let n = 0; n < 256; n++)
	{
		let c = n;
		for (let k = 0; k < 8; k++)
			c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
		t[n] = c >>> 0;
	}
	return t;
})();
function crc32(buf)
{
	let c = 0xffffffff;
	for (const b of buf)
		c = CRC[(c ^ b) & 255] ^ (c >>> 8);
	return (c ^ 0xffffffff) >>> 0;
}
//#end

//#region matières (fonctions (col, ligne) -> [r,g,b,a])
/** Bois : veinage le long de `along`, ondulé, avec quelques fibres sombres. */
function wood(base, seed, vertical = true, contrast = 1)
{
	const b = hex(base);
	return (c, r) =>
	{
		const across = vertical ? c : r, along = vertical ? r : c;
		const t = across + 1.6 * Math.sin(along * 0.11 + seed) + 1.2 * smooth1(along * 0.08 + across * 0.31, seed);
		const g = 0.5 + 0.5 * Math.sin(t * 1.9 + seed * 3);
		const fibre = hash(Math.floor(t * 1.3), 7, seed) > 0.86 ? 0.88 : 1;
		let k = (0.9 + 0.13 * g * contrast) * fibre * (0.97 + 0.06 * hash(c, r, seed + 11));
		if (K > 1)
		{
			//détail fin (Réaliste) : fibres serrées, pores allongés, légère variation
			const fine = smooth1(t * 7.5 + 0.8 * smooth1(along * 0.6, seed + 3), seed + 5) - 0.5;
			const pore = hash(Math.floor(t * 9), Math.floor(along * 1.5), seed + 7) > 0.9 ? 0.9 : 1;
			k *= (1 + fine * 0.12) * pore * (0.985 + 0.03 * hash(Math.floor(c * K), Math.floor(r * K), seed + 13));
		}
		return [...mul(b, k), 255];
	};
}
/** Peinture / laque : uni, très léger grain. */
function paint(base, seed, grain = 0.035)
{
	const b = hex(base);
	if (K > 1) //laque : « peau d'orange » très douce
		return (c, r) => [...mul(b, 1 - grain / 3 + grain * 0.5 * smooth1(c * 2.1 + smooth1(r * 2.3, seed) * 3, seed + 1)
			+ 0.012 * hash(Math.floor(c * K), Math.floor(r * K), seed) + 0.015 * Math.sin(c * 0.9 + seed)), 255];
	return (c, r) => [...mul(b, 1 - grain / 2 + grain * hash(c, r, seed) + 0.02 * Math.sin(c * 0.9 + seed)), 255];
}
/** Métal : brillance cylindrique sur la largeur de la bande + brossage. */
function metal(base, seed, shine = 0.35)
{
	const b = hex(base);
	return (c, r) =>
	{
		const t = (r % 8) / 7;
		let k = 0.78 + shine * Math.exp(-((t - 0.3) * (t - 0.3)) / 0.03) + 0.05 * hash(c, r, seed) + 0.08 * (1 - t);
		if (K > 1) //micro-rayures le long de la pièce
			k *= 0.97 + 0.06 * hash(Math.floor(c * 0.5), Math.floor(r * K * 1.5), seed + 3) * (hash(Math.floor(c * K), Math.floor(r * K), seed + 4) > 0.3 ? 1 : 0.5);
		return [...mul(b, k), 255];
	};
}
/** Métal brossé horizontal. */
function brushed(base, seed)
{
	const b = hex(base);
	if (K > 1) //brossage fin : une strie par pixel fin
		return (c, r) => [...mul(b, 0.92 + 0.08 * smooth1(c * 0.7 + hash(0, Math.floor(r * K), seed) * 40, seed + Math.floor(r * K)) + 0.03 * hash(Math.floor(c * K), Math.floor(r * K), seed)), 255];
	return (c, r) => [...mul(b, 0.9 + 0.1 * smooth1(c * 0.7 + hash(0, r, seed) * 40, seed + r) + 0.04 * hash(c, r, seed)), 255];
}
/** Verre : translucide, reflets en diagonale. */
function glass(base, seed, alpha = 95)
{
	const b = hex(base);
	return (c, r) =>
	{
		const d = (c + r * 0.55) % 26;
		const streak = d < 2.2 ? 1 : d > 6 && d < 7 ? 0.6 : 0;
		const k = 1 + 0.12 * streak;
		return [...mul(b, k), alpha + streak * 55 + 6 * hash(c, r, seed)];
	};
}
//#end

//#region zone A (face de la porte)
const colOf = x => Math.round((16 - x) * 2);
const rowOf = y => Math.round((32 - y) * 2);
/** Rectangle en pixels de bloc -> pixels de texture [c0, r0, c1, r1[. */
function area(x0, y0, x1, y1)
{
	return [colOf(x1), rowOf(y1), colOf(x0), rowOf(y0)];
}
function fillArea(cv, [c0, r0, c1, r1], fn)
{
	const k = cv.k;
	for (let r = r0 * k; r < r1 * k; r++)
		for (let c = c0 * k; c < c1 * k; c++)
		{
			const p = fn((c + 0.5) / k - 0.5 / k * (k > 1 ? 0 : 1), (r + 0.5) / k - 0.5 / k * (k > 1 ? 0 : 1));
			cv.setF(c, r, p, p[3]);
		}
}
/** Ombre sur une bande fine : i = distance au bord en pixels logiques (fractionnaire en haute résolution). */
function bandShade(cv, c0, r0, c1, r1, f)
{
	const k = cv.k;
	for (let r = Math.round(r0 * k); r < Math.round(r1 * k); r++)
		for (let c = Math.round(c0 * k); c < Math.round(c1 * k); c++)
			cv.shadeF(c, r, f(c / k, r / k));
}
/** Panneau en relief : biseau clair en haut / à gauche, sombre en bas / à droite (vue de face), ombre portée. */
function raisedPanel(cv, a, fn, depth = 1, shadow = true, str = 1)
{
	const k = f => 1 + (f - 1) * str;
	fillArea(cv, a, fn);
	const [c0, r0, c1, r1] = a;
	if (cv.k > 1)
	{
		//biseau continu : la lumière vient d'en haut à gauche ; ombre portée douce
		const kk = cv.k;
		for (let r = r0 * kk; r < r1 * kk; r++)
			for (let c = c0 * kk; c < c1 * kk; c++)
			{
				const dl = (c - c0 * kk) / kk, dr = (c1 * kk - 1 - c) / kk, dt = (r - r0 * kk) / kk, db = (r1 * kk - 1 - r) / kk;
				const m = Math.min(dl, dr, dt, db);
				if (m >= depth)
					continue;
				const t = m / depth;
				let f = 1;
				if (m === dt) f = 1.22 - 0.12 * t;
				else if (m === dl) f = 1.12 - 0.06 * t;
				else if (m === db) f = 0.7 + 0.18 * t;
				else f = 0.8 + 0.12 * t;
				cv.shadeF(c, r, k(f));
			}
		if (shadow)
			for (let j = 0; j < kk; j++)
			{
				const f = k(0.8 + 0.2 * j / kk);
				for (let c = c0 * kk + j; c < c1 * kk + j; c++)
					cv.shadeF(c, r1 * kk + j, f);
				for (let r = r0 * kk + j; r < r1 * kk + j; r++)
					cv.shadeF(c1 * kk + j, r, Math.sqrt(f));
			}
		return;
	}
	for (let i = 0; i < depth; i++)
	{
		for (let c = c0 + i; c < c1 - i; c++)
		{
			cv.shade(c, r0 + i, k(1.2 - i * 0.05));
			cv.shade(c, r1 - 1 - i, k(0.72 + i * 0.08));
		}
		for (let r = r0 + i + 1; r < r1 - i - 1; r++)
		{
			cv.shade(c0 + i, r, k(1.1));
			cv.shade(c1 - 1 - i, r, k(0.82));
		}
	}
	if (shadow)
	{
		for (let c = c0 + 1; c <= c1; c++)
			cv.shade(c, r1, k(0.8));
		for (let r = r0 + 1; r <= r1; r++)
			cv.shade(c1, r, k(0.86));
	}
}
/** Creux (rainure) : ombre en haut / à gauche, lumière en bas / à droite. */
function groove(cv, [c0, r0, c1, r1], str = 1)
{
	const k = f => 1 + (f - 1) * str;
	if (cv.k > 1)
	{
		//rainure : fond sombre en haut / à gauche, arête claire en bas / à droite, profil arrondi
		const kk = cv.k, w = 1.2;
		for (let r = r0 * kk; r < r1 * kk; r++)
			for (let c = c0 * kk; c < c1 * kk; c++)
			{
				const x = c / kk, y = r / kk;
				const dl = x - c0, dr = c1 - x, dt = y - r0, db = r1 - y;
				const m = Math.min(dl, dr, dt, db);
				if (m >= w)
					continue;
				const prof = Math.sin(Math.PI * m / w);
				const lit = m === db || m === dr ? 1 : -1;
				cv.shadeF(c, r, k(1 + lit * 0.12 * prof - 0.1 * (1 - prof)));
			}
		return;
	}
	//trait sombre fermé, reflet juste à l'intérieur en bas / à droite
	for (let c = c0; c < c1; c++)
	{
		cv.shade(c, r0, k(0.78));
		cv.shade(c, r1 - 1, k(0.86));
		if (c > c0 && c < c1 - 1)
			cv.shade(c, r1 - 2, k(1.1));
	}
	for (let r = r0 + 1; r < r1 - 1; r++)
	{
		cv.shade(c0, r, k(0.8));
		cv.shade(c1 - 1, r, k(0.88));
		if (r < r1 - 2)
			cv.shade(c1 - 2, r, k(1.08));
	}
}
function line(cv, c0, r0, c1, r1, k)
{
	if (cv.k > 1)
	{
		//joint fin et net (moitié d'un pixel logique), bords adoucis
		const kk = cv.k, cw = c1 - c0, rh = r1 - r0;
		const vert = rh > cw;
		const cx0 = vert ? c0 + cw * 0.25 : c0, cx1 = vert ? c1 - cw * 0.25 : c1, ry0 = vert ? r0 : r0 + rh * 0.25, ry1 = vert ? r1 : r1 - rh * 0.25;
		bandShade(cv, cx0, ry0, cx1, ry1, (x, y) => k);
		return;
	}
	for (let r = r0; r < r1; r++)
		for (let c = c0; c < c1; c++)
			cv.shade(c, r, k);
}
function disc(cv, cx, cy, rad, col, a = 255)
{
	if (cv.k > 1)
	{
		const kk = cv.k;
		for (let r = Math.floor((cy - rad) * kk); r <= Math.ceil((cy + rad) * kk); r++)
			for (let c = Math.floor((cx - rad) * kk); c <= Math.ceil((cx + rad) * kk); c++)
			{
				const dx = (c + 0.5) / kk - cx, dy = (r + 0.5) / kk - cy, d = Math.hypot(dx, dy);
				if (d > rad)
					continue;
				const sh = 1 + 0.25 * (-(dx + dy) / Math.max(rad, 0.01)) * 0.7; //bombé, éclairé en haut à gauche
				if (a < 255) //ombre / voile : mélangé à ce qui est dessous, opacité conservée
				{
					const p = cv.getF(c, r);
					cv.setF(c, r, mix(p, col, a / 255 * (1 - d / rad * 0.5)), p[3]);
				}
				else
					cv.setF(c, r, mul(col, sh), a);
			}
		return;
	}
	for (let r = Math.floor(cy - rad); r <= Math.ceil(cy + rad); r++)
		for (let c = Math.floor(cx - rad); c <= Math.ceil(cx + rad); c++)
			if ((c + 0.5 - cx) ** 2 + (r + 0.5 - cy) ** 2 <= rad * rad)
				cv.set(c, r, col, a);
}
//#end

//#region portes
/** Bandes de matière : index -> fonction. */
const PATCH = { edge: 0, metal: 1, metal2: 2, wood2: 3, glassEdge: 4, dark: 5, edge2: 6 };

const DOORS = [];

//porte d'entrée en noyer, 6 panneaux en relief, poignée et plaque en laiton
DOORS.push({
	name: 'entrance_door',
	patches: { edge: wood('#5b3a24', 3, false), metal: metal('#b8913a', 1, 0.45), metal2: metal('#3a3a3c', 2, 0.3),
		wood2: wood('#6a4529', 5, false) },
	cubes: (() =>
	{
		const c = [{ f: [0, 0, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' }];
		const px = [[2.25, 7.25], [8.75, 13.75]], py = [[3, 11], [13.5, 21], [23, 29.75]];
		for (const [y0, y1] of py)
			for (const [x0, x1] of px)
			{
				c.push({ f: [x0, y0, 0], t: [x1, y1, 0.5], proj: true, mat: 'wood2' });
				c.push({ f: [x0, y0, 2.5], t: [x1, y1, 3], proj: true, mat: 'wood2' });
			}
		c.push({ f: [13.9, 12, 0.1], t: [15.1, 18, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [13.9, 12, 2.5], t: [15.1, 18, 2.9], proj: true, mat: 'metal' });
		c.push({ f: [14.1, 16, -0.6], t: [14.9, 16.8, 0.1], mat: 'metal' });
		c.push({ f: [11, 16, -1.2], t: [14.9, 16.8, -0.6], mat: 'metal' });
		c.push({ f: [14.1, 16, 2.9], t: [14.9, 16.8, 3.6], mat: 'metal' });
		c.push({ f: [11, 16, 3.6], t: [14.9, 16.8, 4.2], mat: 'metal' });
		for (const y of [4, 15, 26])
			c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		const rail = wood('#5b3a24', 3, false), stile = wood('#5f3d26', 9, true);
		fillArea(cv, area(0, 0, 16, 32), rail);
		fillArea(cv, area(0, 0, 1.75, 32), stile);
		fillArea(cv, area(14.25, 0, 16, 32), stile);
		fillArea(cv, area(7.5, 2.5, 8.5, 30.25), stile);
		//assemblages montants / traverses
		for (const x of [1.75, 14.25])
			line(cv, colOf(x), 0, colOf(x) + 1, 64, 0.8);
		line(cv, colOf(8.5), rowOf(30.25), colOf(8.5) + 1, rowOf(2.5), 0.85);
		line(cv, colOf(7.5), rowOf(30.25), colOf(7.5) + 1, rowOf(2.5), 0.85);
		const px = [[2.25, 7.25], [8.75, 13.75]], py = [[3, 11], [13.5, 21], [23, 29.75]];
		let s = 20;
		for (const [y0, y1] of py)
			for (const [x0, x1] of px)
			{
				const a = area(x0, y0, x1, y1);
				raisedPanel(cv, a, wood('#62402a', s++, true), 2);
				//plate-bande intérieure du panneau
				groove(cv, [a[0] + 3, a[1] + 3, a[2] - 3, a[3] - 3]);
			}
		//plaque de propreté + entrée de clé
		const pl = area(13.9, 12, 15.1, 18);
		fillArea(cv, pl, metal('#b8913a', 4, 0.2));
		raisedPanel(cv, pl, metal('#b8913a', 4, 0.15), 1, false);
		const kc = pl[0] + 1, kr = pl[1] + 8;
		cv.set(kc, kr, [30, 22, 10]);
		cv.set(kc + 1, kr, [30, 22, 10]);
		cv.set(kc, kr + 1, [40, 30, 14]);
		cv.set(kc + 1, kr + 1, [40, 30, 14]);
		cv.set(kc, kr + 2, [50, 38, 18]);
		//usure au bas de la porte
		line(cv, 0, 62, 32, 64, 0.85);
	}
});

//porte intérieure laquée blanche, 2 panneaux, poignée chromée sur rosace
DOORS.push({
	name: 'interior_door',
	patches: { edge: paint('#e9e7e1', 4), metal: metal('#c7ccd2', 2, 0.6), metal2: metal('#b9bdc2', 3, 0.4), wood2: paint('#f1efe9', 6) },
	cubes: (() =>
	{
		const c = [{ f: [0, 0, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' }];
		for (const [y0, y1] of [[3, 14.5], [17, 29.5]])
		{
			c.push({ f: [3, y0, 0.15], t: [13, y1, 0.5], proj: true, mat: 'wood2' });
			c.push({ f: [3, y0, 2.5], t: [13, y1, 2.85], proj: true, mat: 'wood2' });
		}
		//rosaces + béquilles
		c.push({ f: [13.4, 15.4, 0.1], t: [14.8, 16.8, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [13.4, 15.4, 2.5], t: [13.4 + 1.4, 16.8, 2.9], proj: true, mat: 'metal' });
		c.push({ f: [13.75, 15.75, -0.7], t: [14.45, 16.45, 0.1], mat: 'metal' });
		c.push({ f: [10.6, 15.75, -1.3], t: [14.45, 16.45, -0.7], mat: 'metal' });
		c.push({ f: [13.75, 15.75, 2.9], t: [14.45, 16.45, 3.7], mat: 'metal' });
		c.push({ f: [10.6, 15.75, 3.7], t: [14.45, 16.45, 4.3], mat: 'metal' });
		//rosaces de clé (condamnation)
		c.push({ f: [13.6, 12.6, 0.2], t: [14.6, 13.6, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [13.6, 12.6, 2.5], t: [14.6, 13.6, 2.8], proj: true, mat: 'metal' });
		for (const y of [4, 26])
			c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#e9e7e1', 4));
		//légère ombre aux joints montants / traverses
		for (const x of [3, 13])
			line(cv, colOf(x), 0, colOf(x) + 1, 64, 0.95);
		for (const [y0, y1] of [[3, 14.5], [17, 29.5]])
		{
			const a = area(3, y0, 13, y1);
			raisedPanel(cv, a, paint('#f1efe9', 6, 0.025), 2, true, 0.55);
			//moulure intérieure
			groove(cv, [a[0] + 4, a[1] + 4, a[2] - 4, a[3] - 4], 0.6);
		}
		for (const [x0, y0, x1, y1] of [[13.4, 15.4, 14.8, 16.8], [13.6, 12.6, 14.6, 13.6]])
		{
			const a = area(x0, y0, x1, y1);
			fillArea(cv, a, metal('#c7ccd2', 2, 0.3));
			raisedPanel(cv, a, metal('#c7ccd2', 2, 0.2), 1, false);
		}
		const k = area(13.6, 12.6, 14.6, 13.6);
		cv.set(k[0] + 1, k[1] + 1, [60, 62, 66]);
		//traces au bas (plinthe)
		line(cv, 0, 62, 32, 64, 0.93);
	}
});

//porte vitrée : cadre aluminium anthracite, grand vitrage, bandes dépolies, barre de tirage inox
DOORS.push({
	name: 'glass_door',
	translucent: true,
	patches: { edge: brushed('#3b3f44', 5), metal: metal('#cfd3d8', 3, 0.6), metal2: metal('#2f3236', 4, 0.3),
		glassEdge: (c, r) => [120, 170, 160, 200], dark: paint('#1d1f22', 2) },
	cubes: (() =>
	{
		const c = [];
		c.push({ f: [0, 0, 0.5], t: [2.5, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [13.5, 0, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [2.5, 29, 0.5], t: [13.5, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [2.5, 0, 0.5], t: [13.5, 4, 2.5], proj: true, mat: 'edge' });
		//vitrage + joints
		c.push({ f: [2.5, 4, 1.3], t: [13.5, 29, 1.7], proj: true, mat: 'glassEdge' });
		for (const z of [[0.9, 1.3], [1.7, 2.1]])
		{
			c.push({ f: [2.5, 4, z[0]], t: [2.9, 29, z[1]], mat: 'dark' });
			c.push({ f: [13.1, 4, z[0]], t: [13.5, 29, z[1]], mat: 'dark' });
			c.push({ f: [2.9, 28.6, z[0]], t: [13.1, 29, z[1]], mat: 'dark' });
			c.push({ f: [2.9, 4, z[0]], t: [13.1, 4.4, z[1]], mat: 'dark' });
		}
		//barre de tirage verticale des deux côtés
		for (const [z0, z1, s0, s1] of [[-1.7, -1.0, -1.0, 0.5], [4.0, 4.7, 2.5, 4.0]])
		{
			c.push({ f: [14.3, 9, z0], t: [15.0, 25, z1], mat: 'metal' });
			c.push({ f: [14.4, 11, s0], t: [14.9, 11.5, s1], mat: 'metal' });
			c.push({ f: [14.4, 22.5, s0], t: [14.9, 23, s1], mat: 'metal' });
		}
		//pivots
		c.push({ f: [-0.3, 0, 1], t: [0.7, 1, 2], mat: 'metal2' });
		c.push({ f: [-0.3, 31, 1], t: [0.7, 32, 2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), brushed('#3b3f44', 5));
		//arêtes du profilé
		for (const x of [2.5, 13.5])
			line(cv, colOf(x) - 1, rowOf(29), colOf(x) + 1, rowOf(4), 1);
		groove(cv, area(0.6, 0.6, 15.4, 31.4));
		raisedPanel(cv, area(0, 0, 2.5, 32), brushed('#41464b', 6), 1, false);
		raisedPanel(cv, area(13.5, 0, 16, 32), brushed('#41464b', 6), 1, false);
		//serrure : cylindre
		const k = area(14.2, 15.2, 15.2, 16.2);
		fillArea(cv, k, metal('#cfd3d8', 3, 0.4));
		cv.set(k[0] + 1, k[1] + 1, [25, 25, 28]);
		//vitrage
		const g = area(2.5, 4, 13.5, 29);
		fillArea(cv, g, glass('#cfe7ea', 7, 70));
		//bandes dépolies (sécurité)
		for (const y of [15.5, 17])
			fillArea(cv, area(2.5, y, 13.5, y + 0.75), (c, r) => [235, 240, 240, 200 + 20 * hash(c, r, 3)]);
		//joints noirs visibles
		line(cv, g[0], g[1], g[2], g[1] + 1, 0.4);
		line(cv, g[0], g[3] - 1, g[2], g[3], 0.4);
		for (let r = g[1]; r < g[3]; r++)
		{
			cv.set(g[0], r, [30, 32, 35]);
			cv.set(g[2] - 1, r, [30, 32, 35]);
		}
		for (let c = g[0]; c < g[2]; c++)
		{
			cv.set(c, g[1], [30, 32, 35]);
			cv.set(c, g[3] - 1, [30, 32, 35]);
		}
	}
});

//porte d'immeuble en acier peint, oculus en verre armé, barre anti-panique, plaque de protection
DOORS.push({
	name: 'metal_door',
	translucent: true,
	patches: { edge: paint('#4b5a57', 8, 0.05), metal: metal('#bfc3c6', 5, 0.5), metal2: metal('#8f9396', 6, 0.35), dark: paint('#1f2224', 3),
		glassEdge: (c, r) => [110, 150, 140, 210], edge2: metal('#c23a2e', 9, 0.4) },
	cubes: (() =>
	{
		const c = [];
		//vantail percé de l'oculus (x 5..11, y 19..27)
		c.push({ f: [0, 0, 0.5], t: [16, 19, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [0, 27, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [0, 19, 0.5], t: [5, 27, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [11, 19, 0.5], t: [16, 27, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [5, 19, 1.3], t: [11, 27, 1.7], proj: true, mat: 'glassEdge' });
		//parcloses de l'oculus des deux côtés
		for (const [z0, z1] of [[0, 0.5], [2.5, 3]])
		{
			c.push({ f: [4.5, 18.5, z0], t: [11.5, 19, z1], proj: true, mat: 'metal2' });
			c.push({ f: [4.5, 27, z0], t: [11.5, 27.5, z1], proj: true, mat: 'metal2' });
			c.push({ f: [4.5, 19, z0], t: [5, 27, z1], proj: true, mat: 'metal2' });
			c.push({ f: [11, 19, z0], t: [11.5, 27, z1], proj: true, mat: 'metal2' });
		}
		//plaques de protection (bas de porte)
		c.push({ f: [0.75, 0.5, 0.25], t: [15.25, 4.5, 0.5], proj: true, mat: 'metal2' });
		c.push({ f: [0.75, 0.5, 2.5], t: [15.25, 4.5, 2.75], proj: true, mat: 'metal2' });
		//barre anti-panique (face avant, côté poussée)
		c.push({ f: [1.5, 13.4, -1.2], t: [3, 15.6, 0.5], mat: 'metal' });
		c.push({ f: [12.5, 13, -1.6], t: [15.2, 16, 0.5], mat: 'metal' });
		c.push({ f: [3, 13.9, -1.0], t: [12.5, 15.1, -0.2], mat: 'edge2' });
		//face arrière : béquille + cylindre
		c.push({ f: [13.7, 13, 2.5], t: [14.9, 18.5, 2.9], mat: 'metal' });
		c.push({ f: [13.9, 16.4, 2.9], t: [14.7, 17.2, 3.6], mat: 'metal' });
		c.push({ f: [10.8, 16.4, 3.6], t: [14.7, 17.2, 4.2], mat: 'metal' });
		//ferme-porte en haut, côté avant
		c.push({ f: [1, 29.2, -1.2], t: [6.5, 30.8, 0.5], mat: 'metal2' });
		c.push({ f: [5.5, 29.6, -2.0], t: [12, 30.4, -1.2], mat: 'metal2' });
		for (const y of [3, 15, 27])
			c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#4b5a57', 8, 0.05));
		//chant / feuillure : liseré plus sombre sur le pourtour
		groove(cv, area(0.4, 0.4, 15.6, 31.6));
		//éclats de peinture
		const R = rng(42);
		for (let i = 0; i < 14; i++)
		{
			const c = Math.floor(R() * 32), r = Math.floor(R() * 64);
			cv.shade(c, r, 0.86 + R() * 0.25);
		}
		//oculus : verre armé (treillis)
		const g = area(5, 19, 11, 27);
		fillArea(cv, g, glass('#c9dcd8', 11, 110));
		for (let r = g[1]; r < g[3]; r++)
			for (let c = g[0]; c < g[2]; c++)
				if ((c - g[0]) % 4 === 2 || (r - g[1]) % 4 === 2)
					cv.set(c, r, [88, 92, 94], 150);
		//parcloses
		for (const a of [area(4.5, 18.5, 11.5, 19), area(4.5, 27, 11.5, 27.5), area(4.5, 19, 5, 27), area(11, 19, 11.5, 27)])
			fillArea(cv, a, metal('#8f9396', 6, 0.2));
		//plaque de protection inox brossé + vis
		const kp = area(0.75, 0.5, 15.25, 4.5);
		fillArea(cv, kp, brushed('#b3b7ba', 12));
		raisedPanel(cv, kp, brushed('#b3b7ba', 12), 1);
		for (const c of [kp[0] + 2, kp[2] - 3])
			for (const r of [kp[1] + 2, kp[3] - 3])
				cv.set(c, r, [90, 92, 95]);
		//plaque de béquille arrière (visible côté avant en miroir : plaque de tirage)
		const pl = area(13.7, 13, 14.9, 18.5);
		fillArea(cv, pl, metal('#bfc3c6', 5, 0.25));
		cv.set(pl[0] + 1, pl[1] + 3, [30, 30, 32]);
		cv.set(pl[0] + 1, pl[1] + 4, [30, 30, 32]);
		//pictogramme « sortie » au-dessus de la barre
		const sg = area(6, 16.5, 10, 18);
		fillArea(cv, sg, (c, r) => [40, 140, 70, 255]);
		cv.set(sg[0] + 2, sg[1] + 1, [235, 240, 235]);
		cv.set(sg[0] + 4, sg[1] + 1, [235, 240, 235]);
		cv.set(sg[0] + 5, sg[1] + 1, [235, 240, 235]);
	}
});

//porte de chalet : planches verticales, pentures en fer forgé clouées, loquet à poucier
DOORS.push({
	name: 'chalet_door',
	patches: { edge: wood('#7d5230', 13, false, 1.3), metal: metal('#2c2b2b', 7, 0.25), metal2: metal('#3a3735', 8, 0.25),
		wood2: wood('#734a2a', 15, false, 1.3) },
	cubes: (() =>
	{
		const c = [];
		//planches légèrement décalées en profondeur
		const xs = [0, 3.25, 6.5, 9.75, 13, 16], dz = [0, 0.1, -0.05, 0.08, 0];
		for (let i = 0; i < 5; i++)
			c.push({ f: [xs[i], 0, 0.5 + dz[i]], t: [xs[i + 1], 32, 2.5 + dz[i] * 0.5], proj: true, mat: 'edge' });
		//traverses et écharpe (face arrière)
		c.push({ f: [0.5, 3, 2.5], t: [15.5, 6, 3.2], mat: 'wood2' });
		c.push({ f: [0.5, 26, 2.5], t: [15.5, 29, 3.2], mat: 'wood2' });
		c.push({ f: [0.5, 14.5, 2.5], t: [15.5, 17.5, 3.2], mat: 'wood2' });
		c.push({ f: [6.5, 4.8, 2.5], t: [9.5, 15.2, 3.1], mat: 'wood2', rotZ: -48 });
		c.push({ f: [6.5, 16.8, 2.5], t: [9.5, 27.2, 3.1], mat: 'wood2', rotZ: -48 });
		//pentures en fer forgé (face avant)
		c.push({ f: [0, 4.5, 0.1], t: [11, 5.9, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [0, 26.1, 0.1], t: [11, 27.5, 0.5], proj: true, mat: 'metal' });
		//gonds
		for (const y of [4.3, 25.9])
			c.push({ f: [-0.7, y, 0.1], t: [0.4, y + 1.8, 1.2], mat: 'metal2' });
		//loquet à poucier : platine, poignée, poucier
		c.push({ f: [12.6, 13, 0.1], t: [14.2, 19, 0.5], mat: 'metal' });
		c.push({ f: [13.1, 14.2, -1.2], t: [13.7, 17.8, -0.6], mat: 'metal' });
		c.push({ f: [13.1, 14.2, -0.6], t: [13.7, 14.7, 0.1], mat: 'metal' });
		c.push({ f: [13.1, 17.3, -0.6], t: [13.7, 17.8, 0.1], mat: 'metal' });
		c.push({ f: [13.15, 18.3, -0.9], t: [13.65, 18.7, 0.1], mat: 'metal' });
		//côté arrière : clenche
		c.push({ f: [11.5, 17, 3.2], t: [15, 17.6, 3.6], mat: 'metal' });
		c.push({ f: [14.3, 16.2, 3.2], t: [15.2, 17, 3.8], mat: 'metal' });
		return c;
	})(),
	paint(cv)
	{
		const xs = [0, 3.25, 6.5, 9.75, 13, 16];
		for (let i = 0; i < 5; i++)
		{
			const a = area(xs[i], 0, xs[i + 1], 32);
			fillArea(cv, a, wood(['#7d5230', '#76492b', '#835733', '#7a4f2e', '#80542f'][i], 30 + i, true, 1.4));
			//joints entre planches
			line(cv, a[0], 0, a[0] + 1, 64, 0.55);
			line(cv, a[2] - 1, 0, a[2], 64, 0.85);
		}
		//noeuds du bois
		const R = rng(7);
		for (let i = 0; i < 6; i++)
		{
			const cx = 2 + R() * 28, cy = 3 + R() * 58;
			disc(cv, cx, cy, 1.4, [70, 42, 22]);
			disc(cv, cx, cy, 0.7, [48, 28, 15]);
		}
		//pentures : fer noir, bout arrondi, clous
		for (const y of [4.5, 26.1])
		{
			const a = area(0, y, 11, y + 1.4);
			fillArea(cv, a, metal('#2c2b2b', 7, 0.1));
			for (let c = a[0]; c < a[2]; c++)
				cv.shade(c, a[1], 1.5);
			disc(cv, a[0] + 0.5, (a[1] + a[3]) / 2, 2.2, [44, 43, 42]);
			for (let c = a[0] + 2; c < a[2] - 1; c += 5)
			{
				cv.set(c, a[1] + 1, [95, 92, 88]);
				cv.set(c, a[1] + 2, [20, 20, 20]);
			}
		}

		//bas de porte assombri (humidité)
		for (let r = 58; r < 64; r++)
			line(cv, 0, r, 32, r + 1, 0.98 - (r - 58) * 0.025);
	}
});
//#end

//#region constructeur de portes
function tint(h, k)
{
	const c = hex(h).map(v => Math.max(0, Math.min(255, Math.round(v * k))));
	return '#' + c.map(v => v.toString(16).padStart(2, '0')).join('');
}

class Builder
{
	constructor(name, o = {})
	{
		Object.assign(this, { name, cubes: [], ops: [], patches: {}, translucent: true }, o);
		this.paint = cv => this.ops.forEach(op => op(cv));
	}
	add(f, t, mat, proj = false, extra = {})
	{
		this.cubes.push({ f, t, mat, proj, ...extra });
		return this;
	}
	op(fn)
	{
		this.ops.push(fn);
		return this;
	}
	fill(r, fn)
	{
		return this.op(cv => fillArea(cv, area(...r), fn));
	}
	/** Vantail plein (z0..z1) percé de trous rectangulaires [x0, y0, x1, y1]. */
	leaf(holes = [], mat = 'edge', z0 = 0.5, z1 = 2.5, bounds = [0, 0, 16, 32])
	{
		const [bx0, by0, bx1, by1] = bounds;
		const ys = [...new Set([by0, by1, ...holes.flatMap(h => [h[1], h[3]])])].filter(y => y >= by0 && y <= by1).sort((a, b) => a - b);
		for (let i = 0; i + 1 < ys.length; i++)
		{
			const ya = ys[i], yb = ys[i + 1], ym = (ya + yb) / 2;
			const cut = holes.filter(h => h[1] < ym && h[3] > ym).map(h => [h[0], h[2]]).sort((a, b) => a[0] - b[0]);
			let x = bx0;
			for (const [h0, h1] of cut)
			{
				if (h0 > x)
					this.add([x, ya, z0], [h0, yb, z1], mat, true);
				x = Math.max(x, h1);
			}
			if (x < bx1)
				this.add([x, ya, z0], [bx1, yb, z1], mat, true);
		}
		return this;
	}
	/** Aspect menuisé : traverses (veinage horizontal) puis montants (veinage vertical) et joints. */
	joinery(base, seed, stile = 2, rails = [])
	{
		this.fill([0, 0, 16, 32], wood(base, seed, false));
		this.fill([0, 0, stile, 32], wood(tint(base, 1.03), seed + 1, true));
		this.fill([16 - stile, 0, 16, 32], wood(tint(base, 1.03), seed + 2, true));
		return this.op(cv =>
		{
			for (const x of [stile, 16 - stile])
				line(cv, colOf(x), 0, colOf(x) + 1, 64, 0.82);
			for (const y of rails)
				line(cv, colOf(16 - stile), rowOf(y), colOf(stile), rowOf(y) + 1, 0.85);
		});
	}
	/** Panneau en relief des deux côtés. */
	panel(r, fn, o = {})
	{
		const [x0, y0, x1, y1] = r, d = o.depth ?? 0.5, mat = o.mat || 'wood2';
		this.add([x0, y0, 0.5 - d], [x1, y1, 0.5], mat, true);
		this.add([x0, y0, 2.5], [x1, y1, 2.5 + d], mat, true);
		return this.op(cv =>
		{
			const a = area(...r);
			raisedPanel(cv, a, fn, o.bevel ?? 2, true, o.str ?? 1);
			if (o.groove !== false)
				groove(cv, [a[0] + 3, a[1] + 3, a[2] - 3, a[3] - 3], o.str ?? 1);
		});
	}
	/** Vitrage (ou papier) dans une ouverture. */
	glass(r, fn = glass('#cfe7ea', 7, 80), seal = 0.45)
	{
		this.add([r[0], r[1], 1.3], [r[2], r[3], 1.7], 'glassEdge', true);
		return this.op(cv =>
		{
			const a = area(...r);
			fillArea(cv, a, fn);
			if (seal)
				for (let c = a[0]; c < a[2]; c++)
					for (let rr = a[1]; rr < a[3]; rr++)
						if (c === a[0] || rr === a[1] || c === a[2] - 1 || rr === a[3] - 1)
						{
							const p = cv.get(c, rr);
							cv.set(c, rr, mul(p, seal), Math.max(p[3], 220));
						}
		});
	}
	/** Petits bois / barreaux dans une ouverture : cols verticaux, rows horizontaux. */
	bars(r, cols, rows, w, fn, mat = 'wood2', z0 = 0.9, z1 = 2.1)
	{
		const [x0, y0, x1, y1] = r, rects = [];
		for (let i = 1; i <= cols; i++)
		{
			const x = x0 + (x1 - x0) * i / (cols + 1);
			rects.push([x - w / 2, y0, x + w / 2, y1]);
		}
		for (let j = 1; j <= rows; j++)
		{
			const y = y0 + (y1 - y0) * j / (rows + 1);
			rects.push([x0, y - w / 2, x1, y + w / 2]);
		}
		for (const b of rects)
			this.add([b[0], b[1], z0], [b[2], b[3], z1], mat, true);
		return this.op(cv =>
		{
			for (const b of rects)
				raisedPanel(cv, area(...b), fn, 1, false, 0.7);
		});
	}
	hinges(ys = [4, 15, 26], mat = 'metal2')
	{
		for (const y of ys)
			this.add([-0.5, y, 2.2], [0.5, y + 3, 3.2], mat);
		return this;
	}
	/** Béquille sur plaque des deux côtés. */
	lever(fn, o = {})
	{
		const y = o.y ?? 16, px = o.plate ?? true;
		if (px)
		{
			this.add([13.9, y - 4, 0.1], [15.1, y + 2, 0.5], 'metal', true);
			this.add([13.9, y - 4, 2.5], [15.1, y + 2, 2.9], 'metal', true);
			this.op(cv =>
			{
				const a = area(13.9, y - 4, 15.1, y + 2);
				raisedPanel(cv, a, fn, 1, false, 0.6);
				if (o.key !== false)
				{
					cv.set(a[0] + 1, a[1] + 8, [25, 22, 18]);
					cv.set(a[0] + 1, a[1] + 9, [35, 30, 25]);
				}
			});
		}
		this.add([14.1, y, -0.6], [14.9, y + 0.8, 0.1], 'metal');
		this.add([11, y, -1.2], [14.9, y + 0.8, -0.6], 'metal');
		this.add([14.1, y, 2.9], [14.9, y + 0.8, 3.6], 'metal');
		return this.add([11, y, 3.6], [14.9, y + 0.8, 4.2], 'metal');
	}
	/** Bouton rond sur rosace. */
	knob(fn, y = 16)
	{
		this.add([13.3, y - 0.8, 0.1], [14.9, y + 0.8, 0.5], 'metal', true);
		this.add([13.3, y - 0.8, 2.5], [14.9, y + 0.8, 2.9], 'metal', true);
		this.add([13.5, y - 0.6, -1.1], [14.7, y + 0.6, 0.1], 'metal');
		this.add([13.5, y - 0.6, 2.9], [14.7, y + 0.6, 4.1], 'metal');
		return this.op(cv => raisedPanel(cv, area(13.3, y - 0.8, 14.9, y + 0.8), fn, 1, false, 0.6));
	}
	/** Anneau / poignée de tirage en fer (étrier) des deux côtés. */
	ring(fn, y = 15)
	{
		for (const [p0, p1, h0, h1] of [[0.1, 0.5, -1.1, -0.5], [2.5, 2.9, 3.5, 4.1]])
		{
			this.add([13.1, y - 0.5, p0], [14.3, y + 4.5, p1], 'metal', true);
			this.add([13.4, y, h0], [14, y + 4, h1], 'metal');
			const inner = p0 < 1 ? [h1, p0] : [p1, h0];
			this.add([13.4, y, inner[0]], [14, y + 0.5, inner[1]], 'metal');
			this.add([13.4, y + 3.5, inner[0]], [14, y + 4, inner[1]], 'metal');
		}
		return this.op(cv => raisedPanel(cv, area(13.1, y - 0.5, 14.3, y + 4.5), fn, 1, false, 0.6));
	}
	/** Clous / rivets peints. */
	studs(points, col = [40, 38, 36], hi = [120, 116, 110])
	{
		return this.op(cv =>
		{
			for (const [x, y] of points)
			{
				const c = colOf(x), r = rowOf(y);
				if (cv.k > 1)
				{
					//Réaliste : tête de rivet bombée, reflet et ombre portée
					disc(cv, c + 1.15, r + 1.15, 0.95, [0, 0, 0], 70);
					disc(cv, c + 1, r + 1, 0.85, mix(col, hi, 0.45));
					disc(cv, c + 0.75, r + 0.75, 0.28, hi);
					continue;
				}
				cv.set(c, r, hi);
				cv.set(c + 1, r, col);
				cv.set(c, r + 1, col);
				cv.set(c + 1, r + 1, mul(col, 0.7));
			}
		});
	}
}

function woodPatches(base, seed, hw = '#3a3a3c', hinge = '#38383a')
{
	return { edge: wood(base, seed, false), wood2: wood(tint(base, 1.06), seed + 4, false), metal: metal(hw, seed + 1, 0.45),
		metal2: metal(hinge, seed + 2, 0.3), glassEdge: (c, r) => [130, 175, 170, 200], dark: paint('#1d1f22', 2) };
}
const IRON = metal('#3a3a3c', 31, 0.25), BRASS = metal('#b8913a', 32, 0.2), CHROME = metal('#c7ccd2', 33, 0.3);
const GOLD = metal('#d9b23c', 34, 0.25);
//#end

//#region portes vanilla en 3D (l'objet reste l'objet vanilla : pas d'icône)
{
	//chêne : 4 carreaux en haut, 4 panneaux
	const base = '#a5814c', b = new Builder('oak_door', { icon: null, patches: woodPatches(base, 40, '#2f2f31') });
	const win = [3, 21, 13, 29.5];
	b.leaf([win]).joinery(base, 41, 2, [19.5, 11]);
	for (const r of [[2.75, 3, 7.5, 10], [8.5, 3, 13.25, 10], [2.75, 12, 7.5, 19], [8.5, 12, 13.25, 19]])
		b.panel(r, wood(tint(base, 1.05), 42 + r[1], true));
	b.glass(win).bars(win, 1, 1, 1, wood(base, 45, true)).lever(IRON, { key: false }).hinges();
	DOORS.push(b);
}
{
	//sapin : planches verticales, pentures en fer, petit judas grillagé, anneau
	const base = '#6b4f2e', b = new Builder('spruce_door', { icon: null, patches: woodPatches(base, 50, '#2c2b2b') });
	const win = [6, 24, 10, 28.5];
	b.leaf([win]);
	const xs = [0, 4, 8, 12, 16];
	for (let i = 0; i < 4; i++)
		b.fill([xs[i], 0, xs[i + 1], 32], wood(tint(base, [1, 0.95, 1.04, 0.97][i]), 51 + i, true, 1.3));
	b.op(cv =>
	{
		for (const x of xs.slice(1, -1))
			line(cv, colOf(x), 0, colOf(x) + 1, 64, 0.55);
	});
	for (const y of [5, 26])
	{
		b.add([0, y, 0.1], [12, y + 1.4, 0.5], 'metal', true);
		b.fill([0, y, 12, y + 1.4], metal('#2c2b2b', 52, 0.1));
		b.studs([2, 5.5, 8.5, 11].map(x => [x, y + 0.9]), [25, 25, 25], [95, 92, 88]);
	}
	b.glass(win).bars(win, 1, 1, 0.5, metal('#2c2b2b', 53, 0.2), 'metal2');
	b.ring(IRON).hinges([5, 26]);
	DOORS.push(b);
}
{
	//bouleau : 6 carreaux en haut, 2 panneaux bas
	const base = '#d7c58a', b = new Builder('birch_door', { icon: null, patches: woodPatches(base, 60, '#c7ccd2', '#b9bdc2') });
	const win = [2.75, 17, 13.25, 29.5];
	b.leaf([win]).joinery(base, 61, 2.75, [15.5]);
	//taches noires de l'écorce de bouleau sur les montants
	b.op(cv =>
	{
		const R = rng(62);
		for (let i = 0; i < 10; i++)
		{
			const c = R() < 0.5 ? Math.floor(R() * 5) : 27 + Math.floor(R() * 5), r = Math.floor(R() * 62);
			cv.set(c, r, [60, 56, 50]);
			cv.set(c + 1, r, [80, 74, 66]);
		}
	});
	b.panel([2.75, 3, 13.25, 14.5], wood(tint(base, 1.04), 63, true));
	b.glass(win).bars(win, 1, 2, 0.9, wood(base, 64, true)).knob(CHROME).hinges([4, 26]);
	DOORS.push(b);
}
{
	//acajou (jungle) : fenêtre en croix, 2 panneaux sculptés
	const base = '#a8714e', b = new Builder('jungle_door', { icon: null, patches: woodPatches(base, 70, '#b8913a') });
	const win = [3.5, 21.5, 12.5, 29];
	b.leaf([win]).joinery(base, 71, 2.25, [20]);
	for (const r of [[2.75, 3, 13.25, 10.5], [2.75, 12, 13.25, 19.5]])
		b.panel(r, wood(tint(base, 1.05), 72 + r[1], false)).op(cv =>
		{
			//motif de feuille sculpté au centre du panneau
			const a = area(...r), cx = (a[0] + a[2]) / 2, cy = (a[1] + a[3]) / 2;
			for (let i = -5; i <= 5; i++)
			{
				cv.shade(Math.round(cx + i), Math.round(cy), 0.8);
				cv.shade(Math.round(cx + i), Math.round(cy - 3 + Math.abs(i) / 2), 0.86);
				cv.shade(Math.round(cx + i), Math.round(cy + 3 - Math.abs(i) / 2), 1.1);
			}
		});
	b.glass(win).bars(win, 1, 1, 1, wood(base, 73, true)).knob(BRASS).hinges();
	DOORS.push(b);
}
{
	//acacia : deux fenêtres hautes à barreaux, panneau bas en planches en chevron
	const base = '#b4612f', b = new Builder('acacia_door', { icon: null, patches: woodPatches(base, 80, '#2f2f31') });
	const w1 = [3, 19, 7.25, 29.5], w2 = [8.75, 19, 13, 29.5];
	b.leaf([w1, w2]).joinery(base, 81, 2.25, [17.5]);
	b.fill([7.25, 17.5, 8.75, 30.5], wood(tint(base, 1.03), 82, true));
	b.panel([2.75, 3, 13.25, 16], wood(base, 83, true), { groove: false }).op(cv =>
	{
		const a = area(2.75, 3, 13.25, 16);
		for (let r = a[1] + 2; r < a[3] - 2; r++)
			for (let c = a[0] + 2; c < a[2] - 2; c++)
			{
				const m = (c - a[0]) - (a[2] - a[0]) / 2;
				if ((Math.abs(m) + r) % 5 === 0)
					cv.shade(c, r, 0.78);
			}
	});
	for (const w of [w1, w2])
		b.glass(w).bars(w, 0, 2, 0.8, wood(base, 84, false));
	b.lever(IRON, { key: false }).hinges();
	DOORS.push(b);
}
{
	//chêne noir : porte massive cloutée, grille en fer en haut
	const base = '#4a2f17', b = new Builder('dark_oak_door', { icon: null, patches: woodPatches(base, 90, '#2c2b2b') });
	const win = [3, 23, 13, 29.5];
	b.leaf([win]).joinery(base, 91, 2.5, [21.5, 12.5]);
	for (const r of [[3, 3, 7.5, 11], [8.5, 3, 13, 11], [3, 14, 7.5, 20.5], [8.5, 14, 13, 20.5]])
		b.panel(r, wood(tint(base, 1.08), 92 + r[1], true));
	b.studs([[1.25, 2], [1.25, 9], [1.25, 16], [1.25, 23], [1.25, 30], [14.75, 2], [14.75, 9], [14.75, 16], [14.75, 23], [14.75, 30],
		[8, 12], [8, 22]]);
	b.glass(win, glass('#b8cfd0', 93, 70)).bars(win, 3, 0, 0.6, metal('#2c2b2b', 94, 0.2), 'metal2', 0.7, 2.3);
	b.ring(IRON).hinges([4, 15, 26]);
	DOORS.push(b);
}
{
	//palétuvier : grande fenêtre à croisillons, panneau bas double moulure
	const base = '#7a302b', b = new Builder('mangrove_door', { icon: null, patches: woodPatches(base, 100, '#b8913a') });
	const win = [3, 18, 13, 29.5];
	b.leaf([win]).joinery(base, 101, 2.25, [16.5]);
	b.panel([2.75, 3, 13.25, 15], wood(tint(base, 1.07), 102, true)).op(cv =>
	{
		const a = area(2.75, 3, 13.25, 15);
		groove(cv, [a[0] + 5, a[1] + 5, a[2] - 5, a[3] - 5]);
	});
	b.glass(win).bars(win, 2, 2, 0.7, wood(base, 103, true)).lever(BRASS).hinges();
	DOORS.push(b);
}
{
	//cerisier : fenêtre aux coins arrondis, panneaux, bouton doré
	const base = '#e3b3ad', b = new Builder('cherry_door', { icon: null, patches: woodPatches(base, 110, '#d9b23c', '#b9a06a') });
	const win = [3.5, 18.5, 12.5, 29];
	b.leaf([win]).joinery(base, 111, 2.5, [17]);
	for (const r of [[3, 3, 7.5, 15.5], [8.5, 3, 13, 15.5]])
		b.panel(r, wood(tint(base, 1.03), 112 + r[0], true));
	b.glass(win, glass('#f4dde0', 113, 85)).bars(win, 1, 0, 0.8, wood(base, 114, true));
	//coins arrondis de la fenêtre (bois peint par-dessus le verre)
	b.op(cv =>
	{
		const a = area(...win), fn = wood(base, 111, false);
		for (const [cx, cy] of [[a[0], a[1]], [a[2] - 1, a[1]], [a[0], a[3] - 1], [a[2] - 1, a[3] - 1]])
			for (let i = 0; i < 3; i++)
				for (let j = 0; j < 3 - i; j++)
					cv.set(cx + (cx === a[0] ? i : -i), cy + (cy === a[1] ? j : -j), fn(cx, cy));
	});
	b.knob(GOLD).hinges([4, 26]);
	DOORS.push(b);
}
{
	//bambou : tiges verticales avec noeuds, deux liens horizontaux
	const base = '#c9b44f', b = new Builder('bamboo_door', { icon: null, patches: woodPatches(base, 120, '#6b4f2e', '#38383a') });
	const xs = [0, 3.2, 6.4, 9.6, 12.8, 16];
	for (let i = 0; i < 5; i++)
	{
		const dz = i % 2 ? 0.15 : -0.1;
		b.add([xs[i], 0, 0.5 + dz], [xs[i + 1], 32, 2.5 - dz], 'edge', true);
		b.fill([xs[i], 0, xs[i + 1], 32], (c, r) =>
		{
			const a = area(xs[i], 0, xs[i + 1], 32), t = (c - a[0] + 0.5) / (a[2] - a[0]);
			const k = 0.78 + 0.32 * Math.sin(t * Math.PI) + 0.03 * hash(c, r, i);
			const node = (r + i * 5) % 14 === 0 ? 0.7 : (r + i * 5) % 14 === 1 ? 1.12 : 1;
			return [...mul(hex(tint(base, [1, 0.96, 1.03, 0.98, 1.01][i])), k * node), 255];
		});
	}
	for (const y of [5, 25.5])
	{
		b.add([0, y, -0.2], [16, y + 1.5, 0.5], 'wood2', true);
		b.add([0, y, 2.5], [16, y + 1.5, 3.2], 'wood2', true);
		b.fill([0, y, 16, y + 1.5], (c, r) =>
		{
			const a = area(0, y, 16, y + 1.5), t = (r - a[1] + 0.5) / (a[3] - a[1]);
			return [...mul(hex('#b59a3d'), 0.8 + 0.3 * Math.sin(t * Math.PI) + (c % 10 === 0 ? -0.2 : 0)), 255];
		});
	}
	b.ring(metal('#6b4f2e', 121, 0.2)).hinges([3, 27]);
	DOORS.push(b);
}
for (const [name, base, accent, glow] of [['crimson_door', '#6a344b', '#b8913a', '#ff7a3a'], ['warped_door', '#2b6e69', '#b8913a', '#47e0c8']])
{
	//bois du Nether : tiges striées, fenêtre à barreaux dorés, veines lumineuses
	const b = new Builder(name, { icon: null, patches: woodPatches(base, name.length * 13, accent) });
	const win = [3.5, 21, 12.5, 29];
	b.leaf([win]).joinery(base, name.length * 13 + 1, 2.5, [19.5]);
	b.op(cv =>
	{
		const R = rng(name.length * 7);
		//fines veines lumineuses le long des montants
		for (let i = 0; i < 6; i++)
		{
			const c = i % 2 ? 1 + Math.floor(R() * 3) : 28 + Math.floor(R() * 3);
			const r0 = Math.floor(R() * 52), len = 5 + Math.floor(R() * 7);
			for (let r = r0; r < r0 + len; r++)
			{
				const p = cv.get(c, r);
				cv.set(c, r, mix(p, hex(glow), 0.55 - 0.3 * Math.abs((r - r0) / len - 0.5)), 255);
			}
		}
	});
	for (const r of [[3, 3, 7.5, 18], [8.5, 3, 13, 18]])
		b.panel(r, wood(tint(base, 1.06), r[0] * 3, true));
	b.glass(win, glass(name === 'warped_door' ? '#bfe9e2' : '#f0cfc4', 9, 80)).bars(win, 2, 0, 0.6, metal(accent, 5, 0.3), 'metal', 0.8, 2.2);
	b.lever(metal(accent, 6, 0.3)).hinges();
	DOORS.push(b);
}
{
	//fer : tôle d'acier, panneaux emboutis, judas à barreaux, rivets
	const b = new Builder('iron_door', { icon: null, patches: { edge: brushed('#bfc3c6', 130), wood2: brushed('#c8ccce', 131), metal: metal('#9ea3a6', 132, 0.4),
		metal2: metal('#7d8184', 133, 0.3), glassEdge: (c, r) => [130, 170, 170, 200], dark: paint('#1d1f22', 2) } });
	const win = [4.5, 22, 11.5, 28.5];
	b.leaf([win]);
	b.fill([0, 0, 16, 32], brushed('#bfc3c6', 130)).op(cv => groove(cv, area(0.5, 0.5, 15.5, 31.5), 0.8));
	for (const r of [[2.5, 3, 13.5, 10], [2.5, 11.5, 13.5, 19.5]])
		b.panel(r, brushed('#c9cdd0', 134 + r[1]), { str: 0.8 });
	b.studs([1.25, 4.5, 8, 11.5, 14.75].flatMap(x => [[x, 1.25], [x, 30.75]]).concat([[1.25, 8], [1.25, 16], [1.25, 24], [14.75, 8], [14.75, 16],
		[14.75, 24]]), [110, 114, 116], [225, 228, 230]);
	b.glass(win, glass('#c9dcd8', 135, 90)).bars(win, 2, 0, 0.6, metal('#8a8e91', 136, 0.3), 'metal2', 0.7, 2.3);
	b.add([13.6, 14, 0.1], [15, 18, 0.5], 'metal', true).add([13.6, 14, 2.5], [15, 18, 2.9], 'metal', true);
	b.op(cv => raisedPanel(cv, area(13.6, 14, 15, 18), metal('#9ea3a6', 137, 0.2), 1, false, 0.6));
	b.hinges([4, 15, 26]);
	DOORS.push(b);
}
//#end

//#region portes du mod en 3D (les icônes remplacent les anciennes)
{
	//porte vitrée en bois (coulissante)
	const base = '#a5814c', b = new Builder('wood_sliding_door', { icon: 'item/sliding_door_wood', patches: woodPatches(base, 140, '#2f2f31') });
	const w1 = [2.25, 17, 13.75, 29.75], w2 = [2.25, 2.25, 13.75, 15.5];
	b.leaf([w1, w2]).joinery(base, 141, 2.25, [16.25]);
	b.glass(w1).glass(w2);
	//poignée cuvette encastrée
	b.add([14.3, 13, -0.3], [15.3, 19, 0.5], 'metal', true).add([14.3, 13, 2.5], [15.3, 19, 3.3], 'metal', true);
	b.op(cv =>
	{
		const a = area(14.3, 13, 15.3, 19);
		fillArea(cv, a, metal('#3a3a3c', 142, 0.2));
		groove(cv, [a[0], a[1] + 1, a[2], a[3] - 1]);
	});
	DOORS.push(b);
}
{
	//porte vitrée en fer (coulissante) : cadre acier, barre de tirage horizontale
	const b = new Builder('iron_sliding_door', { icon: 'item/sliding_door_iron', patches: { edge: brushed('#9aa0a4', 150), metal: metal('#cfd3d8', 151, 0.6),
		metal2: metal('#7d8184', 152, 0.3), glassEdge: (c, r) => [120, 170, 160, 200], dark: paint('#1d1f22', 2) } });
	const win = [2, 2.5, 14, 29.5];
	b.leaf([win]).fill([0, 0, 16, 32], brushed('#9aa0a4', 150)).op(cv =>
	{
		raisedPanel(cv, area(0, 0, 2, 32), brushed('#a3a9ad', 153), 1, false, 0.6);
		raisedPanel(cv, area(14, 0, 16, 32), brushed('#a3a9ad', 153), 1, false, 0.6);
	});
	b.glass(win, glass('#d2e6ea', 154, 70));
	for (const [z0, z1, s0, s1] of [[-1.6, -1, -1, 0.5], [4, 4.6, 2.5, 4]])
	{
		b.add([3, 15.2, z0], [13, 15.8, z1], 'metal');
		b.add([3.5, 15.25, s0], [4, 15.75, s1], 'metal').add([12, 15.25, s0], [12.5, 15.75, s1], 'metal');
	}
	DOORS.push(b);
}
{
	//porte de prison : barreaux ronds, traverses plates, coffre de serrure
	const b = new Builder('jail_door', { icon: 'item/jail_door', patches: { edge: metal('#45484b', 160, 0.35), metal: metal('#55585b', 161, 0.3),
		metal2: metal('#3a3c3e', 162, 0.3), dark: paint('#1d1f22', 2) } });
	const ironFn = metal('#4b4e51', 163, 0.25);
	for (const r of [[0, 0, 1.5, 32], [14.5, 0, 16, 32], [1.5, 0, 14.5, 1.5], [1.5, 30, 14.5, 32], [1.5, 14.5, 14.5, 16]])
	{
		b.add([r[0], r[1], 0.5], [r[2], r[3], 2.5], 'edge', true);
		b.op(cv => raisedPanel(cv, area(...r), ironFn, 1, false, 0.8));
	}
	for (let i = 0; i < 4; i++)
	{
		const x = 3.6 + i * 2.95;
		b.add([x - 0.5, 1.5, 1], [x + 0.5, 30, 2], 'metal', true);
		b.fill([x - 0.5, 1.5, x + 0.5, 30], (c, r) => [...mul(hex('#55585b'), c % 2 ? 0.75 : 1.15), 255]);
	}
	b.studs([[0.75, 15.25], [15.25, 15.25], [0.75, 1], [15.25, 1], [0.75, 31], [15.25, 31]], [30, 30, 32], [120, 122, 125]);
	b.add([12, 12.5, -0.6], [15.8, 17.5, 3.6], 'metal2');
	b.add([12.8, 14, -1.1], [13.6, 16, -0.6], 'dark');
	DOORS.push(b);
}
{
	//porte de laboratoire (levante) : panneau blanc, hublot, bandes de sécurité
	const b = new Builder('laboratory_door', { icon: 'item/laboratory_door', patches: { edge: paint('#d9dee2', 170), wood2: paint('#c7cdd2', 171),
		metal: metal('#9ea3a6', 172, 0.5), metal2: metal('#6d7275', 173, 0.3), glassEdge: (c, r) => [120, 170, 170, 200] } });
	const win = [4, 18.5, 12, 27];
	b.leaf([win]).fill([0, 0, 16, 32], paint('#d9dee2', 170, 0.03)).op(cv => groove(cv, area(0.5, 0.5, 15.5, 31.5), 0.7));
	b.fill([0, 2.5, 16, 6], (c, r) => ((c + r) % 8 < 4 ? [235, 190, 30, 255] : [30, 30, 32, 255]));
	b.op(cv => groove(cv, area(0, 2.5, 16, 6), 0.6));
	for (const r of [[3.5, 18, 12.5, 18.5], [3.5, 27, 12.5, 27.5], [3.5, 18.5, 4, 27], [12, 18.5, 12.5, 27]])
	{
		b.add([r[0], r[1], 0], [r[2], r[3], 0.5], 'metal2', true).add([r[0], r[1], 2.5], [r[2], r[3], 3], 'metal2', true);
		b.fill(r, metal('#6d7275', 174, 0.3));
	}
	b.glass(win, glass('#cfe6ee', 175, 75));
	b.panel([3, 9, 13, 15.5], paint('#c7cdd2', 171, 0.03), { str: 0.6, depth: 0.3 });
	b.add([7, 11.5, -0.5], [9, 12.5, 0.2], 'metal').add([7, 11.5, 2.8], [9, 12.5, 3.5], 'metal');
	b.op(cv =>
	{
		//voyant d'état vert
		const a = area(13.5, 20, 14.5, 21);
		fillArea(cv, a, (c, r) => [60, 220, 110, 255]);
	});
	DOORS.push(b);
}
{
	//porte d'usine (s'ouvre en deux) : tôle rivetée, nervures, bandes de danger à la jonction
	const b = new Builder('factory_door', { icon: 'item/factory_door', patches: { edge: brushed('#7f8589', 180), wood2: brushed('#8a9094', 181),
		metal: metal('#5a5f63', 182, 0.4), metal2: metal('#4a4e51', 183, 0.3) } });
	b.leaf([]).fill([0, 0, 16, 32], brushed('#7f8589', 180)).op(cv => groove(cv, area(0.5, 0.5, 15.5, 31.5), 0.8));
	b.fill([0, 14, 16, 18], (c, r) => ((c - r + 64) % 8 < 4 ? [235, 190, 30, 255] : [30, 30, 32, 255]));
	b.op(cv =>
	{
		line(cv, 0, rowOf(16), 32, rowOf(16) + 1, 0.4);
		groove(cv, area(0, 14, 16, 18), 0.6);
	});
	for (const y of [3, 7.5, 22.5, 27])
	{
		b.add([1.5, y, 0], [14.5, y + 1.5, 0.5], 'wood2', true).add([1.5, y, 2.5], [14.5, y + 1.5, 3], 'wood2', true);
		b.op(cv => raisedPanel(cv, area(1.5, y, 14.5, y + 1.5), brushed('#8a9094', 184 + y), 1, true, 0.7));
	}
	b.studs([1, 4, 7, 9, 12, 15].flatMap(x => [[x, 1], [x, 12.5], [x, 19.5], [x, 31]]), [70, 74, 76], [180, 184, 186]);
	DOORS.push(b);
}
{
	//porte shoji (coulissante) : cadre sombre, quadrillage kumiko, papier washi translucide
	const base = '#3b2a1c', b = new Builder('shoji_door', { icon: 'item/shoji_door', patches: woodPatches(base, 190), });
	b.patches.glassEdge = (c, r) => [235, 228, 210, 230];
	const pane = [1.5, 1.5, 14.5, 30.5];
	b.leaf([pane], 'edge', 0.75, 2.25).fill([0, 0, 16, 32], wood(base, 191, true)).op(cv => groove(cv, area(0, 0, 16, 32), 0.6));
	b.glass(pane, (c, r) => [...mul([240, 233, 214], 0.96 + 0.06 * hash(c, r, 7) + 0.03 * Math.sin(r * 0.7)), 225], 0);
	b.bars(pane, 2, 6, 0.45, wood(tint(base, 1.15), 192, true), 'wood2', 1.05, 1.95);
	b.op(cv =>
	{
		//hikite : creux rond pour tirer
		disc(cv, colOf(13.75) + 0.5, rowOf(16), 1.6, [30, 22, 15]);
		disc(cv, colOf(13.75) + 0.5, rowOf(16), 0.8, [55, 42, 30]);
	});
	b.add([13.25, 15.25, 0.6], [14.25, 16.75, 0.75], 'dark', true).add([13.25, 15.25, 2.25], [14.25, 16.75, 2.4], 'dark', true);
	DOORS.push(b);
}
{
	//rideaux : plis verticaux, ourlet, anneaux sur la tringle (un modèle, une texture par couleur)
	const COLORS = { white: '#e9ecec', orange: '#f07613', magenta: '#bd44b3', light_blue: '#3aafd9', yellow: '#f8c627', lime: '#70b919',
		pink: '#ed8dac', gray: '#3e4447', light_gray: '#8e8e86', cyan: '#158991', purple: '#792aac', blue: '#35399d', brown: '#724728',
		green: '#546d1b', red: '#a12722', black: '#2a2b2f' };
	let first = true;
	for (const [color, base] of Object.entries(COLORS))
	{
		const tex = color === 'light_gray' ? 'silver' : color;
		const b = new Builder('curtain_' + color, { obj: 'curtain', tex: 'block/curtain_3d/' + color, icon: 'item/curtains/curtain_' + tex,
			skipObj: !first, patches: { edge: paint(tint(base, 0.85), 200), metal: metal('#b8913a', 201, 0.4) } });
		first = false;
		for (let i = 0; i < 8; i++)
		{
			const z = i % 2 ? [1.4, 2.4] : [0.6, 1.6];
			b.add([i * 2, 0, z[0]], [i * 2 + 2, 30.5, z[1]], 'edge', true);
		}
		b.fill([0, 0, 16, 30.5], (c, r) =>
		{
			const t = (c % 4) / 4;
			const k = 0.82 + 0.26 * Math.sin(t * Math.PI * 2 + 0.6) * 0.5 + 0.13 + 0.03 * hash(c, r, 3) + 0.02 * Math.sin(r * 0.9 + c);
			const hem = r > 58 ? 0.85 : r < 8 && r % 3 === 0 ? 0.9 : 1;
			return [...mul(hex(base), k * hem), 255];
		});
		for (let i = 0; i < 4; i++)
		{
			const x = 1.5 + i * 4.3;
			b.add([x, 30, 0.9], [x + 1, 31.5, 2.1], 'metal');
		}
		b.add([0, 31.3, 1.2], [16, 31.9, 1.8], 'metal');
		DOORS.push(b);
	}
}
//#end

//#region génération
const FACES = {
	//coins vus de l'extérieur : haut-gauche, bas-gauche, bas-droite, haut-droite
	north: (a, b) => [[b[0], b[1], a[2]], [b[0], a[1], a[2]], [a[0], a[1], a[2]], [a[0], b[1], a[2]]],
	south: (a, b) => [[a[0], b[1], b[2]], [a[0], a[1], b[2]], [b[0], a[1], b[2]], [b[0], b[1], b[2]]],
	west: (a, b) => [[a[0], b[1], a[2]], [a[0], a[1], a[2]], [a[0], a[1], b[2]], [a[0], b[1], b[2]]],
	east: (a, b) => [[b[0], b[1], b[2]], [b[0], a[1], b[2]], [b[0], a[1], a[2]], [b[0], b[1], a[2]]],
	up: (a, b) => [[a[0], b[1], a[2]], [a[0], b[1], b[2]], [b[0], b[1], b[2]], [b[0], b[1], a[2]]],
	down: (a, b) => [[a[0], a[1], b[2]], [a[0], a[1], a[2]], [b[0], a[1], a[2]], [b[0], a[1], b[2]]]
};

function faceSize(dir, a, b)
{
	const dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
	return { north: [dx, dy], south: [dx, dy], east: [dz, dy], west: [dz, dy], up: [dx, dz], down: [dx, dz] }[dir];
}

/** UV (pixels de texture) des 4 coins d'une face. */
function faceUV(cube, dir, corners, idx)
{
	if (cube.proj && (dir === 'north' || dir === 'south') && !cube.rotZ)
		return corners.map(p => [(16 - p[0]) * 2, (32 - p[1]) * 2]);
	const [w, h] = faceSize(dir, cube.f, cube.t);
	const k = PATCH[cube.mat];
	const tall = h > w;
	//la longueur de la face suit la longueur de la bande (32 px), l'épaisseur sa hauteur (8 px)
	const len = Math.min(32, Math.max(1, (tall ? h : w) * 2)), th = Math.min(8, Math.max(1, (tall ? w : h) * 2));
	const ou = Math.floor(hash(idx, k, 5) * (32 - len)), ov = Math.floor(hash(idx, k, 9) * (8 - th));
	const u0 = 32 + ou, v0 = k * 8 + ov, u1 = u0 + len, v1 = v0 + th;
	return tall ? [[u0, v0], [u1, v0], [u1, v1], [u0, v1]] : [[u0, v0], [u0, v1], [u1, v1], [u1, v0]];
}

/** Pièce métallique fine et allongée (poignée, barre, gond) : rendue en cylindre au niveau Réaliste. */
function rod(cube)
{
	if (cube.proj || cube.rotZ || !(cube.mat === 'metal' || cube.mat === 'metal2'))
		return false;
	const d = [0, 1, 2].map(i => Math.abs(cube.t[i] - cube.f[i])).sort((a, b) => a - b);
	return d[1] <= 1.3 && d[2] >= d[1] * 1.5;
}

/** Prisme à 8 faces dans la boîte du cube, le long de son plus grand côté ; quads [[point, uv] x 4], normales vers l'extérieur. */
function prism(cube)
{
	const lo = cube.f.map((v, i) => Math.min(v, cube.t[i])), hi = cube.f.map((v, i) => Math.max(v, cube.t[i]));
	const dims = [0, 1, 2].map(i => hi[i] - lo[i]);
	const ax = dims.indexOf(Math.max(...dims));
	const [a1, a2] = [0, 1, 2].filter(i => i !== ax);
	const c = lo.map((v, i) => (v + hi[i]) / 2);
	const r1 = dims[a1] / 2, r2 = dims[a2] / 2, N = 8;
	const k = PATCH[cube.mat];
	const P = (ang, t) =>
	{
		const p = [0, 0, 0];
		p[ax] = t;
		p[a1] = c[a1] + Math.cos(ang) * r1;
		p[a2] = c[a2] + Math.sin(ang) * r2;
		return p;
	};
	const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
	const cross = (a, b) => [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]];
	const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	const orient = (q, out) =>
	{
		const n = cross(sub(q[1][0], q[0][0]), sub(q[2][0], q[0][0]));
		return dot(n, out) >= 0 ? q : q.slice().reverse();
	};
	const quads = [];
	for (let i = 0; i < N; i++)
	{
		const g0 = i / N * Math.PI * 2 + Math.PI / N, g1 = (i + 1) / N * Math.PI * 2 + Math.PI / N;
		const v0 = k * 8 + i, v1 = v0 + 1;
		const q = [[P(g0, hi[ax]), [62, v0]], [P(g0, lo[ax]), [34, v0]], [P(g1, lo[ax]), [34, v1]], [P(g1, hi[ax]), [62, v1]]];
		const mid = (g0 + g1) / 2, out = [0, 0, 0];
		out[a1] = Math.cos(mid);
		out[a2] = Math.sin(mid);
		quads.push(orient(q, out));
	}
	for (const [t, sign] of [[lo[ax], -1], [hi[ax], 1]])
	{
		const ring = [];
		for (let i = 0; i < N; i++)
			ring.push(P(i / N * Math.PI * 2 + Math.PI / N, t));
		const out = [0, 0, 0];
		out[ax] = sign;
		const uv = [33, k * 8 + 1];
		for (const [a, b, cc, d] of [[0, 1, 2, 3], [0, 3, 4, 7], [4, 5, 6, 7]])
			quads.push(orient([[ring[a], uv], [ring[b], uv], [ring[cc], uv], [ring[d], uv]], out));
	}
	return quads;
}

function rotateZ(p, c, deg)
{
	const r = deg * Math.PI / 180, cs = Math.cos(r), sn = Math.sin(r);
	const x = p[0] - c[0], y = p[1] - c[1];
	return [c[0] + x * cs - y * sn, c[1] + x * sn + y * cs, p[2]];
}

function build(door)
{
	const cv = new Canvas(S, S, K);
	//bandes de matière
	for (const [name, fn] of Object.entries(door.patches))
	{
		const k = PATCH[name];
		for (let r = 0; r < 8 * K; r++)
			for (let c = 0; c < 32 * K; c++)
			{
				const p = fn(c / K, k * 8 + r / K);
				cv.setF(32 * K + c, k * 8 * K + r, p, p[3]);
			}
	}
	door.paint(cv);

	//les cubes à cheval sur les deux blocs sont coupés en y = 16 : groupe « bottom » (bloc du bas) et « top » (bloc du haut),
	//animés séparément par les mouvements fractionnés
	const halves = { bottom: [], top: [] };
	for (const cube of door.cubes)
	{
		if (!cube.rotZ && cube.f[1] < 16 && cube.t[1] > 16)
		{
			halves.bottom.push({ ...cube, t: [cube.t[0], 16, cube.t[2]] });
			halves.top.push({ ...cube, f: [cube.f[0], 16, cube.f[2]] });
		}
		else
			halves[(cube.f[1] + cube.t[1]) / 2 < 16 ? 'bottom' : 'top'].push(cube);
	}
	const obj = ['# ' + door.name + ' - généré par tools/gen_realistic_doors.js'];
	const vs = [], vts = [], body = [], preview = [];
	let idx = 0;
	for (const [half, cubes] of Object.entries(halves))
	{
		body.push('o ' + half);
		for (const cube of cubes)
		{
			if (K > 1 && rod(cube))
			{
				//Réaliste : poignée / barre / gond en vrai cylindre (8 faces)
				for (const q of prism(cube))
				{
					const ids = [];
					for (const [p, uv] of q)
					{
						vs.push(p.map(v => (v / 16).toFixed(5)).join(' '));
						vts.push((uv[0] / S).toFixed(5) + ' ' + (1 - uv[1] / S).toFixed(5));
						ids.push(vs.length + '/' + vts.length);
					}
					body.push('f ' + ids.join(' '));
				}
				idx++;
				continue;
			}
			const center = [(cube.f[0] + cube.t[0]) / 2, (cube.f[1] + cube.t[1]) / 2, 0];
			const pv = { from: cube.f, to: cube.t, rotZ: cube.rotZ || 0, faces: {} };
			for (const dir of Object.keys(FACES))
			{
				const corners = FACES[dir](cube.f, cube.t);
				const uv = faceUV(cube, dir, corners, idx * 6 + Object.keys(FACES).indexOf(dir));
				const pts = cube.rotZ ? corners.map(p => rotateZ(p, center, cube.rotZ)) : corners;
				const ids = [];
				for (let i = 0; i < 4; i++)
				{
					vs.push(pts[i].map(v => (v / 16).toFixed(5)).join(' '));
					vts.push((uv[i][0] / S).toFixed(5) + ' ' + (1 - uv[i][1] / S).toFixed(5));
					ids.push(vs.length + '/' + vts.length);
				}
				body.push('f ' + ids.join(' '));
				pv.faces[dir] = { uv: [uv[0][0], uv[0][1], uv[2][0], uv[2][1]], rotation: (uv[1][0] !== uv[0][0] ? 90 : 0) };
			}
			preview.push(pv);
			idx++;
		}
	}
	obj.push(...vs.map(v => 'v ' + v), ...vts.map(v => 'vt ' + v), ...body);

	//icône : la face de la porte réduite (32x64 -> 8x16), centrée
	const icon = new Canvas(16, 16);
	for (let y = 0; y < 16; y++)
		for (let x = 0; x < 8; x++)
		{
			let acc = [0, 0, 0, 0];
			for (let j = 0; j < 4; j++)
				for (let i = 0; i < 4; i++)
				{
					const p = cv.get(x * 4 + i, y * 4 + j);
					const a = p[3] / 255;
					acc = [acc[0] + p[0] * a, acc[1] + p[1] * a, acc[2] + p[2] * a, acc[3] + a];
				}
			const a = acc[3] / 16;
			const col = acc[3] > 0 ? [acc[0] / acc[3], acc[1] / acc[3], acc[2] / acc[3]] : [0, 0, 0];
			icon.set(x + 4, y, col, Math.max(a, door.translucent ? 0.75 : a) * 255);
		}
	//contour sombre de l'icône pour la lisibilité
	for (let y = 0; y < 16; y++)
	{
		icon.shade(4, y, 0.75);
		icon.shade(11, y, 0.75);
	}

	//chemins : obj/<obj>.obj, textures/<tex>.png, textures/<icon>.png (icon null = item vanilla, pas d'icône)
	const objName = door.obj || door.name, tex = door.tex || 'block/' + door.name;
	const iconPath = door.icon === undefined ? 'item/' + door.name : door.icon;
	if (LEVEL)
	{
		const f = path.join(OUT_ASSETS, 'textures', tex + '.png');
		fs.mkdirSync(path.dirname(f), { recursive: true });
		fs.writeFileSync(f, cv.png());
		if (LEVEL === 'realistic' && door.cubes.some(rod))
		{
			const o = path.join(OUT_ASSETS, 'obj', objName + '.obj');
			fs.mkdirSync(path.dirname(o), { recursive: true });
			fs.writeFileSync(o, obj.join(String.fromCharCode(10)) + String.fromCharCode(10));
		}
		return;
	}
	const out = p =>
	{
		fs.mkdirSync(path.dirname(p), { recursive: true });
		return p;
	};
	fs.mkdirSync(PREVIEW, { recursive: true });
	const png = cv.png();
	if (!door.skipObj)
		fs.writeFileSync(out(path.join(ASSETS, 'obj', objName + '.obj')), obj.join('\n') + '\n');
	fs.writeFileSync(out(path.join(ASSETS, 'textures', tex + '.png')), png);
	if (iconPath)
		fs.writeFileSync(out(path.join(ASSETS, 'textures', iconPath + '.png')), icon.png());
	fs.writeFileSync(path.join(PREVIEW, door.name + '.json'),
		JSON.stringify({ name: door.name, texture: 'data:image/png;base64,' + png.toString('base64'), cubes: preview }));
	console.log(door.name + ' : ' + door.cubes.length + ' cubes');
}

//#region nouvelles portes (gare, aéroport, sécurité, service, incendie)
//porte automatique de gare / aéroport : vantail tout verre, profilés alu fins, bande de signalisation
DOORS.push({
	name: 'automatic_door', translucent: true,
	patches: { edge: brushed('#aeb3b8', 21), metal2: metal('#6c7177', 22, 0.3), glassEdge: (c, r) => [130, 175, 170, 200], dark: paint('#1d1f22', 23) },
	cubes: [
		{ f: [0, 0, 0.75], t: [1.25, 32, 2.25], proj: true, mat: 'edge' }, { f: [14.75, 0, 0.75], t: [16, 32, 2.25], proj: true, mat: 'edge' },
		{ f: [1.25, 0, 0.75], t: [14.75, 1.5, 2.25], proj: true, mat: 'edge' }, { f: [1.25, 30.5, 0.75], t: [14.75, 32, 2.25], proj: true, mat: 'edge' },
		{ f: [1.25, 1.5, 1.3], t: [14.75, 30.5, 1.7], proj: true, mat: 'glassEdge' },
		{ f: [14.6, 1.5, 1.1], t: [14.75, 30.5, 1.9], mat: 'dark' }],
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), brushed('#aeb3b8', 21));
		groove(cv, area(0.3, 0.3, 15.7, 31.7));
		const g = area(1.25, 1.5, 14.75, 30.5);
		fillArea(cv, g, glass('#d4ecef', 24, 60));
		for (const y of [13, 14.5]) fillArea(cv, area(1.25, y, 14.75, y + 0.6), (c, r) => [240, 245, 245, 215]);
		fillArea(cv, area(2, 13.6, 14, 14.4), (c, r) => [235, 190, 40, 230]); //bande jaune
	}
});

//porte de sécurité blindée : acier épais, renforts, pavé numérique et voyant
DOORS.push({
	name: 'security_door',
	patches: { edge: brushed('#5d6166', 31), metal: metal('#c9cdd1', 32, 0.6), metal2: metal('#3a3d41', 33, 0.3), dark: paint('#141516', 34), edge2: metal('#2fae4a', 35, 0.2) },
	cubes: (() =>
	{
		const c = [{ f: [0, 0, 0], t: [16, 32, 3.5], proj: true, mat: 'edge' }];
		for (const y of [5, 26]) { c.push({ f: [1, y, -0.4], t: [15, y + 1.5, 0], proj: true, mat: 'metal2' }); c.push({ f: [1, y, 3.5], t: [15, y + 1.5, 3.9], proj: true, mat: 'metal2' }); }
		c.push({ f: [11.5, 15, -0.6], t: [14.5, 19.5, 0], mat: 'dark' });
		c.push({ f: [12.5, 19.6, -0.4], t: [13.5, 20.3, 0], mat: 'edge2' });
		c.push({ f: [12.2, 12.5, -1.4], t: [14, 13.5, 0], mat: 'metal' });
		c.push({ f: [12.2, 12.5, 3.5], t: [14, 13.5, 4.9], mat: 'metal' });
		for (const y of [3, 15, 27]) c.push({ f: [-0.6, y, 2.6], t: [0.4, y + 3, 3.6], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), brushed('#5d6166', 31));
		groove(cv, area(0.5, 0.5, 15.5, 31.5));
		raisedPanel(cv, area(1.5, 8, 14.5, 24), brushed('#666a70', 36), 2);
		for (const y of [5, 26]) fillArea(cv, area(1, y, 15, y + 1.5), metal('#3a3d41', 33, 0.2));
		const k = area(11.5, 15, 14.5, 19.5);
		fillArea(cv, k, paint('#141516', 34));
		for (let i = 0; i < 3; i++) for (let j = 0; j < 4; j++) { const a = area(11.8 + i * 0.95, 15.3 + j * 1.05, 12.5 + i * 0.95, 16.1 + j * 1.05); fillArea(cv, a, metal('#b8bcc0', 37, 0.2)); }
		fillArea(cv, area(12.5, 19.6, 13.5, 20.3), (c, r) => [60, 220, 90, 255]);
	}
});

//porte de service « Personnel autorisé » : peinte gris clair, hublot rond, plaque, ferme-porte
DOORS.push({
	name: 'service_door', translucent: true,
	patches: { edge: paint('#c4c8c6', 41, 0.04), metal: metal('#bfc3c6', 42, 0.5), metal2: metal('#6e7275', 43, 0.3), glassEdge: (c, r) => [120, 160, 160, 210] },
	cubes: (() =>
	{
		const c = [];
		c.push({ f: [0, 0, 0.5], t: [16, 19, 2.5], proj: true, mat: 'edge' }, { f: [0, 27, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [0, 19, 0.5], t: [4, 27, 2.5], proj: true, mat: 'edge' }, { f: [12, 19, 0.5], t: [16, 27, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [4, 19, 1.3], t: [12, 27, 1.7], proj: true, mat: 'glassEdge' });
		c.push({ f: [13.7, 15.6, -1.2], t: [14.5, 16.4, 0.5], mat: 'metal' }, { f: [10.8, 15.6, -1.8], t: [14.5, 16.4, -1.2], mat: 'metal' });
		c.push({ f: [13.7, 15.6, 2.5], t: [14.5, 16.4, 4.2], mat: 'metal' }, { f: [10.8, 15.6, 4.2], t: [14.5, 16.4, 4.8], mat: 'metal' });
		c.push({ f: [1, 29.2, -1.0], t: [6, 30.8, 0.5], mat: 'metal2' });
		for (const y of [3, 15, 27]) c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#c4c8c6', 41, 0.04));
		groove(cv, area(0.4, 0.4, 15.6, 31.6));
		const g = area(4, 19, 12, 27), cx = (g[0] + g[2]) / 2, cy = (g[1] + g[3]) / 2, R = (g[2] - g[0]) / 2;
		for (let r = g[1]; r < g[3]; r++) for (let c = g[0]; c < g[2]; c++)
		{
			const d = Math.hypot(c + 0.5 - cx, r + 0.5 - cy) / R;
			if (d < 0.8) cv.set(c, r, [205, 225, 228], 90); else if (d < 1) cv.set(c, r, [70, 74, 78], 255); else cv.set(c, r, [196, 200, 198], 255);
		}
		fillArea(cv, area(4, 13, 12, 15.5), (c, r) => [190, 40, 35, 255]); //plaque « Personnel autorisé »
		line(cv, colOf(5), rowOf(14.4), colOf(11), rowOf(14.1), 1.6);
		fillArea(cv, area(0.75, 0.5, 15.25, 4), brushed('#b3b7ba', 44));
	}
});

//porte coupe-feu rouge avec barre anti-panique
DOORS.push({
	name: 'fire_door',
	patches: { edge: paint('#a8241e', 51, 0.04), metal: metal('#c9cdd1', 52, 0.6), metal2: metal('#5d6164', 53, 0.3), edge2: metal('#2e8b46', 54, 0.2) },
	cubes: (() =>
	{
		const c = [{ f: [0, 0, 0.5], t: [16, 32, 3], proj: true, mat: 'edge' }];
		c.push({ f: [1.5, 13.4, -1.2], t: [3, 15.6, 0.5], mat: 'metal' }, { f: [12.5, 13, -1.6], t: [15.2, 16, 0.5], mat: 'metal' });
		c.push({ f: [3, 13.9, -1.0], t: [12.5, 15.1, -0.2], mat: 'metal' });
		c.push({ f: [1, 29.2, -1.2], t: [6.5, 30.8, 0.5], mat: 'metal2' });
		for (const y of [3, 15, 27]) c.push({ f: [-0.5, y, 2.4], t: [0.5, y + 3, 3.4], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#a8241e', 51, 0.04));
		groove(cv, area(0.4, 0.4, 15.6, 31.6));
		fillArea(cv, area(4, 20, 12, 24), (c, r) => [235, 235, 230, 255]); //plaque « Porte coupe-feu »
		line(cv, colOf(5), rowOf(21.5), colOf(11), rowOf(21.2), 2.2);
		line(cv, colOf(5), rowOf(22.8), colOf(9), rowOf(22.5), 2.2);
		fillArea(cv, area(6, 16.5, 10, 18), (c, r) => [40, 140, 70, 255]);
		fillArea(cv, area(0.75, 0.5, 15.25, 4), brushed('#b3b7ba', 55));
	}
});
//#end

const only = process.argv[2];
for (const d of DOORS)
	if (!only || d.name === only)
		build(d);
//#end
