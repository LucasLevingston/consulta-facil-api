# Produção no Railway

O deploy é feito pela integração GitHub do próprio Railway (branch `master`). O GitHub Actions
(`.github/workflows/ci.yml`) roda testes, cobertura e um **boot-smoke** (sobe a imagem com o perfil
`railway` e só as variáveis obrigatórias).

## O que falta com o plano pago do Railway

- **Recursos do serviço**: aumentar RAM/CPU do serviço da API. A JVM usa `MaxRAMPercentage=75`, então ela acompanha o limite do container.
- **Pool do banco**: `spring.datasource.hikari.maximum-pool-size=5` em `application-railway.properties` foi limitado para o plano gratuito. Depois do upgrade, subir (ex.: 10–20) e conferir o limite de conexões do PostgreSQL.
- **Backups do PostgreSQL**: confirmar no painel do Railway a retenção/backup disponível no seu plano.
- **Domínio próprio**: apontar um domínio para a API e para o frontend; atualizar `APP_URL` e `CORS_ALLOWED_ORIGINS` com os endereços finais.
- **Gate de CI**: se a sua versão do Railway oferecer "Wait for CI" nas configurações de source do serviço, ativar, para o deploy esperar o `ci.yml` (incluindo o boot-smoke).
- **Mercado Pago**: trocar `MERCADOPAGO_ACCESS_TOKEN` de `TEST-...` para o token de produção `APP_USR-...`, e cadastrar no painel do Mercado Pago as URLs de webhook com o mesmo `MERCADOPAGO_WEBHOOK_SECRET`.
- **Twilio**: cadastrar a URL `/v1/webhook/whatsapp` no Twilio com o mesmo `TWILIO_AUTH_TOKEN`.

## Variáveis obrigatórias (sem elas a aplicação não sobe)

`PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER`, `PGPASSWORD` (injetadas pelo plugin PostgreSQL), `FLYWAY_DB_USERNAME`, `FLYWAY_DB_PASSWORD` (usuário DDL), `DB_USERNAME`, `DB_PASSWORD` (usuário `cfapp`, criado pela migração), `JWT_SECRET`, `APP_URL`, `CORS_ALLOWED_ORIGINS`.

`REDIS_URL` é injetada pelo plugin Redis. Sem ela o cache cai para `localhost` e falha em tempo de uso.

## Variáveis opcionais e o que cada uma habilita

| Recurso | Variáveis | Sem elas |
|---|---|---|
| Pagamentos (Mercado Pago) | `MERCADOPAGO_ACCESS_TOKEN` | Cobranças falham com erro do SDK |
| Webhooks do Mercado Pago | `MERCADOPAGO_WEBHOOK_SECRET` | Webhooks são **rejeitados** (intencional) |
| WhatsApp (Twilio) | `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_WHATSAPP_FROM` | Envio desligado; webhook do Twilio rejeitado |
| Upload de arquivos (S3) | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `AWS_S3_BUCKET` | Chamadas ao S3 falham com erro de credenciais |
| E-mails (SES) | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_REGION`, `AWS_SES_FROM_EMAIL` | Envio de e-mail falha com erro de credenciais |
| Liga/desliga S3 e SES | `AWS_ENABLED` (padrão `true`; `false` usa adapters no-op) | — |
| Videochamada (Daily.co) | `DAILYCO_ENABLED=true`, `DAILY_CO_API_KEY` | Sem videochamada (adapter no-op) |
| Login com Google | `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI` | Login com Google indisponível |
| Agendamento por voz (Claude) | `ANTHROPIC_API_KEY` | Recurso desligado |
| Alíquotas fiscais | `TAX_REGIME`, `TAX_SIMPLES_RATE`, `TAX_ISS_RATE`, `TAX_PROCESSING_FEE_*` | Usa os valores padrão do código |

Observação: no Railway o RabbitMQ está desabilitado (sem plugin). Os eventos assíncronos são ignorados
com log de debug, e o tracing OTLP/Grafana está desligado no perfil `railway`.
