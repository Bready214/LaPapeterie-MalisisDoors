// Rideaux d'un bloc (curtain_panel_<couleur>) : textures (dessinées directement à chaque niveau de qualité),
// modèles des 4 étapes de repli, blockstates, modèles d'objet, traductions et recettes. Écrit côté Forge et Fabric.
// Usage : node tools/gen_curtain_panels.js
'use strict';
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const ROOT = path.join(__dirname, '..');
const SIDES = ['src/main/resources', 'fabric/src/main/resources'];
const COLORS = {
	white: 0xe9ecec, orange: 0xf07613, magenta: 0xbd44b3, light_blue: 0x3aafd9, yellow: 0xf8c627, lime: 0x70b919, pink: 0xed8dac,
	gray: 0x3e4447, light_gray: 0x8e8e86, cyan: 0x158991, purple: 0x792aac, blue: 0x35399d, brown: 0x724728, green: 0x546d1b,
	red: 0xa12722, black: 0x141519
};
// taille de la texture par niveau (pas de 16x16) ; '' = texture de base
const LEVELS = { '': 64, very_low: 32, low: 32, high: 64, very_high: 128, ultra: 256, realistic: 512 };
const WIDTH = [16, 11, 7, 4], DEPTH = [1, 1.5, 2.2, 3];

function write(rel, data)
{
	for (const s of SIDES)
	{
		const f = path.join(ROOT, s, rel);
		fs.mkdirSync(path.dirname(f), { recursive: true });
		fs.writeFileSync(f, typeof data === 'string' ? data : data);
	}
}
const json = o => JSON.stringify(o, null, 2) + '\n';

//#region PNG
const CRC = (() => { const t = []; for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c >>> 0; } return t; })();
function crc(b) { let c = 0xffffffff; for (const x of b) c = CRC[(c ^ x) & 255] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; }
function chunk(t, d) { const l = Buffer.alloc(4); l.writeUInt32BE(d.length); const td = Buffer.concat([Buffer.from(t), d]); const c = Buffer.alloc(4); c.writeUInt32BE(crc(td)); return Buffer.concat([l, td, c]); }
function png(w, h, px)
{
	const raw = Buffer.alloc((w * 4 + 1) * h);
	for (let y = 0; y < h; y++)
		for (let x = 0; x < w; x++)
			for (let i = 0; i < 4; i++)
				raw[y * (w * 4 + 1) + 1 + x * 4 + i] = Math.max(0, Math.min(255, Math.round(px[(y * w + x) * 4 + i])));
	const ih = Buffer.alloc(13); ih.writeUInt32BE(w); ih.writeUInt32BE(h, 4); ih[8] = 8; ih[9] = 6;
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ih), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}
function hash(x, y, s) { let h = (x * 374761393 + y * 668265263 + s * 2147483647) | 0; h = Math.imul(h ^ (h >>> 13), 1274126177); return ((h ^ (h >>> 16)) >>> 0) / 4294967296; }
function smooth(t, s) { const i = Math.floor(t), f = t - i, u = f * f * (3 - 2 * f); return hash(i, 0, s) * (1 - u) + hash(i + 1, 0, s) * u; }
//#end

/**
 * Tissu vu de face, en coordonnées de bloc u, v (0..16) : 4 plis verticaux, tête froncée en haut, ourlet en bas.
 * Dessiné pixel par pixel à la taille demandée : le détail (fils, trame) dépend de la résolution.
 */
function cloth(hex, size, seed, realistic)
{
	const base = [(hex >> 16) & 255, (hex >> 8) & 255, hex & 255];
	const px = new Float32Array(size * size * 4), p = 16 / size;
	const tones = realistic ? 0 : Math.round(4 + Math.log2(size)); // pixel art : palette réduite
	for (let y = 0; y < size; y++)
		for (let x = 0; x < size; x++)
		{
			const u = (x + 0.5) * p, v = (y + 0.5) * p;
			//plis : profil arrondi, légèrement irrégulier, plus marqués vers le bas (le tissu tombe)
			const ph = (u + 0.35 * Math.sin(v * 0.4 + seed)) / 4 * Math.PI * 2;
			let k = 0.8 + 0.2 * Math.cos(ph) + 0.05 * Math.sin(ph * 2) - 0.04 * (smooth(u * 0.7, seed) - 0.5);
			//creux d'ombre entre deux plis
			const dist = Math.abs(((u + 0.35 * Math.sin(v * 0.4 + seed)) % 4) - 2);
			if (dist > 1.75) k *= 0.88;
			//tête froncée (0..1.5) et ourlet (15..16)
			if (v < 1.5) k = 0.86 + 0.14 * Math.cos(u * Math.PI * 2 / 1.33) - (v < 0.5 ? 0.1 : 0);
			if (v > 14.8) k *= v > 15.6 ? 0.72 : 0.9;
			if (Math.abs(v - 14.8) < p * 0.6 && size >= 64) k *= 0.82; //couture de l'ourlet
			//trame : visible seulement quand les pixels sont assez petits
			if (size >= 128)
			{
				const tx = Math.floor(u * size / 32), ty = Math.floor(v * size / 32);
				k *= 1 + ((tx + ty) % 2 ? 0.025 : -0.025) + 0.03 * (hash(tx, ty, seed) - 0.5);
			}
			else
				k *= 1 + 0.04 * (hash(x, y, seed) - 0.5);
			if (realistic) //fibres fines et légère variation de teinture
				k *= 1 + 0.03 * (hash(Math.floor(u * 64), Math.floor(v * 8), seed + 5) - 0.5) + 0.03 * (smooth(v * 0.3 + u * 0.05, seed + 9) - 0.5);
			let c = base.map(b => b * k);
			if (tones)
			{
				const q = 255 / (tones * 2.5);
				c = c.map(t => Math.round(t / q) * q);
			}
			const i = (y * size + x) * 4;
			px[i] = c[0]; px[i + 1] = c[1]; px[i + 2] = c[2]; px[i + 3] = 255;
		}
	return png(size, size, px);
}

