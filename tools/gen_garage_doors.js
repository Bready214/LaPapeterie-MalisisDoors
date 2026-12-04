// Textures des portes de garage, dessinées à chaque niveau de qualité (pas d'agrandissement) : node tools/gen_garage_doors.js
//
// Chaque texture couvre la face d'un bloc (u 0..1 de gauche à droite, v 0..1 de haut en bas), vue de dehors pour la face avant,
// vue de dedans pour « _inside » (donc en miroir : une fenêtre à u côté rue est à 1 - u côté garage).
// Portes sectionnelles : un bloc = deux panneaux (v 0..0.5 et 0.5..1). Rideau métallique : lames de 1/8 de bloc (raccord vertical).
// Les vitres ont un alpha < 255 (rendu translucide : on voit au travers).
// Niveaux : very_low 16, low 32, défaut 64, high 128, very_high 256, ultra 512, realistic 512 avec usure, grain et rayures.
'use strict';
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const ROOT = path.join(__dirname, '..', 'src/main/resources');
const LEVELS = [
	['very_low', 16], ['low', 32], [null, 64], ['high', 128], ['very_high', 256], ['ultra', 512], ['realistic', 512]];

//#region PNG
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
function png(w, h, d)
{
	const raw = Buffer.alloc((w * 4 + 1) * h);
	for (let y = 0; y < h; y++)
		for (let x = 0; x < w * 4; x++)
			raw[y * (w * 4 + 1) + 1 + x] = Math.max(0, Math.min(255, Math.round(d[y * w * 4 + x])));
	const chunk = (type, data) =>
	{
		const len = Buffer.alloc(4);
		len.writeUInt32BE(data.length);
		const td = Buffer.concat([Buffer.from(type), data]);
		const crc = Buffer.alloc(4);
		crc.writeUInt32BE(crc32(td));
		return Buffer.concat([len, td, crc]);
	};
	const ihdr = Buffer.alloc(13);
	ihdr.writeUInt32BE(w, 0);
	ihdr.writeUInt32BE(h, 4);
	ihdr[8] = 8;
	ihdr[9] = 6;
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)),
		chunk('IEND', Buffer.alloc(0))]);
}
//#end

//#region bruit et couleurs
function hash(x, y, s)
{
	let h = (x * 374761393 + y * 668265263 + s * 1442695041) >>> 0;
	h = ((h ^ (h >>> 13)) * 1274126177) >>> 0;
	return ((h ^ (h >>> 16)) >>> 0) / 4294967296;
}
/** Bruit de valeur lissé, période 1 en coordonnées entières, raccordé sur `per` cases. */
function vnoise(x, y, s, per = 1 << 20)
{
	const xi = Math.floor(x), yi = Math.floor(y), fx = x - xi, fy = y - yi;
	const ux = fx * fx * (3 - 2 * fx), uy = fy * fy * (3 - 2 * fy);
	const m = v => ((v % per) + per) % per;
	const a = hash(m(xi), m(yi), s), b = hash(m(xi + 1), m(yi), s), c = hash(m(xi), m(yi + 1), s), d = hash(m(xi + 1), m(yi + 1), s);
	return a + (b - a) * ux + (c - a) * uy + (a - b - c + d) * ux * uy;
}
/** Bruit fractal raccordable (u, v dans 0..1 ; f = fréquence de base entière). */
function fbm(u, v, f, s, oct = 4)
{
	let t = 0, a = 0.5, n = 0;
	for (let o = 0; o < oct; o++, f *= 2, a *= 0.5)
	{
		t += a * vnoise(u * f, v * f, s + o, f);
		n += a;
	}
	return t / n;
}
const hex = c => [parseInt(c.slice(1, 3), 16), parseInt(c.slice(3, 5), 16), parseInt(c.slice(5, 7), 16)];
const mul = (c, k) => [c[0] * k, c[1] * k, c[2] * k];
const mix = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
const clamp = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
const sstep = (a, b, x) =>
{
	const t = clamp((x - a) / (b - a));
	return t * t * (3 - 2 * t);
};
//#end

