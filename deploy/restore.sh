#!/usr/bin/env bash
# Restaura um backup. Uso: ./restore.sh <arquivo.dump>
# O arquivo é procurado em deploy/backups; se não estiver lá, é baixado do R2.
set -euo pipefail
cd "$(dirname "$0")"
source ./lib.sh

[ $# -eq 1 ] || { echo "Uso: $0 <arquivo.dump>" >&2; exit 1; }
file="$(basename "$1")"
umask 077
mkdir -p backups
[ -f "backups/$file" ] || r2 copy "r2:$(env_get BACKUP_R2_BUCKET)/postgres/$file" /backups/
[ -f "backups/$file" ] || { echo "Arquivo não encontrado: $file" >&2; exit 1; }

read -r -p "Substituir o banco atual por $file? Digite RESTAURAR: " answer
[ "$answer" = "RESTAURAR" ] || { echo "Cancelado."; exit 1; }

psql_admin() {
  "${COMPOSE[@]}" exec -T postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 "$@"
}

# 1) Usuário da aplicação (não vem no dump)
"${COMPOSE[@]}" exec -T postgres sh -c 'psql -U postgres -d postgres -q -v ON_ERROR_STOP=1 -v pw="$APP_DB_PASSWORD"' <<'SQL'
SELECT format('CREATE ROLE cfapp LOGIN PASSWORD %L', :'pw')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'cfapp') \gexec
SELECT format('ALTER ROLE cfapp PASSWORD %L', :'pw') \gexec
SQL

# 2) Restaura num banco temporário: se falhar, o banco atual fica intacto
psql_admin -c 'DROP DATABASE IF EXISTS restore_tmp WITH (FORCE)' -c 'CREATE DATABASE restore_tmp'
"${COMPOSE[@]}" exec -T postgres pg_restore -U postgres -d restore_tmp --exit-on-error < "backups/$file"

# 3) Troca os bancos, guardando o anterior com outro nome
old="consulta_facil_db_antes_$(date -u +%Y%m%d%H%M%S)"
"${COMPOSE[@]}" stop api
psql_admin \
  -c "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname IN ('consulta_facil_db', 'restore_tmp') AND pid <> pg_backend_pid()" \
  -c "ALTER DATABASE consulta_facil_db RENAME TO $old" \
  -c "ALTER DATABASE restore_tmp RENAME TO consulta_facil_db"
"${COMPOSE[@]}" start api

echo "Restaurado. Banco anterior preservado como $old."
echo "Depois de conferir, apague: DROP DATABASE $old;"
