// GÃ©nÃ¨re les portes rÃ©alistes : modÃ¨le OBJ, texture 64x64, icÃ´ne 16x16 et aperÃ§u Blockbench.
// Usage : node tools/gen_realistic_doors.js
//
// CoordonnÃ©es des modÃ¨les en pixels de bloc : x 0..16 (charniÃ¨re en x = 0, poignÃ©e vers x = 16),
// y 0..32 (deux blocs), z 0..3 (face avant en z = 0, la porte s'ouvre vers +z).
// Texture 64x64 :
//  - zone A (0,0)-(32,64) : la porte vue de face, 2 px par pixel de bloc ; partagÃ©e par la face avant
//    et la face arriÃ¨re (en miroir), colonne c <-> x = 16 - c/2, ligne r <-> y = 32 - r/2 ;
//  - Ã  droite, 8 bandes de matiÃ¨re de 32x8 (tranches, quincaillerie).
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const ROOT = path.join(__dirname, '..');
const ASSETS = path.join(ROOT, 'src/main/resources/assets/malisisdoors');
const PREVIEW = path.join(ROOT, 'build/realistic_doors');
const S = 64;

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
	constructor(w, h)
	{
		this.w = w;
		this.h = h;
		this.d = new Float32Array(w * h * 4);
	}
	set(x, y, c, a = 255)
	{
		if (x < 0 || y < 0 || x >= this.w || y >= this.h)
			return;
		const i = (y * this.w + x) * 4;
		this.d[i] = c[0];
		this.d[i + 1] = c[1];
		this.d[i + 2] = c[2];
		this.d[i + 3] = a;
	}
	get(x, y)
	{
		const i = (y * this.w + x) * 4;
		return [this.d[i], this.d[i + 1], this.d[i + 2], this.d[i + 3]];
	}
	shade(x, y, k)
	{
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

//#region matiÃ¨res (fonctions (col, ligne) -> [r,g,b,a])
/** Bois : veinage le long de `along`, ondulÃ©, avec quelques fibres sombres. */
function wood(base, seed, vertical = true, contrast = 1)
{
	const b = hex(base);
	return (c, r) =>
	{
		const across = vertical ? c : r, along = vertical ? r : c;
		const t = across + 1.6 * Math.sin(along * 0.11 + seed) + 1.2 * smooth1(along * 0.08 + across * 0.31, seed);
		const g = 0.5 + 0.5 * Math.sin(t * 1.9 + seed * 3);
		const fibre = hash(Math.floor(t * 1.3), 7, seed) > 0.86 ? 0.88 : 1;
		const k = (0.9 + 0.13 * g * contrast) * fibre * (0.97 + 0.06 * hash(c, r, seed + 11));
		return [...mul(b, k), 255];
	};
}
/** Peinture / laque : uni, trÃ¨s lÃ©ger grain. */
function paint(base, seed, grain = 0.035)
{
	const b = hex(base);
	return (c, r) => [...mul(b, 1 - grain / 2 + grain * hash(c, r, seed) + 0.02 * Math.sin(c * 0.9 + seed)), 255];
}
/** MÃ©tal : brillance cylindrique sur la largeur de la bande + brossage. */
function metal(base, seed, shine = 0.35)
{
	const b = hex(base);
	return (c, r) =>
	{
		const t = (r % 8) / 7;
		const k = 0.78 + shine * Math.exp(-((t - 0.3) * (t - 0.3)) / 0.03) + 0.05 * hash(c, r, seed) + 0.08 * (1 - t);
		return [...mul(b, k), 255];
	};
}
/** MÃ©tal brossÃ© horizontal. */
function brushed(base, seed)
{
	const b = hex(base);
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
	for (let r = r0; r < r1; r++)
		for (let c = c0; c < c1; c++)
		{
			const p = fn(c, r);
			cv.set(c, r, p, p[3]);
		}
}
/** Panneau en relief : biseau clair en haut / Ã  gauche, sombre en bas / Ã  droite (vue de face), ombre portÃ©e. */
function raisedPanel(cv, a, fn, depth = 1, shadow = true, str = 1)
{
	const k = f => 1 + (f - 1) * str;
	fillArea(cv, a, fn);
	const [c0, r0, c1, r1] = a;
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
/** Creux (rainure) : ombre en haut / Ã  gauche, lumiÃ¨re en bas / Ã  droite. */
function groove(cv, [c0, r0, c1, r1], str = 1)
{
	const k = f => 1 + (f - 1) * str;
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
	for (let r = r0; r < r1; r++)
		for (let c = c0; c < c1; c++)
			cv.shade(c, r, k);
}
function disc(cv, cx, cy, rad, col, a = 255)
{
	for (let r = Math.floor(cy - rad); r <= Math.ceil(cy + rad); r++)
		for (let c = Math.floor(cx - rad); c <= Math.ceil(cx + rad); c++)
			if ((c + 0.5 - cx) ** 2 + (r + 0.5 - cy) ** 2 <= rad * rad)
				cv.set(c, r, col, a);
}
//#end

//#region portes
/** Bandes de matiÃ¨re : index -> fonction. */
const PATCH = { edge: 0, metal: 1, metal2: 2, wood2: 3, glassEdge: 4, dark: 5, edge2: 6 };

const DOORS = [];

//porte d'entrÃ©e en noyer, 6 panneaux en relief, poignÃ©e et plaque en laiton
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
				//plate-bande intÃ©rieure du panneau
				groove(cv, [a[0] + 3, a[1] + 3, a[2] - 3, a[3] - 3]);
			}
		//plaque de propretÃ© + entrÃ©e de clÃ©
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

//porte intÃ©rieure laquÃ©e blanche, 2 panneaux, poignÃ©e chromÃ©e sur rosace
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
		//rosaces + bÃ©quilles
		c.push({ f: [13.4, 15.4, 0.1], t: [14.8, 16.8, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [13.4, 15.4, 2.5], t: [13.4 + 1.4, 16.8, 2.9], proj: true, mat: 'metal' });
		c.push({ f: [13.75, 15.75, -0.7], t: [14.45, 16.45, 0.1], mat: 'metal' });
		c.push({ f: [10.6, 15.75, -1.3], t: [14.45, 16.45, -0.7], mat: 'metal' });
		c.push({ f: [13.75, 15.75, 2.9], t: [14.45, 16.45, 3.7], mat: 'metal' });
		c.push({ f: [10.6, 15.75, 3.7], t: [14.45, 16.45, 4.3], mat: 'metal' });
		//rosaces de clÃ© (condamnation)
		c.push({ f: [13.6, 12.6, 0.2], t: [14.6, 13.6, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [13.6, 12.6, 2.5], t: [14.6, 13.6, 2.8], proj: true, mat: 'metal' });
		for (const y of [4, 26])
			c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#e9e7e1', 4));
		//lÃ©gÃ¨re ombre aux joints montants / traverses
		for (const x of [3, 13])
			line(cv, colOf(x), 0, colOf(x) + 1, 64, 0.95);
		for (const [y0, y1] of [[3, 14.5], [17, 29.5]])
		{
			const a = area(3, y0, 13, y1);
			raisedPanel(cv, a, paint('#f1efe9', 6, 0.025), 2, true, 0.55);
			//moulure intÃ©rieure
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

//porte vitrÃ©e : cadre aluminium anthracite, grand vitrage, bandes dÃ©polies, barre de tirage inox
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
		//barre de tirage verticale des deux cÃ´tÃ©s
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
		//arÃªtes du profilÃ©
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
		//bandes dÃ©polies (sÃ©curitÃ©)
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

//porte d'immeuble en acier peint, oculus en verre armÃ©, barre anti-panique, plaque de protection
DOORS.push({
	name: 'metal_door',
	translucent: true,
	patches: { edge: paint('#4b5a57', 8, 0.05), metal: metal('#bfc3c6', 5, 0.5), metal2: metal('#8f9396', 6, 0.35), dark: paint('#1f2224', 3),
		glassEdge: (c, r) => [110, 150, 140, 210], edge2: metal('#c23a2e', 9, 0.4) },
	cubes: (() =>
	{
		const c = [];
		//vantail percÃ© de l'oculus (x 5..11, y 19..27)
		c.push({ f: [0, 0, 0.5], t: [16, 19, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [0, 27, 0.5], t: [16, 32, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [0, 19, 0.5], t: [5, 27, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [11, 19, 0.5], t: [16, 27, 2.5], proj: true, mat: 'edge' });
		c.push({ f: [5, 19, 1.3], t: [11, 27, 1.7], proj: true, mat: 'glassEdge' });
		//parcloses de l'oculus des deux cÃ´tÃ©s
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
		//barre anti-panique (face avant, cÃ´tÃ© poussÃ©e)
		c.push({ f: [1.5, 13.4, -1.2], t: [3, 15.6, 0.5], mat: 'metal' });
		c.push({ f: [12.5, 13, -1.6], t: [15.2, 16, 0.5], mat: 'metal' });
		c.push({ f: [3, 13.9, -1.0], t: [12.5, 15.1, -0.2], mat: 'edge2' });
		//face arriÃ¨re : bÃ©quille + cylindre
		c.push({ f: [13.7, 13, 2.5], t: [14.9, 18.5, 2.9], mat: 'metal' });
		c.push({ f: [13.9, 16.4, 2.9], t: [14.7, 17.2, 3.6], mat: 'metal' });
		c.push({ f: [10.8, 16.4, 3.6], t: [14.7, 17.2, 4.2], mat: 'metal' });
		//ferme-porte en haut, cÃ´tÃ© avant
		c.push({ f: [1, 29.2, -1.2], t: [6.5, 30.8, 0.5], mat: 'metal2' });
		c.push({ f: [5.5, 29.6, -2.0], t: [12, 30.4, -1.2], mat: 'metal2' });
		for (const y of [3, 15, 27])
			c.push({ f: [-0.5, y, 2.2], t: [0.5, y + 3, 3.2], mat: 'metal2' });
		return c;
	})(),
	paint(cv)
	{
		fillArea(cv, area(0, 0, 16, 32), paint('#4b5a57', 8, 0.05));
		//chant / feuillure : liserÃ© plus sombre sur le pourtour
		groove(cv, area(0.4, 0.4, 15.6, 31.6));
		//Ã©clats de peinture
		const R = rng(42);
		for (let i = 0; i < 14; i++)
		{
			const c = Math.floor(R() * 32), r = Math.floor(R() * 64);
			cv.shade(c, r, 0.86 + R() * 0.25);
		}
		//oculus : verre armÃ© (treillis)
		const g = area(5, 19, 11, 27);
		fillArea(cv, g, glass('#c9dcd8', 11, 110));
		for (let r = g[1]; r < g[3]; r++)
			for (let c = g[0]; c < g[2]; c++)
				if ((c - g[0]) % 4 === 2 || (r - g[1]) % 4 === 2)
					cv.set(c, r, [88, 92, 94], 150);
		//parcloses
		for (const a of [area(4.5, 18.5, 11.5, 19), area(4.5, 27, 11.5, 27.5), area(4.5, 19, 5, 27), area(11, 19, 11.5, 27)])
			fillArea(cv, a, metal('#8f9396', 6, 0.2));
		//plaque de protection inox brossÃ© + vis
		const kp = area(0.75, 0.5, 15.25, 4.5);
		fillArea(cv, kp, brushed('#b3b7ba', 12));
		raisedPanel(cv, kp, brushed('#b3b7ba', 12), 1);
		for (const c of [kp[0] + 2, kp[2] - 3])
			for (const r of [kp[1] + 2, kp[3] - 3])
				cv.set(c, r, [90, 92, 95]);
		//plaque de bÃ©quille arriÃ¨re (visible cÃ´tÃ© avant en miroir : plaque de tirage)
		const pl = area(13.7, 13, 14.9, 18.5);
		fillArea(cv, pl, metal('#bfc3c6', 5, 0.25));
		cv.set(pl[0] + 1, pl[1] + 3, [30, 30, 32]);
		cv.set(pl[0] + 1, pl[1] + 4, [30, 30, 32]);
		//pictogramme Â« sortie Â» au-dessus de la barre
		const sg = area(6, 16.5, 10, 18);
		fillArea(cv, sg, (c, r) => [40, 140, 70, 255]);
		cv.set(sg[0] + 2, sg[1] + 1, [235, 240, 235]);
		cv.set(sg[0] + 4, sg[1] + 1, [235, 240, 235]);
		cv.set(sg[0] + 5, sg[1] + 1, [235, 240, 235]);
	}
});

//porte de chalet : planches verticales, pentures en fer forgÃ© clouÃ©es, loquet Ã  poucier
DOORS.push({
	name: 'chalet_door',
	patches: { edge: wood('#7d5230', 13, false, 1.3), metal: metal('#2c2b2b', 7, 0.25), metal2: metal('#3a3735', 8, 0.25),
		wood2: wood('#734a2a', 15, false, 1.3) },
	cubes: (() =>
	{
		const c = [];
		//planches lÃ©gÃ¨rement dÃ©calÃ©es en profondeur
		const xs = [0, 3.25, 6.5, 9.75, 13, 16], dz = [0, 0.1, -0.05, 0.08, 0];
		for (let i = 0; i < 5; i++)
			c.push({ f: [xs[i], 0, 0.5 + dz[i]], t: [xs[i + 1], 32, 2.5 + dz[i] * 0.5], proj: true, mat: 'edge' });
		//traverses et Ã©charpe (face arriÃ¨re)
		c.push({ f: [0.5, 3, 2.5], t: [15.5, 6, 3.2], mat: 'wood2' });
		c.push({ f: [0.5, 26, 2.5], t: [15.5, 29, 3.2], mat: 'wood2' });
		c.push({ f: [0.5, 14.5, 2.5], t: [15.5, 17.5, 3.2], mat: 'wood2' });
		c.push({ f: [6.5, 4.8, 2.5], t: [9.5, 15.2, 3.1], mat: 'wood2', rotZ: -48 });
		c.push({ f: [6.5, 16.8, 2.5], t: [9.5, 27.2, 3.1], mat: 'wood2', rotZ: -48 });
		//pentures en fer forgÃ© (face avant)
		c.push({ f: [0, 4.5, 0.1], t: [11, 5.9, 0.5], proj: true, mat: 'metal' });
		c.push({ f: [0, 26.1, 0.1], t: [11, 27.5, 0.5], proj: true, mat: 'metal' });
		//gonds
		for (const y of [4.3, 25.9])
			c.push({ f: [-0.7, y, 0.1], t: [0.4, y + 1.8, 1.2], mat: 'metal2' });
		//loquet Ã  poucier : platine, poignÃ©e, poucier
		c.push({ f: [12.6, 13, 0.1], t: [14.2, 19, 0.5], mat: 'metal' });
		c.push({ f: [13.1, 14.2, -1.2], t: [13.7, 17.8, -0.6], mat: 'metal' });
		c.push({ f: [13.1, 14.2, -0.6], t: [13.7, 14.7, 0.1], mat: 'metal' });
		c.push({ f: [13.1, 17.3, -0.6], t: [13.7, 17.8, 0.1], mat: 'metal' });
		c.push({ f: [13.15, 18.3, -0.9], t: [13.65, 18.7, 0.1], mat: 'metal' });
		//cÃ´tÃ© arriÃ¨re : clenche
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

		//bas de porte assombri (humiditÃ©)
		for (let r = 58; r < 64; r++)
			line(cv, 0, r, 32, r + 1, 0.98 - (r - 58) * 0.025);
	}
});
//#end

//#region gÃ©nÃ©ration
const FACES = {
	//coins vus de l'extÃ©rieur : haut-gauche, bas-gauche, bas-droite, haut-droite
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
	//la longueur de la face suit la longueur de la bande (32 px), l'Ã©paisseur sa hauteur (8 px)
	const len = Math.min(32, Math.max(1, (tall ? h : w) * 2)), th = Math.min(8, Math.max(1, (tall ? w : h) * 2));
	const ou = Math.floor(hash(idx, k, 5) * (32 - len)), ov = Math.floor(hash(idx, k, 9) * (8 - th));
	const u0 = 32 + ou, v0 = k * 8 + ov, u1 = u0 + len, v1 = v0 + th;
	return tall ? [[u0, v0], [u1, v0], [u1, v1], [u0, v1]] : [[u0, v0], [u0, v1], [u1, v1], [u1, v0]];
}

function rotateZ(p, c, deg)
{
	const r = deg * Math.PI / 180, cs = Math.cos(r), sn = Math.sin(r);
	const x = p[0] - c[0], y = p[1] - c[1];
	return [c[0] + x * cs - y * sn, c[1] + x * sn + y * cs, p[2]];
}

function build(door)
{
	const cv = new Canvas(S, S);
	//bandes de matiÃ¨re
	for (const [name, fn] of Object.entries(door.patches))
	{
		const k = PATCH[name];
		for (let r = 0; r < 8; r++)
			for (let c = 0; c < 32; c++)
			{
				const p = fn(c, k * 8 + r);
				cv.set(32 + c, k * 8 + r, p, p[3]);
			}
	}
	door.paint(cv);

	const obj = ['# ' + door.name + ' - gÃ©nÃ©rÃ© par tools/gen_realistic_doors.js', 'o door'];
	const vs = [], vts = [], fs_ = [], preview = [];
	door.cubes.forEach((cube, idx) =>
	{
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
			fs_.push('f ' + ids.join(' '));
			pv.faces[dir] = { uv: [uv[0][0], uv[0][1], uv[2][0], uv[2][1]], rotation: (uv[1][0] !== uv[0][0] ? 90 : 0) };
		}
		preview.push(pv);
	});
	obj.push(...vs.map(v => 'v ' + v), ...vts.map(v => 'vt ' + v), ...fs_);

	//icÃ´ne : la face de la porte rÃ©duite (32x64 -> 8x16), centrÃ©e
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
	//contour sombre de l'icÃ´ne pour la lisibilitÃ©
	for (let y = 0; y < 16; y++)
	{
		icon.shade(4, y, 0.75);
		icon.shade(11, y, 0.75);
	}

	fs.mkdirSync(path.join(ASSETS, 'obj'), { recursive: true });
	fs.mkdirSync(path.join(ASSETS, 'textures/block'), { recursive: true });
	fs.mkdirSync(path.join(ASSETS, 'textures/item'), { recursive: true });
	fs.mkdirSync(PREVIEW, { recursive: true });
	const png = cv.png();
	fs.writeFileSync(path.join(ASSETS, 'obj', door.name + '.obj'), obj.join('\n') + '\n');
	fs.writeFileSync(path.join(ASSETS, 'textures/block', door.name + '.png'), png);
	fs.writeFileSync(path.join(ASSETS, 'textures/item', door.name + '.png'), icon.png());
	fs.writeFileSync(path.join(PREVIEW, door.name + '.json'),
		JSON.stringify({ name: door.name, texture: 'data:image/png;base64,' + png.toString('base64'), cubes: preview }));
	console.log(door.name + ' : ' + door.cubes.length + ' cubes');
}

const only = process.argv[2];
for (const d of DOORS)
	if (!only || d.name === only)
		build(d);
//#end