/**
 * Contexte de dessin d'un niveau : N pixels, px = taille d'un pixel en uv, real = détails du niveau Réaliste.
 * `w(x)` élargit un trait à au moins un pixel pour les petites textures.
 */
function ctx(N, real)
{
	const px = 1 / N;
	return { N, px, real, w: x => Math.max(x, px * 0.999), hi: N >= 128 };
}

//#region motifs communs
/**
 * Rainure horizontale centrée en vc, de largeur w : renvoie un facteur de lumière (ombre sur le haut, reflet sur le bas, éclairage du
 * dessus) ou 1 hors de la rainure.
 */
function groove(v, vc, w, depth = 0.35)
{
	const d = (v - vc) / (w / 2);
	if (Math.abs(d) > 1)
		return 1;
	//profil en V : moitié haute à l'ombre, moitié basse éclairée
	return d < 0 ? 1 - depth * (1 + d * 0.3) : 1 + depth * 0.45 * (1 - d);
}
/** Joint entre deux panneaux à v = vc : fente sombre et lèvres. */
function joint(c, v, vc)
{
	const w = c.w(0.022);
	const d = v - vc;
	if (Math.abs(d) < w / 2)
		return 0.25;
	if (d > 0 && d < w / 2 + c.w(0.012))
		return 1.18; //lèvre éclairée du panneau du dessous
	if (d < 0 && d > -w / 2 - c.w(0.012))
		return 0.82;
	return 1;
}
/** Grain « stucco » / imitation bois de l'acier laqué. */
function stucco(c, u, v, s)
{
	if (c.N <= 32)
		return 1 + 0.03 * (hash(Math.floor(u * c.N), Math.floor(v * c.N), s) - 0.5);
	let k = 1 + 0.05 * (fbm(u, v * 4, 8, s, 3) - 0.5);
	//fines veines horizontales de l'imitation bois
	k *= 1 + 0.035 * Math.sin((v * 90 + 6 * fbm(u, v, 4, s + 3, 2)) * Math.PI);
	if (c.hi)
		k *= 1 + 0.05 * (vnoise(u * c.N * 0.5, v * c.N * 0.5, s + 9, c.N >> 1) - 0.5);
	return k;
}
/** Usure du niveau Réaliste : poussière en taches douces, petites rayures et points. */
function wear(c, u, v, s, col, amount = 1)
{
	if (!c.real)
		return col;
	const dust = fbm(u, v, 3, s + 50, 4);
	let k = 1 - 0.07 * amount * sstep(0.45, 0.8, dust);
	//rayures fines obliques
	const t = (u * 0.8 + v * 0.35) * 40;
	const line = Math.abs(t - Math.round(t));
	if (line < 0.012 && hash(Math.round(t), Math.floor(v * 6), s + 51) > 0.72)
		k *= 1 + 0.12 * amount;
	if (hash(Math.floor(u * 512), Math.floor(v * 512), s + 52) > 0.9985)
		k *= 0.7;
	const tint = mix(col, mul(hex('#8a7f6c'), (col[0] + col[1] + col[2]) / 3 / 140), 0.08 * amount * dust);
	return mul(tint, k);
}
/** Plaque de charnière / galet vue de l'intérieur (petit rectangle galvanisé avec rivets). */
function hinge(c, u, v, uc, vc, col)
{
	const hw = 0.045, hh = 0.06;
	if (Math.abs(u - uc) > hw || Math.abs(v - vc) > hh)
		return null;
	const g = hex('#a9adb0');
	let k = 0.95 + 0.1 * (1 - Math.abs(u - uc) / hw);
	if (Math.abs(u - uc) > hw - c.w(0.008) || Math.abs(v - vc) > hh - c.w(0.008))
		k = 0.7;
	for (const [du, dv] of [[-0.022, -0.033], [0.022, -0.033], [-0.022, 0.033], [0.022, 0.033]])
		if (Math.hypot(u - uc - du, v - vc - dv) < c.w(0.009))
			k = 1.25;
	return [...mul(g, k), 255];
}
//#end

