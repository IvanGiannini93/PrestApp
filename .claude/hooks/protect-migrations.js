#!/usr/bin/env node
// PreToolUse (Edit|Write|MultiEdit): bloquea modificar migraciones Flyway EXISTENTES.
// Crear archivos nuevos en la carpeta sí se permite.
// Args opcionales: carpetas de migraciones relativas al proyecto.
// Sin args: cualquier ruta que contenga /db/migration/.
const fs = require('fs');
const path = require('path');

let raw = '';
process.stdin.on('data', (d) => (raw += d));
process.stdin.on('end', () => {
  let input;
  try { input = JSON.parse(raw); } catch { process.exit(0); }
  const fp = input && input.tool_input && input.tool_input.file_path;
  if (!fp) process.exit(0);

  const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
  const abs = path.resolve(root, fp);
  const norm = (p) => p.replace(/\\/g, '/').toLowerCase();
  const a = norm(abs);
  const dirs = process.argv.slice(2).map((d) => norm(path.resolve(root, d)) + '/');

  const inMigrations = dirs.length ? dirs.some((d) => a.startsWith(d)) : a.includes('/db/migration/');
  if (inMigrations && fs.existsSync(abs)) {
    process.stderr.write(
      `Bloqueado: ${fp} es una migración Flyway existente y no se edita. ` +
        'Creá una nueva V<n>__descripcion.sql (podés usar /nueva-migracion).\n'
    );
    process.exit(2);
  }
  process.exit(0);
});
