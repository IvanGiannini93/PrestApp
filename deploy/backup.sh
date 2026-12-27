#!/usr/bin/env bash
# Backup de la base de PrestApp: pg_dump comprimido en backups/, copia en S3 (si BACKUP_S3_BUCKET está definida en el
# .env) y borrado de los dumps locales de más de 30 días. Se corre desde cron (ver DEPLOY.md, «Backups de Postgres»):
#   30 2 * * * /opt/prestapp/deploy/backup.sh >> /opt/prestapp/backup.log 2>&1
# Usa el dueño de la base (DB_USERNAME): con Row Level Security, otro usuario saca un dump incompleto.
set -euo pipefail

# cron corre con un PATH mínimo: la AWS CLI de snap está en /snap/bin y docker puede estar en /usr/local/bin.
export PATH="/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/snap/bin:$PATH"

cd "$(dirname "$0")/.."

# Lee solo las variables que usa: el .env no se ejecuta con "source" (un valor con espacios, como MAIL_FROM, lo rompe).
variable() { { grep -E "^$1=" .env || true; } | tail -n 1 | cut -d= -f2- | tr -d "\"'\r"; }
DB_USERNAME="$(variable DB_USERNAME)"
BACKUP_S3_BUCKET="$(variable BACKUP_S3_BUCKET)"
if [ -z "$DB_USERNAME" ]; then
  echo "$(date '+%F %T') error: falta DB_USERNAME en $(pwd)/.env" >&2
  exit 1
fi

mkdir -p backups
ARCHIVO="backups/prestapp_$(date +%F_%H%M).dump"

docker compose -f docker-compose.prod.yml exec -T db \
  pg_dump -U "$DB_USERNAME" -d prestapp --format=custom > "$ARCHIVO" || { rm -f "$ARCHIVO"; exit 1; }
echo "$(date '+%F %T') backup: $ARCHIVO ($(du -h "$ARCHIVO" | cut -f1))"

# Antes de subir: si la copia a S3 falla, los dumps viejos se borran igual.
find backups -name '*.dump' -mtime +30 -delete

if [ -n "$BACKUP_S3_BUCKET" ]; then
  aws s3 cp --only-show-errors "$ARCHIVO" "s3://$BACKUP_S3_BUCKET/$(basename "$ARCHIVO")"
  echo "$(date '+%F %T') copiado a s3://$BACKUP_S3_BUCKET"
fi