//#region verre
/** Vitre : teinte légèrement bleutée, reflet diagonal, alpha faible. */
function glass(c, u, v, frosted = false)
{
	const base = hex(frosted ? '#c9d4d8' : '#9fb8c4');
	const streak = Math.max(0, 1 - Math.abs(((u + v * 0.6) % 0.5) - 0.18) / 0.05);
	let k = 1 + 0.35 * streak;
	let a = frosted ? 150 : 70;
	if (c.real)
	{
		k *= 1 + 0.06 * (fbm(u, v, 6, 77, 3) - 0.5);
		a += 15 * (fbm(u, v, 3, 78, 3) - 0.3);
	}
	if (frosted && c.N > 32)
		k *= 1 + 0.08 * (hash(Math.floor(u * c.N), Math.floor(v * c.N), 79) - 0.5);
	return [...mul(base, k), clamp(a + 60 * streak, 0, 255)];
}
/** Joint caoutchouc noir autour d'une vitre (d = distance au bord, négative dedans). */
function gasket(c, d)
{
	return d > -c.w(0.018) && d <= 0;
}
//#end

//#region portes
/** Sectionnelle acier blanc à rainures : 2 panneaux par bloc, 2 rainures par panneau. */
function sectionalFront(c, u, v)
{
	const base = hex('#ecebe6');
	let k = stucco(c, u, v, 11);
	const pv = v % 0.5;
	for (const g of [1 / 6, 2 / 6, 3 / 6])
		if (g < 0.5)
			k *= groove(pv, g * (0.5 / 0.5), c.w(0.03), 0.32);
	k *= joint(c, v, 0.5) * joint(c, v, 0) * joint(c, v, 1);
	//léger dégradé d'éclairage du ciel sur chaque panneau
	k *= 1.03 - 0.06 * (pv / 0.5);
	return [...wear(c, u, v, 12, mul(base, k)), 255];
}
/** Intérieur d'une sectionnelle : tôle galvanisée lisse, joints, charnières et galets aux bords. */
function sectionalInside(c, u, v, colorHex = '#d8d9d6')
{
	for (const jv of [0, 0.5, 1])
		for (const uc of [0.05, 0.5, 0.95])
		{
			const h = hinge(c, u, v, uc, jv, null);
			if (h)
				return h;
		}
	const base = hex(colorHex);
	let k = 1 + 0.04 * (fbm(u, v, 6, 21, 3) - 0.5);
	if (c.hi) //cristaux de galvanisation
		k *= 1 + 0.05 * (vnoise(u * 24, v * 24, 22, 24) - 0.5);
	k *= joint(c, v, 0.5) * joint(c, v, 0) * joint(c, v, 1);
	//raidisseur horizontal au milieu de chaque panneau
	const pv = v % 0.5;
	if (Math.abs(pv - 0.25) < c.w(0.025))
		k *= pv < 0.25 ? 1.12 : 0.85;
	return [...wear(c, u, v, 23, mul(base, k)), 255];
}

