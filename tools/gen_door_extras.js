// Textures de la clé de porte et de la sonnette (16x16) : node tools/gen_door_extras.js
const fs = require('fs'), path = require('path'), zlib = require('zlib');
const TEX = path.join(__dirname, '../src/main/resources/assets/malisisdoors/textures');

function png(w, h, px)
{
	const crcTable = Array.from({ length: 256 }, (_, n) => { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; return c >>> 0; });
	const crc = b => { let c = 0xffffffff; for (const x of b) c = crcTable[(c ^ x) & 0xff] ^ (c >>> 8); return (c ^ 0xffffffff) >>> 0; };
	const chunk = (t, d) => { const l = Buffer.alloc(4); l.writeUInt32BE(d.length); const td = Buffer.concat([Buffer.from(t), d]); const c = Buffer.alloc(4); c.writeUInt32BE(crc(td)); return Buffer.concat([l, td, c]); };
	const raw = Buffer.alloc((w * 4 + 1) * h);
	for (let y = 0; y < h; y++) { raw[y * (w * 4 + 1)] = 0; for (let x = 0; x < w * 4; x++) raw[y * (w * 4 + 1) + 1 + x] = px[(y * w) * 4 + x]; }
	const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6;
	return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}

// dessin à partir d'une grille de caractères et d'une palette
function draw(file, rows, pal)
{
	const px = Buffer.alloc(16 * 16 * 4);
	rows.forEach((r, y) => [...r].forEach((ch, x) =>
	{
		const c = pal[ch];
		if (!c) return;
		px.set([parseInt(c.slice(1, 3), 16), parseInt(c.slice(3, 5), 16), parseInt(c.slice(5, 7), 16), 255], (y * 16 + x) * 4);
	}));
	fs.mkdirSync(path.dirname(file), { recursive: true });
	fs.writeFileSync(file, png(16, 16, px));
}

// clé en laiton : anneau en haut à gauche, panneton en bas à droite
draw(path.join(TEX, 'item/door_key.png'), [
	'................',
	'...dddd.........',
	'..dhhhhd........',
	'.dhb..bmd.......',
	'.dh....md.......',
	'.dh....md.......',
	'.dbm..mmd.......',
	'..dmmmmdd.......',
	'...dddhbd.......',
	'.......dhbd.....',
	'........dhbd....',
	'.........dhbdd..',
	'..........dhbmd.',
	'.........ddbmd..',
	'..........dmmd..',
	'...........dd...'], { d: '#5a3d0c', h: '#fff1a8', b: '#e7b53a', m: '#b07f1c' });

// sonnette : plaque claire, bouton doré, petit voyant
const bell = { o: '#3a3a3a', p: '#e9e4d8', s: '#c9c2b1', l: '#fbf8f0', g: '#e0b43c', y: '#fff0a0', k: '#8c6a1c', r: '#7fd0ff' };
draw(path.join(TEX, 'block/doorbell.png'), [
	// plaque de face (0..5, 0..8), bouton (8..10, 0..2), côtés (12..13)
	'lllll...yg..pp..',
	'lppps...gk..ps..',
	'lpprp.......ps..',
	'lppps.......ps..',
	'lppps.......ps..',
	'lppps.......ps..',
	'lppps.......ps..',
	'lppps.......ps..',
	'sssss.......ss..',
	'................',
	'................',
	'................',
	'................',
	'................',
	'................',
	'................'], bell);
draw(path.join(TEX, 'item/doorbell.png'), [
	'................',
	'.....oooooo.....',
	'....olllllso....',
	'....olppppso....',
	'....olpprpso....',
	'....olppppso....',
	'....olpoopso....',
	'....ologkopo....',
	'....olgyykso....',
	'....olgygkso....',
	'....olokkopo....',
	'....olpoopso....',
	'....olppppso....',
	'....olssssso....',
	'.....oooooo.....',
	'................'], bell);
console.log('ok');
