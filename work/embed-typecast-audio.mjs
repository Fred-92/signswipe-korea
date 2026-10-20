import { readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';

const htmlPath = join('outputs', 'sign-swipe-prototype.html');
const audioDir = join('work', 'typecast-audio');
const cardIds = [
  'restaurant', 'cafe', 'convenience', 'pharmacy', 'exit', 'restroom',
  'subway', 'bus', 'market', 'bakery', 'korean-food', 'takeout',
  'payment', 'entrance', 'airport', 'police-station', 'hospital',
  'transfer', 'stop', 'open-now', 'emergency', 'fire-station', 'danger',
  'no-entry',
];

const files = readdirSync(audioDir)
  .filter((name) => /^audio_\d+_.*\.mp3$/u.test(name))
  .sort((a, b) => Number(a.match(/^audio_(\d+)/u)[1]) - Number(b.match(/^audio_(\d+)/u)[1]));

if (files.length !== cardIds.length) {
  throw new Error(`Expected ${cardIds.length} Typecast files, found ${files.length}`);
}

const entries = cardIds.map((id, index) => {
  const base64 = readFileSync(join(audioDir, files[index])).toString('base64');
  return `        '${id}':'data:audio/mpeg;base64,${base64}'`;
});

let html = readFileSync(htmlPath, 'utf8');
const replacement = `const typecastAudioById = {\n${entries.join(',\n')}\n      };`;

if (!/const typecastAudioById = \{[\s\S]*?\};/u.test(html)) {
  throw new Error('Could not find typecastAudioById in the prototype');
}

html = html.replace(/const typecastAudioById = \{[\s\S]*?\};/u, replacement);
writeFileSync(htmlPath, html);

console.log(`Embedded ${files.length} Typecast MP3 files into ${htmlPath}`);