/** Gris anthracite micro-rainuré, hublot rond sur le panneau du haut (texture « _top »). */
function windowsFront(c, u, v, top, inside = false)
{
	const pv = v % 0.5;
	if (top && v < 0.5)
	{
		const r = Math.hypot(u - 0.5, pv - 0.25);
		const R0 = 0.155, ring = c.w(0.035);
		if (r < R0 - ring)
		{
			if (gasket(c, r - (R0 - ring)))
				return [24, 24, 26, 255];
			return glass(c, u, v);
		}
		if (r < R0)
		{
			//anneau inox bombé
			const t = (r - (R0 - ring)) / ring;
			const ang = Math.atan2(pv - 0.25, u - 0.5);
			const k = 0.75 + 0.45 * Math.sin(t * Math.PI) * (0.75 + 0.25 * Math.sin(ang * 2 + 1));
			return [...mul(hex('#c4c8cb'), k), 255];
		}
		if (r < R0 + c.w(0.012))
			return [...mul(hex(inside ? '#b8bab7' : '#2f3437'), 0.6), 255];
	}
	if (inside)
		return sectionalInside(c, u, v, '#c9cbc8');
	const base = hex('#3a4044');
	let k = 1 + 0.03 * (fbm(u, v, 8, 31, 3) - 0.5);
	//micro-rainures : une toutes les 1/24 de bloc
	if (c.N >= 64)
	{
		const t = (pv * 48) % 1;
		k *= t < 0.18 ? 0.86 : t < 0.32 ? 1.1 : 1;
	}
	else if (c.N === 32 && Math.floor(pv * 32) % 4 === 0)
		k *= 0.9;
	k *= joint(c, v, 0.5) * joint(c, v, 0) * joint(c, v, 1);
	k *= 1.04 - 0.08 * (pv / 0.5);
	return [...wear(c, u, v, 32, mul(base, k)), 255];
}

/** Vitrée intégrale : cadre en aluminium anodisé noir, vitre claire dans chaque panneau. */
function glassFront(c, u, v, inside = false)
{
	const pv = v % 0.5;
	const stile = c.w(0.07), rail = c.w(0.055);
	const du = Math.min(u, 1 - u), dv = Math.min(pv, 0.5 - pv);
	if (du > stile && dv > rail)
	{
		const d = -Math.min(du - stile, dv - rail);
		if (gasket(c, d))
			return [20, 20, 22, 255];
		return glass(c, u, v);
	}
	const base = hex(inside ? '#4a4d50' : '#2b2d30');
	let k = 1;
	//aluminium brossé : stries dans le sens du profilé
	const along = du <= stile && dv > rail ? v : u;
	if (c.N >= 64)
		k *= 1 + 0.08 * (vnoise(along * 6, (du <= stile ? u : v) * c.N, 41, 6) - 0.5);
	//chanfrein côté vitre
	const inner = du <= stile && dv > rail ? stile - du : rail - dv;
	if (inner < c.w(0.012))
		k *= 1.35;
	k *= joint(c, v, 0.5) * joint(c, v, 0) * joint(c, v, 1);
	return [...wear(c, u, v, 42, mul(base, k), 0.6), 255];
}

/** Bois : lames verticales de cèdre rainurées (6 par bloc), vernies ; rangée de deux fenêtres sur le haut (« _top »). */
function woodFront(c, u, v, top, inside = false)
{
	const pv = v % 0.5;
	if (top && v < 0.5)
	{
		for (const [a, b] of inside ? [[0.1, 0.45], [0.55, 0.9]] : [[0.1, 0.45], [0.55, 0.9]])
		{
			const v0 = 0.1, v1 = 0.38;
			if (u > a && u < b && pv > v0 && pv < v1)
			{
				const d = -Math.min(u - a, b - u, pv - v0, v1 - pv);
				const frame = c.w(0.03);
				if (d > -frame)
					return [...mul(hex(inside ? '#c9a77c' : '#6e4426'), d > -frame / 2 ? 1.1 : 0.8), 255];
				//croisillon central
				if (Math.abs(u - (a + b) / 2) < c.w(0.012))
					return [...mul(hex(inside ? '#c9a77c' : '#6e4426'), 1.05), 255];
				return glass(c, u, v);
			}
		}
	}
	const boards = 6;
	const bu = u * boards, bi = Math.floor(bu), bf = bu - bi;
	const base = hex(inside ? '#cfae82' : '#8a5530');
	const s = 60 + bi * 7;
	//veinage le long de la lame, nœuds rares
	const t = bf * 7 + 2.2 * fbm(bi * 0.37, v, 3, s, 3) + v * 1.5;
	let k = 0.92 + 0.13 * (0.5 + 0.5 * Math.sin(t * Math.PI * 1.6));
	k *= 0.94 + 0.12 * hash(bi, 0, s);
	if (c.N >= 64)
		k *= 1 + 0.07 * (vnoise(bf * 40, v * 3 * c.N / 64, s + 1) - 0.5);
	if (c.real)
	{
		k *= 1 + 0.06 * (vnoise(bf * 160, v * 18, s + 2) - 0.5);
		const kn = Math.hypot((bf - 0.5) * 0.6, (v - hash(bi, 5, s)) * 2.4);
		if (hash(bi, 6, s) > 0.6 && kn < 0.05)
			k *= 0.65 + 0.35 * kn / 0.05;
	}
	//rainure en V entre lames
	const e = Math.min(bf, 1 - bf) / boards;
	if (e < c.w(0.012))
		k *= 0.45;
	else if (c.N > 16 && bf < 0.5 && e < c.w(0.012) * 2)
		k *= 1.12;
	k *= joint(c, v, 0.5) * joint(c, v, 0) * joint(c, v, 1);
	return [...wear(c, u, v, 61, mul(base, k), 0.8), 255];
}

