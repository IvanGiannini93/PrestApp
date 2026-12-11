#!/usr/bin/env node
// PostToolUse (Edit|Write|MultiEdit): formatea con Prettier el archivo editado si está en el frontend.
// Arg 1: carpeta del frontend relativa al proyecto (default ".").
// Usa el Prettier local del frontend (sin npx ni shell). Nunca hace fallar la edición.
const fs = require('fs');
const path = require('path');
const { spawnSync } = require('child_process');

let raw = '';
process.stdin.on('data', (d) => (raw += d));
process.stdin.on('end', () => {
  try {
    const input = JSON.parse(raw);
    const fp = input && input.tool_input && input.tool_input.file_path;
    if (!fp) return;
    const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
    const front = path.resolve(root, process.argv[2] || '.');
    const abs = path.resolve(root, fp);
    const norm = (p) => p.replace(/\\/g, '/').toLowerCase();
    if (!norm(abs).startsWith(norm(front) + '/')) return;
    if (/\/(node_modules|dist|build)\//.test(norm(abs))) return;
    if (!/\.(tsx?|jsx?|mjs|cjs|css|scss|json|md|html)$/i.test(abs)) return;
    if (!fs.existsSync(abs)) return;

    const pkgJson = require.resolve('prettier/package.json', { paths: [front] });
    const pkg = JSON.parse(fs.readFileSync(pkgJson, 'utf8'));
    const binRel = typeof pkg.bin === 'string' ? pkg.bin : pkg.bin.prettier;
    const bin = path.join(path.dirname(pkgJson), binRel);
    const r = spawnSync(process.execPath, [bin, '--write', '--ignore-unknown', abs], {
      cwd: front, encoding: 'utf8', timeout: 30000,
    });
    if (r.status !== 0) process.stderr.write(`prettier falló en ${fp}: ${(r.stderr || '').slice(0, 300)}\n`);
  } catch (e) {
    process.stderr.write(`format-frontend: ${e.message}\n`);
  }
});
