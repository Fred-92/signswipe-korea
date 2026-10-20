import { readFileSync, writeFileSync, readdirSync } from 'node:fs';
import { join, basename } from 'node:path';

const htmlPath = 'C:/Users/lsg02/Documents/Codex/2026-10-16/prd-srs/outputs/sign-swipe-prototype.html';
const assetDir = 'C:/Users/lsg02/Documents/Codex/2026-10-16/prd-srs/outputs/sign-assets';
let html = readFileSync(htmlPath, 'utf8');

for (const filename of readdirSync(assetDir).filter(name => name.endsWith('.webp'))) {
  const relativePath = `sign-assets/${filename}`;
  if (!html.includes(relativePath)) continue;
  const encoded = readFileSync(join(assetDir, filename)).toString('base64');
  html = html.replaceAll(relativePath, `data:image/webp;base64,${encoded}`);
}

writeFileSync(htmlPath, html, 'utf8');
console.log(`Embedded ${readdirSync(assetDir).filter(name => name.endsWith('.webp') && html.includes(`data:image/webp;base64,`)).length ? 'all referenced' : 'no'} images into ${basename(htmlPath)}`);