/** Basculante : tôle crème à nervures verticales trapézoïdales (8 par bloc). */
function tiltFront(c, u, v)
{
	const base = hex('#e3d9b9');
	const f = (u * 8) % 1;
	let k = 1;
	//profil : plat, flanc éclairé, sommet, flanc à l'ombre
	if (f < 0.12)
		k = 1.16;
	else if (f < 0.42)
		k = 1.04;
	else if (f < 0.54)
		k = 0.78;
	else
		k = 0.96;
	if (c.N <= 32)
		k = Math.floor(u * c.N) % (c.N / 8) === 0 ? 0.82 : 1.02;
	k *= 1 + 0.03 * (fbm(u, v, 6, 71, 3) - 0.5);
	let col = mul(base, k);
	if (c.real) //traces de rouille sous les nervures
	{
		const r = fbm(u, v, 5, 72, 4);
		if (f > 0.42 && f < 0.6 && r > 0.6)
			col = mix(col, hex('#8a4a22'), 0.35 * sstep(0.6, 0.75, r));
	}
	return [...wear(c, u, v, 73, col), 255];
}
/** Basculante côté garage : tôle galvanisée et cadre en tube à mi-hauteur et sur les bords. */
function tiltInside(c, u, v)
{
	const base = hex('#bfc3c4');
	let k = 1 + 0.05 * (fbm(u, v, 6, 81, 3) - 0.5);
	if (c.hi)
		k *= 1 + 0.06 * (vnoise(u * 20, v * 20, 82, 20) - 0.5);
	const f = (u * 8) % 1;
	k *= f < 0.42 ? 0.97 : f < 0.54 ? 1.1 : 0.94; //nervures vues de dos
	const tube = c.w(0.06);
	for (const vc of [0.5])
		if (Math.abs(v - vc) < tube)
			k = 0.85 + 0.35 * (1 - Math.abs(v - vc) / tube);
	return [...wear(c, u, v, 83, mul(base, k)), 255];
}

/** Rideau métallique : lames d'aluminium galbées (8 par bloc) avec fentes d'aération. */
function rollerSlats(c, u, v, inside = false)
{
	const base = hex(inside ? '#9fa3a6' : '#d2d4d2');
	const t = (v * 8) % 1;
	//galbe : reflet en haut de la lame, ombre en bas, crochet sombre entre deux lames
	let k = t < 0.08 ? 0.45 : 0.9 + 0.25 * Math.sin((t - 0.08) / 0.92 * Math.PI) - 0.12 * ((t - 0.08) / 0.92);
	if (c.N <= 16)
		k = t < 0.5 ? 0.62 : 1.02;
	if (c.N >= 64)
		k *= 1 + 0.05 * (vnoise(u * 4, v * c.N, 91, 4) - 0.5); //brossage horizontal
	//fentes d'aération sur une lame sur quatre
	const slat = Math.floor(v * 8);
	if (!inside && slat % 4 === 1 && c.N >= 32)
	{
		const su = (u * 6) % 1;
		if (su > 0.2 && su < 0.8 && t > 0.42 && t < 0.42 + Math.max(0.12, 8 / c.N))
			k = 0.18;
	}
	return [...wear(c, u, v, 92, mul(base, k), 0.7), 255];
}