// textures
let seed = 1;
for (const [name, hex] of Object.entries(COLORS))
{
	seed++;
	for (const [lvl, size] of Object.entries(LEVELS))
		write(path.join(lvl ? `lapapeterie_quality/${lvl}/` : '', `assets/malisisdoors/textures/block/curtain_panel/${name}.png`), cloth(hex, size, seed, lvl === 'realistic'));
}

// modèles gabarits : orientation nord (tissu tourné vers le nord, bloc d'accroche au sud), « left » = côté est (x haut)
for (const side of ['left', 'right'])
	for (let st = 0; st < 4; st++)
	{
		const w = WIDTH[st], d = DEPTH[st], x0 = side === 'left' ? 16 - w : 0, x1 = side === 'left' ? 16 : w;
		const z0 = 15.5 - d, z1 = 15.5;
		const face = { uv: [0, 0, 16, 16], texture: '#cloth' };
		write(`assets/malisisdoors/models/block/curtain_panel/template_${side}_${st}.json`, json({
			parent: 'minecraft:block/block',
			textures: { particle: '#cloth', rod: 'minecraft:block/iron_block' },
			elements: [
				{ from: [x0, 0, z0], to: [x1, 15.4, z1], faces: {
					north: face, south: face,
					east: { uv: [0, 0, 2, 16], texture: '#cloth' }, west: { uv: [14, 0, 16, 16], texture: '#cloth' },
					up: { uv: [0, 0, 16, 2], texture: '#cloth' }, down: { uv: [0, 14, 16, 16], texture: '#cloth' } } },
				{ from: [0, 15.2, 15.2], to: [16, 16, 16], faces: {
					north: { uv: [0, 0, 16, 1], texture: '#rod' }, down: { uv: [0, 0, 16, 1], texture: '#rod' }, up: { uv: [0, 0, 16, 1], texture: '#rod' },
					east: { uv: [0, 0, 1, 1], texture: '#rod', cullface: 'east' }, west: { uv: [0, 0, 1, 1], texture: '#rod', cullface: 'west' } } }
			]
		}));
	}

const ROT = { north: 0, east: 90, south: 180, west: 270 };
const lang = { en_us: {}, fr_fr: {} };
const EN = { white: 'White', orange: 'Orange', magenta: 'Magenta', light_blue: 'Light Blue', yellow: 'Yellow', lime: 'Lime', pink: 'Pink', gray: 'Gray',
	light_gray: 'Light Gray', cyan: 'Cyan', purple: 'Purple', blue: 'Blue', brown: 'Brown', green: 'Green', red: 'Red', black: 'Black' };
const FR = { white: 'blanc', orange: 'orange', magenta: 'magenta', light_blue: 'bleu clair', yellow: 'jaune', lime: 'vert clair', pink: 'rose', gray: 'gris',
	light_gray: 'gris clair', cyan: 'cyan', purple: 'violet', blue: 'bleu', brown: 'marron', green: 'vert', red: 'rouge', black: 'noir' };
for (const name of Object.keys(COLORS))
{
	const id = 'curtain_panel_' + name, tex = `malisisdoors:block/curtain_panel/${name}`;
	const variants = {};
	for (const side of ['left', 'right'])
		for (let st = 0; st < 4; st++)
		{
			write(`assets/malisisdoors/models/block/curtain_panel/${name}_${side}_${st}.json`,
				json({ parent: `malisisdoors:block/curtain_panel/template_${side}_${st}`, textures: { cloth: tex } }));
			for (const [f, r] of Object.entries(ROT))
				variants[`facing=${f},side=${side},stage=${st}`] = r ? { model: `malisisdoors:block/curtain_panel/${name}_${side}_${st}`, y: r }
					: { model: `malisisdoors:block/curtain_panel/${name}_${side}_${st}` };
		}
	write(`assets/malisisdoors/blockstates/${id}.json`, json({ variants }));
	write(`assets/malisisdoors/models/item/${id}.json`, json({ parent: `malisisdoors:block/curtain_panel/${name}_left_0` }));
	write(`data/malisisdoors/recipes/${id}.json`, json({
		type: 'minecraft:crafting_shaped', pattern: ['S', 'W'], key: { S: { item: 'minecraft:stick' }, W: { item: `minecraft:${name}_wool` } },
		result: { item: `malisisdoors:${id}`, count: 2 } }));
	lang.en_us[`block.malisisdoors.${id}`] = `${EN[name]} Curtain Panel`;
	lang.fr_fr[`block.malisisdoors.${id}`] = `Pan de rideau ${FR[name]}`;
}
// traductions : ajoutées (ou remplacées) à la fin des fichiers existants
for (const [l, add] of Object.entries(lang))
	for (const s of SIDES)
	{
		const f = path.join(ROOT, s, `assets/malisisdoors/lang/${l}.json`);
		const o = JSON.parse(fs.readFileSync(f, 'utf8'));
		Object.assign(o, add);
		fs.writeFileSync(f, json(o));
	}
console.log('rideaux d\'un bloc : ' + Object.keys(COLORS).length + ' couleurs');
