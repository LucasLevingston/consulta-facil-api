# Deploy em uma VPS (Ubuntu, 4 GB)

Um `docker compose` sobe Caddy (HTTPS), API, site, Postgres e Redis. Arquivos vão para o Cloudflare R2 e e-mails saem por SMTP.

## 1. Antes de começar

- **DNS:** registro `A` do seu domínio para o IP da VPS. O site fica em `https://DOMINIO` e a API em `https://DOMINIO/v1`.
- **R2:** crie 3 buckets: privado (arquivos clínicos), público (avatares) e backup. Ative acesso público **somente** no de avatares (domínio próprio em *Settings > Custom Domains*). Crie um token para os dois primeiros e outro só para o de backup.
- **E-mail:** conta no Resend ou Brevo com o domínio do remetente verificado.

## 2. Preparar a VPS

```bash
# Docker: siga https://docs.docker.com/engine/install/ubuntu/
# Swap de 2 GB (o build do site e da API precisa de folga)
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
# Firewall
sudo ufw allow OpenSSH && sudo ufw allow 80 && sudo ufw allow 443 && sudo ufw enable
```

## 3. Clonar (um repositório ao lado do outro)

```bash
git clone https://github.com/LucasLevingston/consulta-facil-api.git
git clone https://github.com/LucasLevingston/consulta-facil.git
cd consulta-facil-api/deploy
cp .env.example .env && chmod 600 .env
nano .env   # preencha; senhas com: openssl rand -hex 32
```

## 4. Subir

```bash
# Um build de cada vez, para não faltar memória
docker compose -f docker-compose.prod.yml build api
docker compose -f docker-compose.prod.yml build web
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml ps
curl https://SEU_DOMINIO/v1/actuator/health
```

Logs: `docker compose -f docker-compose.prod.yml logs -f api`

## 5. Atualizar

```bash
./backup.sh
git -C .. pull && git -C ../../consulta-facil pull
docker compose -f docker-compose.prod.yml build api
docker compose -f docker-compose.prod.yml build web
docker compose -f docker-compose.prod.yml up -d
```

Mudou o `DOMAIN` ou `DAILYCO_ENABLED`? Refaça o build do `web` (esses valores ficam gravados no build).

## 6. Backup diário

```bash
./backup.sh   # teste uma vez
crontab -e    # e adicione (ajuste o caminho):
# 30 3 * * * /home/SEU_USUARIO/consulta-facil-api/deploy/backup.sh >> /home/SEU_USUARIO/backup.log 2>&1
```

O usuário do cron precisa rodar o Docker sem `sudo` (`sudo usermod -aG docker $USER` e entre de novo).

**Alerta de falha:** o cron não avisa ninguém. Crie um monitor diário (ex.: healthchecks.io) e coloque a URL em `BACKUP_PING_URL`.

No R2, crie uma regra de ciclo de vida no bucket de backup (ex.: apagar após 30 dias).

**Restaurar:** `./restore.sh saude-facil-AAAAMMDDTHHMMSSZ.dump` (teste isso antes de precisar).

Guarde uma cópia do `.env` fora da VPS: sem ele não há como recriar o ambiente.

## Observações

- Não troque `POSTGRES_PASSWORD` só no `.env`: ela é definida na criação do banco. Para trocar senhas, altere também no Postgres (`ALTER ROLE ... PASSWORD`).
- A API usa o perfil `railway` (mesmas regras de produção; o nome é histórico).
