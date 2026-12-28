#!/usr/bin/env bash
# Backup do Postgres: arquivo local em deploy/backups e cópia no bucket R2 privado.
set -euo pipefail
cd "$(dirname "$0")"
source ./lib.sh
umask 077
mkdir -p backups

file="saude-facil-$(date -u +%Y%m%dT%H%M%SZ).dump"
trap 'rm -f "backups/$file.tmp"' EXIT

"${COMPOSE[@]}" exec -T postgres pg_dump -U postgres -d consulta_facil_db -Fc > "backups/$file.tmp"
mv "backups/$file.tmp" "backups/$file"

bucket="$(env_get BACKUP_R2_BUCKET)"
if [ -z "$bucket" ]; then
  echo "ERRO: BACKUP_R2_BUCKET vazio; backup ficou só na VPS: backups/$file" >&2
  exit 1
fi
r2 copy "/backups/$file" "r2:$bucket/postgres/"

# Mantém 7 dias na VPS (no R2, use uma regra de ciclo de vida)
find backups -name 'saude-facil-*.dump' -mtime +7 -delete
echo "Backup OK: $file"
