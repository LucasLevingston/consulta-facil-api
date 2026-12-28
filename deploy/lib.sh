# Funções comuns de backup.sh e restore.sh (use com "source").

COMPOSE=(docker compose -f docker-compose.prod.yml)
RCLONE_IMAGE="rclone/rclone:1"

# Lê uma variável do .env sem executar o arquivo
env_get() {
  { grep -E "^$1=" .env || true; } | tail -n 1 | cut -d= -f2- | sed -e 's/^"\(.*\)"$/\1/' -e "s/^'\(.*\)'$/\1/"
}

# Executa o rclone com o bucket de backup; uso: r2 <argumentos>, com ./backups montado em /backups
r2() {
  RCLONE_CONFIG_R2_TYPE=s3 \
  RCLONE_CONFIG_R2_PROVIDER=Cloudflare \
  RCLONE_CONFIG_R2_ENDPOINT="$(env_get S3_ENDPOINT)" \
  RCLONE_CONFIG_R2_ACCESS_KEY_ID="$(env_get BACKUP_R2_ACCESS_KEY_ID)" \
  RCLONE_CONFIG_R2_SECRET_ACCESS_KEY="$(env_get BACKUP_R2_SECRET_ACCESS_KEY)" \
  RCLONE_CONFIG_R2_NO_CHECK_BUCKET=true \
  docker run --rm \
    -e RCLONE_CONFIG_R2_TYPE -e RCLONE_CONFIG_R2_PROVIDER -e RCLONE_CONFIG_R2_ENDPOINT \
    -e RCLONE_CONFIG_R2_ACCESS_KEY_ID -e RCLONE_CONFIG_R2_SECRET_ACCESS_KEY \
    -e RCLONE_CONFIG_R2_NO_CHECK_BUCKET \
    -v "$PWD/backups:/backups" "$RCLONE_IMAGE" "$@"
}
