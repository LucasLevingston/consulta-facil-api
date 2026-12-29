# Deploy em uma VPS (Ubuntu, 4 GB)

Um `docker compose` sobe Caddy (HTTPS), API, site, Postgres e Redis. Arquivos vão para o Cloudflare R2 e e-mails saem por SMTP.

## 1. Antes de começar

- **DNS:** registro `A` do seu domínio para o IP da VPS. O site fica em `https://DOMINIO` e a API em `https://DOMINIO/v1`.
- **DNS na Cloudflare:** deixe o registro como **DNS only** (nuvem cinza). Com o proxy ligado, o limite de tentativas de login passa a contar o IP da Cloudflare, e não o de cada pessoa.
- **R2:** crie 3 buckets: privado (arquivos clínicos), público (avatares) e backup. Ative acesso público **somente** no de avatares (domínio próprio em *Settings > Custom Domains*). Crie um token para os dois primeiros e outro só para o de backup.
- **E-mail:** conta no Resend ou Brevo com o domínio do remetente verificado.
- **Obrigatórios:** domínio, senhas, R2 e SMTP. Se faltar um deles, o `docker compose` para na hora e diz qual é.
- **Mercado Pago (opcional):** se preencher `MERCADOPAGO_ACCESS_TOKEN`, preencha também `MERCADOPAGO_WEBHOOK_SECRET`. No painel do Mercado Pago, em *Suas integrações > Webhooks*, cadastre `https://DOMINIO/v1/subscriptions/webhook` (assinaturas dos planos), marque os eventos de pagamentos e de planos e assinaturas e copie a assinatura secreta. Os pagamentos de consultas só ficam ligados com `ONLINE_PAYMENTS_ENABLED=true` (padrão `false`); sem isso, o token não basta.

## 2. Preparar a VPS

No seu computador, abra o terminal e entre na VPS (o IP e a senha estão no e-mail ou painel do provedor): `ssh root@IP_DA_VPS` (ou o usuário que o provedor informar). Os comandos abaixo são digitados nela, um bloco de cada vez.

```bash
# Docker: comandos oficiais (https://docs.docker.com/engine/install/ubuntu/)
sudo apt update
sudo apt install -y ca-certificates curl git nano
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
sudo tee /etc/apt/sources.list.d/docker.sources <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}")
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
# Usar o Docker sem sudo (necessário nos próximos passos e no backup)
sudo usermod -aG docker $USER
```

Saia (`exit`) e entre de novo com o `ssh`. Confira: `docker ps` deve responder sem erro.

```bash
# Swap de 2 GB (o build do site e da API precisa de folga).
# Se disser que /swapfile já existe ou está em uso, pule este bloco.
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

```bash
# Firewall
sudo ufw allow OpenSSH && sudo ufw allow 80 && sudo ufw allow 443 && sudo ufw enable
```

## 3. Clonar (um repositório ao lado do outro)

```bash
git clone https://github.com/LucasLevingston/consulta-facil-api.git
git clone https://github.com/LucasLevingston/consulta-facil.git
cd consulta-facil-api/deploy
cp .env.example .env && chmod 600 .env
# Gere 3 senhas e copie uma para cada: POSTGRES_PASSWORD, DB_PASSWORD, JWT_SECRET
openssl rand -hex 32; openssl rand -hex 32; openssl rand -hex 32
nano .env   # preencha; salve com Ctrl+O e Enter, saia com Ctrl+X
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

Os builds levam vários minutos e a API demora um pouco a ficar `healthy`. O `curl` deve responder `"status":"UP"`; depois abra `https://SEU_DOMINIO` no navegador.

Logs: `docker compose -f docker-compose.prod.yml logs -f api`

## 5. Atualizar

```bash
./backup.sh
git -C .. pull && git -C ../../consulta-facil pull
docker compose -f docker-compose.prod.yml build api
docker compose -f docker-compose.prod.yml build web
docker compose -f docker-compose.prod.yml up -d
# Aplica mudanças no Caddyfile (o up -d sozinho não percebe)
docker compose -f docker-compose.prod.yml up -d --force-recreate caddy
```

Mudou o `DOMAIN`, `DAILYCO_ENABLED`, `ONLINE_PAYMENTS_ENABLED` ou algum dado legal (`LEGAL_ENTITY_NAME`, `COMPANY_CNPJ`, `LEGAL_FORUM`, `CONTACT_EMAIL` etc.)? Refaça o build do `web` (esses valores ficam gravados no build).

## 6. Backup diário

```bash
./backup.sh   # teste uma vez: deve terminar com "Backup OK"
crontab -e    # e adicione a linha abaixo (sem o "# " do começo)
# 30 3 * * * $HOME/consulta-facil-api/deploy/backup.sh >> $HOME/backup.log 2>&1
```

**Alerta de falha:** o cron não avisa ninguém. Crie um monitor diário (ex.: healthchecks.io) e coloque a URL em `BACKUP_PING_URL`.

No R2, crie uma regra de ciclo de vida no bucket de backup (ex.: apagar após 30 dias).

**Restaurar:** `./restore.sh saude-facil-AAAAMMDDTHHMMSSZ.dump` (teste isso antes de precisar).

O banco anterior fica guardado com outro nome. Depois de conferir o site, apague-o usando o nome que o script mostrou:

```bash
docker compose -f docker-compose.prod.yml exec postgres psql -U postgres -c 'DROP DATABASE nome_mostrado'
```

**Perdeu a VPS?** Numa nova, faça os passos 2 a 4 com o mesmo `.env` (aponte o DNS para o novo IP) e rode `./restore.sh` com o nome do arquivo que está no bucket de backup, pasta `postgres/`.

Guarde uma cópia do `.env` fora da VPS: sem ele não há como recriar o ambiente.

## Observações

- Não troque `POSTGRES_PASSWORD` só no `.env`: ela é definida na criação do banco. Para trocar senhas, altere também no Postgres (`ALTER ROLE ... PASSWORD`).
- A API usa o perfil `railway` (mesmas regras de produção; o nome é histórico).

## Teste no sandbox: a data de início adia a primeira cobrança?

Workflow manual `Mercado Pago sandbox (manual)` (aba *Actions*). Usa o secret `MERCADOPAGO_TEST_ACCESS_TOKEN` (token de **teste**; nunca o de produção).

1. Rode com `modo = criar`, `payer_email` = e-mail de um comprador de teste e `dias` = 20. Anote o `id` e abra o `init_point`, logue com o comprador de teste e autorize.
2. Depois de autorizar, rode com `modo = conferir` e o `id`. Veja se aparece `PASSOU` ou `FALHOU`.
3. Ao terminar, rode com `modo = cancelar` e o mesmo `id`.
