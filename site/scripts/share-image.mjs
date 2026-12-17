// Draws the link preview image (public/og.png, 1200x630) and the Apple touch
// icon (public/apple-touch-icon.png, 180x180) in the site's colours.
//
// Run from site/ with `npm run share-image`, then commit the PNGs. The text is
// set in Inter and DejaVu Sans Mono, so both need to be installed where it runs;
// without them the text falls back to whatever fonts the system has.
import { readFile } from 'node:fs/promises';
import sharp from 'sharp';

const W = 1200;
const H = 630;

const colors = {
  bg: '#161826',
  panel: '#1c1f30',
  border: '#363a4b',
  text: '#eceef4',
  muted: '#c3c6d4',
  faint: '#8b8fa3',
  accent: '#7c5cff',
  accentHigh: '#d3c9ff',
  change: '#2ec4b6',
};

// The first permutations of 1..4 in Steinhaus–Johnson–Trotter order, taken
// from the examples the site shows, so the picture matches the library.
const orders = JSON.parse(await readFile(new URL('../src/data/orders.json', import.meta.url), 'utf8'));
const rows = orders['permutation.STEINHAUS_JOHNSON_TROTTER'].cases.find((c) => c.id === 'set').rows.slice(0, 7);

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

function logo(x, y, size) {
  const s = size / 32;
  const r = (rx, ry, w, fill, stroke) =>
    `<rect x="${x + rx * s}" y="${y + ry * s}" width="${w * s}" height="${w * s}" rx="${2 * s}" ` +
    (stroke ? `fill="none" stroke="${stroke}" stroke-width="${1.5 * s}"` : `fill="${fill}"`) + '/>';
  return [
    r(2.75, 2.75, 7.5, null, colors.faint),
    r(12.25, 12.25, 7.5, null, colors.faint),
    r(21.75, 2.75, 7.5, null, colors.faint),
    r(2.75, 21.75, 7.5, null, colors.faint),
    r(21.75, 21.75, 7.5, null, colors.faint),
    r(12, 2, 8, colors.accent),
    r(2, 12, 8, colors.accent),
    r(22, 12, 8, colors.change),
    r(12, 22, 8, colors.accent),
  ].join('');
}

function sequencePanel(x, y) {
  const cell = 48;
  const gap = 12;
  const rowGap = 12;
  const padX = 34;
  const head = 62;
  const width = padX * 2 + rows[0].length * cell + (rows[0].length - 1) * gap;
  const height = head + rows.length * cell + (rows.length - 1) * rowGap + 30;
  let out = `<rect x="${x}" y="${y}" width="${width}" height="${height}" rx="20" fill="${colors.panel}" stroke="${colors.border}" stroke-width="2"/>`;
  out += `<text x="${x + padX}" y="${y + 40}" font-family="Inter" font-weight="500" font-size="17" fill="${colors.faint}">Steinhaus–Johnson–Trotter</text>`;
  out += `<line x1="${x}" x2="${x + width}" y1="${y + head - 8}" y2="${y + head - 8}" stroke="${colors.border}" stroke-width="2"/>`;
  rows.forEach((row, i) => {
    const prev = rows[i - 1];
    row.forEach((v, j) => {
      const changed = prev && prev[j] !== v;
      const cx = x + padX + j * (cell + gap);
      const cy = y + head + 8 + i * (cell + rowGap);
      out += `<rect x="${cx}" y="${cy}" width="${cell}" height="${cell}" rx="9" ` +
        (changed
          ? `fill="${colors.change}" fill-opacity="0.18" stroke="${colors.change}" stroke-width="2"/>`
          : `fill="none" stroke="${colors.border}" stroke-width="2"/>`);
      out += `<text x="${cx + cell / 2}" y="${cy + cell / 2 + 9}" text-anchor="middle" font-family="DejaVu Sans Mono, monospace" font-size="25" ` +
        `font-weight="${changed ? 700 : 400}" fill="${changed ? colors.text : colors.muted}">${esc(v)}</text>`;
    });
  });
  return { svg: out, width, height };
}

const panel = sequencePanel(0, 0);
const panelX = W - 80 - panel.width;
const panelY = Math.round((H - panel.height) / 2);
const placed = sequencePanel(panelX, panelY);

const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">
  <defs>
    <radialGradient id="glowA" cx="0.12" cy="0.05" r="0.7">
      <stop offset="0" stop-color="${colors.accent}" stop-opacity="0.30"/>
      <stop offset="1" stop-color="${colors.accent}" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="glowB" cx="0.95" cy="1" r="0.6">
      <stop offset="0" stop-color="${colors.change}" stop-opacity="0.16"/>
      <stop offset="1" stop-color="${colors.change}" stop-opacity="0"/>
    </radialGradient>
    <linearGradient id="title" x1="0" y1="0" x2="1" y2="0.2">
      <stop offset="0" stop-color="${colors.accentHigh}"/>
      <stop offset="0.6" stop-color="${colors.accent}"/>
      <stop offset="1" stop-color="${colors.change}"/>
    </linearGradient>
  </defs>
  <rect width="${W}" height="${H}" fill="${colors.bg}"/>
  <rect width="${W}" height="${H}" fill="url(#glowA)"/>
  <rect width="${W}" height="${H}" fill="url(#glowB)"/>
  ${logo(80, 92, 72)}
  <text x="80" y="268" font-family="Inter" font-weight="800" font-size="74" letter-spacing="-1.5" fill="url(#title)">Java</text>
  <text x="80" y="352" font-family="Inter" font-weight="800" font-size="74" letter-spacing="-1.5" fill="url(#title)">Combinatorics</text>
  <text font-family="Inter" font-size="29" fill="${colors.muted}">
    <tspan x="80" y="420">Combinations and permutations for Java.</tspan>
    <tspan x="80" y="460">Fast iteration, ranking, streams and</tspan>
    <tspan x="80" y="500">14 orders, including Gray codes.</tspan>
  </text>
  <text x="80" y="566" font-family="Inter" font-weight="500" font-size="22" fill="${colors.faint}">ctrimble.github.io/combinatorics</text>
  ${placed.svg}
</svg>`;

const out = new URL('../public/', import.meta.url);
await sharp(Buffer.from(svg)).png({ compressionLevel: 9 }).toFile(new URL('og.png', out).pathname);

// Apple touch icon: the logo on the site's dark background.
const icon = `<svg xmlns="http://www.w3.org/2000/svg" width="180" height="180" viewBox="0 0 180 180">
  <rect width="180" height="180" fill="${colors.bg}"/>
  ${logo(30, 30, 120)}
</svg>`;
await sharp(Buffer.from(icon)).png({ compressionLevel: 9 }).toFile(new URL('apple-touch-icon.png', out).pathname);

console.log('Wrote public/og.png and public/apple-touch-icon.png');