/** Tôle d'acier galvanisé des rails, bords, bras et coffre. */
function frame(c, u, v)
{
	const base = hex('#a8acae');
	let k = 1 + 0.06 * (fbm(u, v, 4, 101, 3) - 0.5);
	if (c.N >= 64)
		k *= 1 + 0.07 * (vnoise(u * 3, v * c.N * 0.75, 102, 3) - 0.5);
	if (c.hi)
		k *= 1 + 0.05 * (vnoise(u * 28, v * 28, 103, 28) - 0.5);
	return [...wear(c, u, v, 104, mul(base, k)), 255];
}
//#end

const TEXTURES = {
	garage_door: sectionalFront,
	garage_door_inside: (c, u, v) => sectionalInside(c, u, v),
	garage_door_windows: (c, u, v) => windowsFront(c, u, v, false),
	garage_door_windows_inside: (c, u, v) => windowsFront(c, u, v, false, true),
	garage_door_windows_top: (c, u, v) => windowsFront(c, u, v, true),
	garage_door_windows_top_inside: (c, u, v) => windowsFront(c, 1 - u, v, true, true),
	garage_door_glass: (c, u, v) => glassFront(c, u, v),
	garage_door_glass_inside: (c, u, v) => glassFront(c, 1 - u, v, true),
	garage_door_wood: (c, u, v) => woodFront(c, u, v, false),
	garage_door_wood_inside: (c, u, v) => woodFront(c, u, v, false, true),
	garage_door_wood_top: (c, u, v) => woodFront(c, u, v, true),
	garage_door_wood_top_inside: (c, u, v) => woodFront(c, 1 - u, v, true, true),
	garage_door_tilt: tiltFront,
	garage_door_tilt_inside: tiltInside,
	garage_door_roller: (c, u, v) => rollerSlats(c, u, v),
	garage_door_roller_inside: (c, u, v) => rollerSlats(c, u, v, true),
	garage_door_frame: frame,
};

function render(fn, N, real)
{
	const c = ctx(N, real);
	const ss = N <= 32 ? 1 : N >= 512 ? 2 : 3;
	const d = new Float32Array(N * N * 4);
	for (let y = 0; y < N; y++)
		for (let x = 0; x < N; x++)
		{
			let r = 0, g = 0, b = 0, a = 0;
			for (let j = 0; j < ss; j++)
				for (let i = 0; i < ss; i++)
				{
					const p = fn(c, (x + (i + 0.5) / ss) / N, (y + (j + 0.5) / ss) / N);
					//moyenne pondérée par l'alpha pour ne pas assombrir le bord des vitres
					r += p[0] * p[3];
					g += p[1] * p[3];
					b += p[2] * p[3];
					a += p[3];
				}
			const o = (y * N + x) * 4;
			d[o] = a ? r / a : 0;
			d[o + 1] = a ? g / a : 0;
			d[o + 2] = a ? b / a : 0;
			d[o + 3] = a / (ss * ss);
		}
	return png(N, N, d);
}

for (const [level, N] of LEVELS)
{
	const dir = level ? path.join(ROOT, 'lapapeterie_quality', level, 'assets/malisisdoors/textures/block')
		: path.join(ROOT, 'assets/malisisdoors/textures/block');
	fs.mkdirSync(dir, { recursive: true });
	for (const [name, fn] of Object.entries(TEXTURES))
		fs.writeFileSync(path.join(dir, name + '.png'), render(fn, N, level === 'realistic'));
	//ancienne texture du haut (la porte sectionnelle n'en a plus)
	fs.rmSync(path.join(dir, 'garage_door_top.png'), { force: true });
	console.log((level || 'défaut') + ' : ' + N + ' px');
}
