// Textures dessinées en formes vectorielles, directement à chaque niveau de qualité (aucun agrandissement) :
// saloon_door (48), hitechdoor (96), medieval_door (96), carriage_door (96).
// La disposition (zones utilisées par les modèles, transparences) reprend exactement celle des anciennes textures.
// Usage : node tools/gen_lot2_doors.js [nom]
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const ROOT = path.join(__dirname, '..');
const SIDES = ['src/main/resources', 'fabric/src/main/resources'];
const TEX = 'assets/malisisdoors/textures/block/';
// pixels fins par pixel de base, comme les portes 3D (tools/gen_realistic_doors.js)
const LEVELS = { '': 1, very_low: 0.5, low: 0.5, high: 1, very_high: 2, ultra: 4, realistic: 8 };

//#region outils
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
function hash(x, y, s) { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
function sm(t, s) { const i = Math.floor(t), f = t - i, u = f * f * (3 - 2 * f); return hash(i, 0, s) * (1 - u) + hash(i + 1, 0, s) * u; }
const hex = h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
const mul = (c, k) => [c[0] * k, c[1] * k, c[2] * k];
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
const inR = (u, v, [x0, y0, x1, y1]) => u >= x0 && u < x1 && v >= y0 && v < y1;
function inP(u, v, pts)
{
	let c = false;
	for (let i = 0, j = pts.length - 1; i < pts.length; j = i++)
	{
		const [xi, yi] = pts[i], [xj, yj] = pts[j];
		if ((yi > v) !== (yj > v) && u < (xj - xi) * (v - yi) / (yj - yi) + xi)
			c = !c;
	}
	return c;
}
/** Relief d'un rectangle : >0 près du bord haut/gauche (clair), <0 près du bord bas/droit (sombre), 0 ailleurs. */
function bevel(u, v, [x0, y0, x1, y1], w)
{
	const dl = u - x0, dt = v - y0, dr = x1 - u, db = y1 - v, m = Math.min(dl, dt, dr, db);
	if (m >= w) return 0;
	return Math.min(dl, dt) <= Math.min(dr, db) ? 1 : -1;
}
//#end

//#region matières : (u, v en pixels de base, f = taille d'un pixel fin en pixels de base) -> [r, g, b]
function wood(base, seed, vertical = true)
{
	const b = hex(base);
	return (u, v, f) =>
	{
		const across = vertical ? u : v, along = vertical ? v : u;
		const t = across + 1.4 * Math.sin(along * 0.09 + seed) + 1.1 * sm(along * 0.07 + across * 0.3, seed);
		let k = 0.9 + 0.13 * (0.5 + 0.5 * Math.sin(t * 1.8 + seed * 3));
		if (hash(Math.floor(t * 1.2), 7, seed) > 0.87) k *= 0.88;
		if (f < 1) //fibres fines quand la résolution le permet
			k *= 1 + 0.1 * (sm(t * 7 + sm(along * 0.5, seed + 3), seed + 5) - 0.5) + 0.05 * (hash(Math.floor(u / f), Math.floor(v / f), seed) - 0.5);
		else
			k *= 0.97 + 0.06 * hash(Math.floor(u), Math.floor(v), seed);
		return mul(b, k);
	};
}
function brushed(base, seed)
{
	const b = hex(base);
	return (u, v, f) =>
	{
		const row = Math.floor(v / Math.min(1, f));
		return mul(b, 0.93 + 0.07 * sm(u * 0.6 + hash(0, row, seed) * 40, seed + row) + 0.03 * hash(Math.floor(u / Math.min(1, f)), row, seed));
	};
}
function plain(base, seed, n = 0.04)
{
	const b = hex(base);
	return (u, v, f) => mul(b, 1 - n / 2 + n * hash(Math.floor(u / Math.min(1, f)), Math.floor(v / Math.min(1, f)), seed));
}
//#end

const DOORS = {};

//#region saloon (48) : un battant découpé, lattes horizontales
DOORS.saloon_door = { size: 48, draw(u, v, f)
{
	const OUT = [[6, 5], [10, 5], [10, 2], [12, 0], [19, 0], [38, 11.5], [38, 38.5], [14, 48], [6, 48]];
	if (!inP(u, v, OUT)) return null;
	const W = wood('#a9743c', 21, false), S = wood('#8e5d2c', 22, true);
	//montant côté charnière
	if (u < 7.5) { const c = S(u, v, f); return u < 6.8 ? mul(c, 0.55) : c; }
	//cadre : bande de 3 px le long du contour
	const IN = [[10.5, 8], [19.5, 3], [35, 12.5], [35, 37], [15, 45], [10.5, 45]];
	if (!inP(u, v, IN))
	{
		let c = S(u, v, f);
		if (!inP(u, v, [[9.8, 7.3], [19.3, 2.2], [35.8, 12], [35.8, 37.6], [14.8, 45.9], [9.8, 45.9]])) c = mul(c, 1.07);
		else c = mul(c, 0.8); //feuillure intérieure
		return c;
	}
	//lattes, séparées par des joints sombres
	const joints = [13, 22, 29, 38];
	let c = W(u, v, f);
	for (const j of joints)
	{
		if (v >= j && v < j + 1) return mul(c, 0.42);
		if (v >= j + 1 && v < j + 1.6) c = mul(c, 1.12); //arête éclairée de la latte suivante
		if (v >= j - 0.7 && v < j) c = mul(c, 0.82);
	}
	//traverse décorative en haut (arc), clous
	if (v < 8.5 && v >= 7.6) c = mul(c, 0.7);
	for (const [nx, ny] of [[12, 10], [33, 15], [12, 25], [33, 25], [12, 40], [28, 40]])
		if (Math.hypot(u - nx, v - ny) < 0.6) return mul(hex('#3a3430'), Math.hypot(u - nx + 0.2, v - ny + 0.2) < 0.25 ? 1.8 : 1);
	return c;
} };
//#end

//#region hi-tech (96) : deux vantaux vitrés en métal brossé, boîtier à voyants, verre dépoli, seuil
DOORS.hitechdoor = { size: 96, draw(u, v, f)
{
	const M = brushed('#a9aeb4', 41), D = plain('#3e4044', 42);
	const GL = [
		[[16, 6], [42, 6], [42, 26], [38, 30], [6, 30], [6, 16]],
		[[6, 34], [38, 34], [42, 38], [42, 58], [6, 58]],
		[[54, 6], [90, 6], [90, 30], [58, 30], [54, 26]],
		[[58, 34], [90, 34], [90, 47], [80, 58], [54, 58], [54, 38]]];
	if (v < 64)
	{
		for (const g of GL)
			if (inP(u, v, g)) return null; //vitre : transparente (comme l'original)
		const leaf = u < 48 ? [0, 0, 48, 64] : [48, 0, 96, 64];
		let c = M(u, v, f);
		//profil du cadre extérieur : arête sombre, nervure claire, gorge
		const d = Math.min(u - leaf[0], v, leaf[2] - u, 64 - v);
		if (d < 0.7) c = mul(c, 0.5);
		else if (d < 1.6) c = mul(c, 1.12);
		else if (d < 2.4) c = mul(c, 0.95);
		else if (d < 3.2) c = mul(c, 1.05);
		//biseau autour des vitres (lumière en haut à gauche)
		for (const g of GL)
		{
			const near = (du, dv) => inP(u + du, v + dv, g);
			if (near(1.2, 0) || near(0, 1.2)) c = mul(c, 0.72);
			else if (near(-1.2, 0) || near(0, -1.2)) c = mul(c, 1.14);
		}
		//plaques d'angle : danger (haut gauche) et capteur laiton (bas droit)
		if (inP(u, v, [[1.5, 1.5], [15, 1.5], [1.5, 15]]))
		{
			const s = ((u + v) % 4) < 2;
			c = u + v < 13.5 ? (s ? mul(hex('#b0281e'), 0.95) : hex('#2b2b2e')) : mul(c, 0.8);
		}
		if (inP(u, v, [[94.5, 49.5], [94.5, 62.5], [81.5, 62.5]]))
			c = u + v > 145 ? mul(hex('#c9b277'), 0.9 + 0.15 * (hash(Math.floor(u / Math.min(1, f) * 0.5), Math.floor(v / Math.min(1, f) * 0.5), 3))) : mul(c, 0.8);
		//vis le long des diagonales et sur les verrous
		for (const [sx, sy] of [[5, 13], [8.5, 9.5], [12, 6], [44.5, 27.5], [44.5, 36.5], [51.5, 27.5], [51.5, 36.5], [84, 59], [87.5, 55.5], [91, 52]])
		{
			const r = Math.hypot(u - sx, v - sy);
			if (r < 0.9) return mul(hex('#c8ccd2'), r < 0.35 ? 0.6 : (u - sx) + (v - sy) < 0 ? 1.1 : 0.8);
		}
		//verrous au centre
		if (inR(u, v, [38, 24, 58, 40]) && !(u >= 42 && u < 54 && (v < 26 || v >= 38)))
			if (Math.abs(u - 48) < 0.5) c = mul(c, 0.45);
		return c;
	}
	//verre dépoli (translucide)
	if (inR(u, v, [0, 64, 38, 88]))
	{
		const s = (u * 0.8 + v) % 30;
		const k = s < 1.6 ? 1 : s > 5 && s < 5.8 ? 0.6 : 0;
		const n = 0.04 * (hash(Math.floor(u / Math.min(1, f)), Math.floor(v / Math.min(1, f)), 51) - 0.5);
		return [...mul([232, 240, 244], 1 + n), 120 + k * 60];
	}
	//boîtier de commande à voyants verts
	if (inR(u, v, [42, 67, 54, 79]))
	{
		const cr = Math.min(u - 42, v - 67, 54 - u, 79 - v);
		if (cr < 1 && (Math.min(u - 42, 54 - u) < 1 && Math.min(v - 67, 79 - v) < 1) && Math.hypot(Math.min(u - 42, 54 - u) - 1, Math.min(v - 67, 79 - v) - 1) > 1) return null;
		let c = D(u, v, f);
		if (cr < 0.8) c = mul(hex('#77797d'), 1);
		for (const ly of [70.5, 75.5])
		{
			const r = Math.hypot((u - 48) / 2.2, v - ly);
			if (r < 1) return mix([40, 220, 70], [200, 255, 210], Math.max(0, 0.7 - r) * (u < 48 && v < ly ? 1.3 : 0.6));
			if (r < 1.35) c = mul(c, 0.6);
		}
		return c;
	}
	//seuil
	if (v >= 88)
	{
		let c = brushed('#8a8d92', 43)(u, v, f);
		if (v < 89.5 || v >= 94.5) c = mul(c, 0.78);
		if (v >= 89.5 && v < 90.3) c = mul(c, 1.15);
		return c;
	}
	return null;
} };
//#end

//#region porte médiévale (96) : planches de chêne cloutées, pentures forgées, coins de pierre
DOORS.medieval_door = { size: 96, draw(u, v, f)
{
	if (!inR(u, v, [4, 0, 76, 96])) return null;
	//coins de l'arc en pierre
	if ((u < 10 && v < 10 - (u - 4)) || (u >= 68 && v < u - 66))
	{
		const s = plain('#bfb6a3', 61, 0.12)(u, v, f);
		return Math.floor(u / 3 + Math.floor(v / 3)) % 2 ? s : mul(s, 0.9);
	}
	//planches de 6 px, joints sombres
	const p = Math.floor((u - 4) / 6), x = (u - 4) - p * 6;
	const tint = ['#7a4a2c', '#86532f', '#734528', '#80502e'][Math.floor(hash(p, 1, 62) * 4)];
	let c = wood(tint, 63 + p, true)(u, v, f);
	if (x < 0.6) c = mul(c, 0.4);
	else if (x < 1.1) c = mul(c, 1.1);
	else if (x > 5.4) c = mul(c, 0.8);
	if (u >= 71) c = mul(c, 0.6 + 0.08 * (76 - u)); //tranche côté feuillure
	//pentures en fer forgé
	const IRON = plain('#2c2e33', 64, 0.1);
	for (const y of [27, 87])
	{
		const strap = Math.abs(v - y) < 2.4 && u < 72;
		const curl = [10, 18, 26, 34, 42, 50, 58, 66].some(cx => Math.hypot(u - cx, (v - y) * 1.3) < 3.2 && Math.abs(v - y) >= 2.4 && Math.hypot(u - cx, (v - y) * 1.3) > 2.2);
		if (strap || curl)
		{
			let k = 1;
			if (strap && v - y < -1.6) k = 1.35; else if (strap && v - y > 1.6) k = 0.75;
			for (const cx of [10, 18, 26, 34, 42, 50, 58, 66])
				if (Math.hypot(u - cx, v - y) < 0.9) k = (u - cx) + (v - y) < 0 ? 1.8 : 1.3;
			return mul(IRON(u, v, f), k);
		}
		if (Math.abs(v - y) < 3 && u < 72) c = mul(c, 0.8); //ombre portée
	}
	//clous à tête ronde, en quinconce
	const gx = (u - 4 - 3), gy = v - 3, cx = Math.round(gx / 6) * 6, cy = Math.round((gy - (Math.round(gx / 6) % 2 ? 3 : 0)) / 6) * 6 + (Math.round(gx / 6) % 2 ? 3 : 0);
	const r = Math.hypot(gx - cx, gy - cy);
	if (r < 0.75 && u < 71) return mul(hex('#4a4d55'), r < 0.3 && gx - cx < 0.1 ? 1.9 : 1);
	if (r < 1.1 && u < 71) c = mul(c, 0.75);
	return c;
} };
//#end

//#region porte cochère (96) : imposte en arc avec médaillon ovale, deux vantaux à panneaux moulurés
DOORS.carriage_door = { size: 96, draw(u, v, f)
{
	if (!inR(u, v, [0, 0, 76, 96])) return null;
	const WD = wood('#c27f35', 71, true), WH = wood('#c27f35', 72, false), STONE = plain('#d9d2c4', 73, 0.1);
	const cx = 38, cy = 46, R = 45, r = Math.hypot(u - cx, v - cy);
	//imposte
	if (v < 20)
	{
		if (r > R) return STONE(u, v, f);
		let c = WD(u, v, f);
		if (r > R - 0.8) c = mul(c, 0.55);
		else if (r > R - 2.6) c = mul(WH(u, v, f), 1.12 - (r - (R - 2.6)) * 0.12); //moulure de l'arc
		else if (r > R - 3.4) c = mul(c, 0.7);
		//médaillon ovale
		const e = Math.hypot((u - 38) / 13, (v - 9.5) / 7.5);
		if (e < 1.08 && e >= 0.92) c = mul(c, (v < 9.5) ? 0.65 : 1.15);
		else if (e < 0.92) c = mul(WH(u, v, f), 1.06 - 0.1 * e);
		//rayons de l'imposte
		for (const ang of [-0.55, 0.55])
		{
			const d = Math.abs((u - 38) * Math.cos(ang) - (v - 46) * Math.sin(ang));
			if (d < 0.8 && e >= 1.08 && r < R - 3.4) c = mul(c, 0.7);
		}
		if (v >= 18.5) c = mul(c, 0.7);
		return c;
	}
	//linteau mouluré avec clé centrale
	if (v < 25)
	{
		let c = WH(u, v, f);
		if (v < 20.8) c = mul(c, 1.15); else if (v >= 24) c = mul(c, 0.6); else if (v >= 22.5 && v < 23.2) c = mul(c, 0.82);
		if (inR(u, v, [35, 19.5, 41, 25])) { c = mul(WD(u, v, f), 1.08); if (bevel(u, v, [35, 19.5, 41, 25], 0.8) > 0) c = mul(c, 1.15); else if (bevel(u, v, [35, 19.5, 41, 25], 0.8) < 0) c = mul(c, 0.7); }
		return c;
	}
	//vantaux
	let c = WD(u, v, f);
	if (u >= 36 && u < 40) //battement central
	{
		c = mul(c, u < 37 ? 1.12 : u >= 39 ? 0.72 : 0.95);
		return c;
	}
	if (u >= 72) return mul(c, 0.62 + 0.05 * (76 - u)); //tranche
	const off = u < 36 ? 0 : 39;
	const panels = [[5 + off, 29, 31 + off, 68], [6.5 + off, 71, 29.5 + off, 91]];
	for (const p of panels)
	{
		if (!inR(u, v, p)) continue;
		const b = bevel(u, v, p, 1.2);
		if (b) return mul(c, b > 0 ? 0.78 : 1.12); //moulure en creux : ombre en haut/gauche
		const inner = [p[0] + 4, p[1] + 4, p[2] - 4, p[3] - 4];
		if (inR(u, v, inner))
		{
			const bi = bevel(u, v, inner, 2.2);
			let k = bi > 0 ? 1.13 : bi < 0 ? 0.8 : 1.02; //panneau en relief
			return mul(WD(u + 3, v, f), k);
		}
		return mul(c, 0.93);
	}
	//serrure et poignée
	if (Math.hypot(u - 45.5, v - 55) < 1.2) return mul(hex('#b9973f'), u < 45.5 ? 1.2 : 0.85);
	if (inR(u, v, [45.1, 56.5, 45.9, 58.2])) return [30, 26, 22];
	if (inR(u, v, [0, 90.5, 72, 96]) && v >= 94.5) c = mul(c, 0.8);
	return c;
} };
//#end

//#region grandes portes 3x3 (48) : deux vantaux de 24 px, motif propre à chaque essence, ouvertures transparentes
// lx : position dans le vantail comptée depuis la charnière (bord extérieur), v : hauteur
function bigDoor(spec)
{
	return { size: 48, draw(u, v, f)
	{
		const right = u >= 24, lx = right ? 48 - u : u;
		const W = wood(spec.wood || spec.metal, spec.seed, true), WH = wood(spec.wood || spec.metal, spec.seed + 1, false);
		const metalDoor = !!spec.metal;
		const MAT = metalDoor ? (spec.rust ? rusty(spec.metal, spec.seed) : brushed(spec.metal, spec.seed)) : null;
		const base = (x, y) => metalDoor ? MAT(x, y, f) : W(x, y, f);
		//battement central (côté opposé à la charnière)
		if (lx >= 22.5) { const c = base(u, v); return mul(c, lx >= 23.6 ? 0.55 : right ? 0.85 : 1.1); }
		//cadre extérieur
		if (lx < 1.6 || v < 1.6 || v >= 46.4)
		{
			let c = metalDoor ? MAT(u, v, f) : WH(u, v, f);
			c = mul(c, lx < 0.6 || v < 0.6 ? 1.12 : v >= 47.4 ? 0.6 : 0.92);
			//gonds
			if (lx < 1.2 && [5, 24, 43].some(y => Math.abs(v - y) < 1.6)) c = mul(hex('#2e2f33'), Math.abs(v - [5, 24, 43].find(y => Math.abs(v - y) < 1.6)) < 0.5 ? 1.6 : 1);
			return c;
		}
		const r = spec.draw(lx, v, f, base, u);
		if (r === null) return null;
		let c = r;
		//poignée commune : barre ou anneau près du battement, à mi-hauteur
		if (spec.handle !== false && lx >= 18.5 && lx < 21.8 && v >= 29.5 && v < 33)
		{
			const H = hex(spec.handleCol || '#3a3b3f');
			if (v >= 30.6 && v < 31.8) return mul(H, v < 31 ? 1.5 : 1);
			if ((lx < 19.4 || lx >= 20.9)) return mul(H, 0.85);
		}
		return c;
	} };
}
function rusty(base, seed)
{
	const b = hex(base);
	return (u, v, f) =>
	{
		const q = Math.min(1, f), n = sm(u * 0.35 + sm(v * 0.3, seed) * 4, seed + 2), m = hash(Math.floor(u / q), Math.floor(v / q), seed);
		let c = mix(b, [96, 40, 22], n * 0.8);
		if (sm(v * 0.5 + u * 0.13, seed + 7) > 0.7) c = mix(c, [176, 92, 36], 0.6); //coulures orangées
		if (m > 0.93) c = mix(c, [40, 18, 12], 0.7); //piqûres
		return mul(c, 0.92 + 0.1 * m);
	};
}
/** Panneau en relief (rect en coordonnées de vantail). */
function panel(lx, v, rect, c, depth = 1)
{
	if (!inR(lx, v, rect)) return null;
	const b = bevel(lx, v, rect, depth);
	return mul(c, b > 0 ? 1.13 : b < 0 ? 0.76 : 1.02);
}
/** Ouverture vitrée (transparente) entourée d'un petit chant sombre. */
function hole(lx, v, rect, c)
{
	if (inR(lx, v, rect)) return 'hole';
	const [x0, y0, x1, y1] = rect;
	if (inR(lx, v, [x0 - 0.7, y0 - 0.7, x1 + 0.7, y1 + 0.7])) return mul(c, lx < x0 || v < y0 ? 0.6 : 1.12);
	return null;
}
const BIG = {
	oak: { wood: '#b8945a', seed: 81, draw(lx, v, f, base)
	{
		const c = base(lx, v);
		for (const y of [6, 11, 16]) for (const x of [4, 9.5, 15])
		{
			const h = hole(lx, v, [x, y, x + 4, y + 3.5], c);
			if (h === 'hole') return null; if (h) return h;
		}
		if (inR(lx, v, [2.8, 4.6, 20.4, 21])) return mul(c, 0.9); //croisillons
		for (const p of [[3, 24, 10, 45], [12, 24, 20.4, 45]]) { const r = panel(lx, v, p, c); if (r) return r; }
		return c;
	} },
	spruce: { wood: '#6e4a2a', seed: 82, draw(lx, v, f, base)
	{
		let c = base(lx, v);
		const x = (lx - 1.6) % 3;
		if (x < 0.45) c = mul(c, 0.55); else if (x < 0.9) c = mul(c, 1.1);
		for (const y of [10, 21, 42]) //traverses horizontales
			if (v >= y && v < y + 2.4) { c = mul(base(lx, v), v < y + 0.5 ? 1.18 : v >= y + 1.9 ? 0.65 : 1.0); }
		for (const y of [11.2, 22.2, 43.2]) for (const x2 of [3.5, 11, 18])
			if (Math.hypot(lx - x2, v - y) < 0.5) return hex('#2b2b2e');
		return c;
	} },
	birch: { wood: '#d8cda0', seed: 83, draw(lx, v, f, base)
	{
		let c = base(lx, v);
		if (v >= 36) //soubassement plus sombre
		{
			c = mul(wood('#b6a678', 84, true)(lx, v, f), 1);
			if (inR(lx, v, [3, 38.5, 20.4, 44.5])) c = panel(lx, v, [3, 38.5, 20.4, 44.5], c);
			return c;
		}
		if (inR(lx, v, [3, 3.5, 20.4, 34]))
		{
			//treillis en losanges
			const a = (lx + v) % 5.5, b = (lx - v + 100) % 5.5;
			if (a < 0.9 || b < 0.9) return mul(c, 0.78);
			return mul(c, 1.06);
		}
		if (v >= 34 && v < 36) return mul(c, v < 34.6 ? 0.7 : 1.1);
		return c;
	} },
	jungle: { wood: '#9a6a44', seed: 85, draw(lx, v, f, base)
	{
		const c = base(lx, v);
		for (const r of [[3, 3.5, 9, 13], [3, 15, 9, 25], [12.5, 3.5, 20, 25], [3, 31, 5, 41], [7.5, 31, 9.5, 41], [12.5, 31, 14.5, 41], [17, 31, 19, 41]])
		{
			const h = hole(lx, v, r, c);
			if (h === 'hole') return null; if (h) return h;
		}
		if (v >= 26.5 && v < 29) return mul(c, v < 27 ? 1.15 : 0.85);
		return c;
	} },
	acacia: { wood: '#a85a32', seed: 86, draw(lx, v, f, base)
	{
		const c = base(lx, v);
		if ([15.5, 31.5].some(y => v >= y && v < y + 2)) return mul(c, v % 2 < 1 ? 1.12 : 0.8); //traverses
		const inBand = (v >= 3.5 && v < 15.5) || (v >= 17.5 && v < 31.5) || (v >= 33.5 && v < 45.5);
		if (inBand)
		{
			const x = (lx - 2.6) % 4;
			if (lx >= 2.6 && lx < 21 && x >= 1.5 && x < 3) return null; //claire-voie
			if (lx >= 2.6 && lx < 21 && x >= 1.1 && x < 1.5) return mul(c, 0.62);
		}
		return c;
	} },
	dark_oak: { wood: '#4a2f19', seed: 87, draw(lx, v, f, base)
	{
		const c = base(lx, v);
		for (const p of [[3, 3.5, 20.4, 14], [3, 16, 10.5, 29], [12.5, 16, 20.4, 29], [3, 31, 20.4, 45]])
		{
			const r = panel(lx, v, p, c, 1.4);
			if (!r) continue;
			const inner = [p[0] + 2, p[1] + 2, p[2] - 2, p[3] - 2];
			return inR(lx, v, inner) ? panel(lx, v, inner, mul(c, 1.05), 0.8) : mul(r, 0.95);
		}
		return c;
	} },
	iron: { metal: '#c9ccd0', seed: 88, handleCol: '#4a4c50', draw(lx, v, f, base)
	{
		let c = base(lx, v);
		const P = [3, 3, 20.5, 45];
		if (inR(lx, v, P))
		{
			const b = bevel(lx, v, P, 1.2);
			if (b) return mul(c, b > 0 ? 0.72 : 1.12); //tôle emboutie : creux
			if ([12, 22, 33].some(y => Math.abs(v - y) < 0.4)) return mul(c, 0.86); //raidisseurs
			return mul(c, 0.97);
		}
		for (const [x, y] of [[2.3, 2.3], [11, 2.3], [20.5, 2.3], [2.3, 24], [2.3, 45.7], [11, 45.7], [20.5, 45.7]])
		{
			const r = Math.hypot(lx - x, v - y);
			if (r < 0.75) return mul(hex('#7c7f85'), (lx - x) + (v - y) < 0 ? 1.4 : 0.9);
		}
		return c;
	} },
	rusty: { metal: '#7a3b22', rust: true, seed: 89, handleCol: '#1d1412', draw(lx, v, f, base)
	{
		let c = base(lx, v);
		const P = [3, 3, 20.5, 45];
		if (inR(lx, v, P))
		{
			const b = bevel(lx, v, P, 1.4);
			if (b) return mul(c, b > 0 ? 0.55 : 1.15);
			return c;
		}
		for (let y = 3; y < 46; y += 4.2)
			for (const x of [2.3, 21.6])
				if (Math.hypot(lx - x, v - y) < 0.6) return mul(hex('#20120d'), 1);
		return mul(c, 0.85);
	} }
};
for (const [n, s] of Object.entries(BIG))
	DOORS[`big_door_${n}_3x3`] = bigDoor(s);
//#end

const only = process.argv[2];
for (const [name, door] of Object.entries(DOORS))
{
	if (only && only !== name) continue;
	for (const [lvl, k] of Object.entries(LEVELS))
	{
		const S = Math.round(door.size * k), f = 1 / k, px = new Float32Array(S * S * 4);
		for (let y = 0; y < S; y++)
			for (let x = 0; x < S; x++)
			{
				const c = door.draw((x + 0.5) * f, (y + 0.5) * f, f), i = (y * S + x) * 4;
				if (!c) continue;
				px[i] = c[0]; px[i + 1] = c[1]; px[i + 2] = c[2]; px[i + 3] = c.length > 3 ? c[3] : 255;
			}
		const data = png(S, S, px);
		for (const s of SIDES)
		{
			const file = path.join(ROOT, s, lvl ? `lapapeterie_quality/${lvl}/` : '', TEX, name + '.png');
			fs.mkdirSync(path.dirname(file), { recursive: true });
			fs.writeFileSync(file, data);
		}
	}
	console.log(name + ' ok');
}
