#!/usr/bin/env python3
"""Teste manual no sandbox do Mercado Pago: uma data de início futura adia a 1ª cobrança?

Modos (MP_MODE): criar | conferir | cancelar. Usa só MERCADOPAGO_TEST_ACCESS_TOKEN.
"""
import datetime as dt
import json
import os
import sys
import urllib.error
import urllib.request

BASE = os.environ.get("MP_API_BASE", "https://api.mercadopago.com").rstrip("/")
BRT = dt.timezone(dt.timedelta(hours=-3))


def fail(msg):
    print(f"ERRO: {msg}")
    sys.exit(1)


def call(method, path, token, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(
        BASE + path, data=data, method=method,
        headers={"Authorization": f"Bearer {token}", "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            return json.loads(resp.read() or b"{}")
    except urllib.error.HTTPError as err:
        try:
            info = json.loads(err.read() or b"{}")
            detail = info.get("message") or info.get("error") or ""
        except ValueError:
            detail = ""
        fail(f"{method} {path} respondeu HTTP {err.code} {detail}".strip())


def parse_date(value):
    return dt.datetime.fromisoformat(value.replace("Z", "+00:00"))


def modo_criar(token, env):
    payer = env.get("MP_PAYER_EMAIL", "").strip()
    if not payer:
        fail("informe payer_email (comprador de teste) para o modo criar")
    try:
        dias = int(env.get("MP_DIAS") or 20)
    except ValueError:
        fail("dias precisa ser um número inteiro")
    if not 1 <= dias <= 365:
        fail("dias precisa estar entre 1 e 365")
    start = (dt.datetime.now(BRT) + dt.timedelta(days=dias)).isoformat(timespec="milliseconds")
    body = {
        "reason": "Teste de data de início (sandbox)",
        "payer_email": payer,
        "back_url": env.get("MP_BACK_URL") or "https://www.mercadopago.com.br",
        "external_reference": "sandbox-inicio-" + dt.datetime.now(BRT).strftime("%Y%m%d%H%M%S"),
        "status": "pending",
        "auto_recurring": {
            "frequency": 1,
            "frequency_type": "months",
            "start_date": start,
            "transaction_amount": 10.0,
            "currency_id": "BRL",
        },
    }
    p = call("POST", "/preapproval", token, body)
    auto = p.get("auto_recurring") or {}
    print(f"id: {p.get('id')}")
    print(f"status: {p.get('status')}")
    print(f"start_date: {auto.get('start_date')}")
    print(f"next_payment_date: {p.get('next_payment_date')}")
    print(f"init_point: {p.get('init_point')}")


def modo_conferir(token, env):
    pid = env.get("MP_ID", "").strip()
    if not pid:
        fail("informe o id da assinatura para o modo conferir")
    p = call("GET", f"/preapproval/{pid}", token)
    start = (p.get("auto_recurring") or {}).get("start_date")
    if not start:
        fail("a assinatura não tem start_date")
    print(f"status: {p.get('status')}")
    print(f"start_date: {start}")
    print(f"next_payment_date: {p.get('next_payment_date')}")
    if p.get("status") == "pending":
        fail("INCONCLUSIVO: assinatura ainda pendente; autorize no init_point com o comprador de teste "
             "e rode conferir de novo")
    if p.get("status") != "authorized":
        fail(f"INCONCLUSIVO: assinatura com status {p.get('status')}; crie outra e autorize antes de conferir")
    if parse_date(start) <= dt.datetime.now(BRT):
        fail("INCONCLUSIVO: a data de início já passou; crie outra assinatura")

    res = call("GET", f"/authorized_payments/search?preapproval_id={pid}", token)
    items = res if isinstance(res, list) else (res.get("results") or res.get("elements") or [])
    antes = []
    for c in items:
        quando = c.get("debit_date") or c.get("date_created")
        print(f"cobranca: data={quando} status={c.get('status')}")
        if quando and parse_date(quando) < parse_date(start):
            antes.append(c)
    if not items:
        print("cobranças: nenhuma")
    print("PASSOU: nenhuma cobrança antes da data de início." if not antes
          else "FALHOU: há cobrança antes da data de início.")
    if antes:
        sys.exit(1)


def modo_cancelar(token, env):
    pid = env.get("MP_ID", "").strip()
    if not pid:
        fail("informe o id da assinatura para o modo cancelar")
    p = call("PUT", f"/preapproval/{pid}", token, {"status": "cancelled"})
    print(f"id: {p.get('id', pid)}")
    print(f"status: {p.get('status')}")


MODOS = {"criar": modo_criar, "conferir": modo_conferir, "cancelar": modo_cancelar}


def main():
    token = os.environ.get("MERCADOPAGO_TEST_ACCESS_TOKEN", "").strip()
    if not token:
        fail("secret MERCADOPAGO_TEST_ACCESS_TOKEN vazio: cadastre o token de TESTE do sandbox "
             "(nunca o de produção) em Settings > Secrets > Actions")
    modo = os.environ.get("MP_MODE", "criar")
    if modo not in MODOS:
        fail(f"modo inválido: {modo} (use criar, conferir ou cancelar)")
    MODOS[modo](token, os.environ)


if __name__ == "__main__":
    main()
