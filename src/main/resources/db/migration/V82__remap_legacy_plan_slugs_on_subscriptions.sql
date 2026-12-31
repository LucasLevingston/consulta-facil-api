-- V37 cadastrou planos que a V40 apagou (DELETE FROM plans). Assinaturas gravadas com esses
-- slugs ou ids não achavam o plano e o limite de consultas caía no do plano FREE.
-- Mapeamento pelo tier, que existe nos dois conjuntos de seeds:
--   BASIC  -> starter  (mesmo preço mensal, 79,90)
--   PRO    -> pro      (mesmo preço mensal, 149,90)
--   CLINIC -> clinic   (único plano CLINIC da V40; o preço mensal mudou de 700,00 para 399,90)
-- ENTERPRISE não tem equivalente na V40: essas linhas não são alteradas.
-- Só os slugs/ids da V37 são tocados; executar de novo não altera nada.

UPDATE subscriptions SET plan_id = 'starter'
 WHERE plan_id IN ('basic-monthly', 'basic-semiannual', 'basic-annual',
                   'plan-basic-m', 'plan-basic-s', 'plan-basic-a');
UPDATE subscriptions SET plan_id = 'pro'
 WHERE plan_id IN ('monthly', 'pro-semiannual', 'yearly',
                   'plan-pro-m', 'plan-pro-s', 'plan-pro-a');
UPDATE subscriptions SET plan_id = 'clinic'
 WHERE plan_id IN ('clinic-monthly', 'clinic-semiannual', 'clinic-yearly',
                   'plan-clinic-m', 'plan-clinic-s', 'plan-clinic-a');

UPDATE subscriptions SET pending_plan_id = 'starter'
 WHERE pending_plan_id IN ('basic-monthly', 'basic-semiannual', 'basic-annual',
                           'plan-basic-m', 'plan-basic-s', 'plan-basic-a');
UPDATE subscriptions SET pending_plan_id = 'pro'
 WHERE pending_plan_id IN ('monthly', 'pro-semiannual', 'yearly',
                           'plan-pro-m', 'plan-pro-s', 'plan-pro-a');
UPDATE subscriptions SET pending_plan_id = 'clinic'
 WHERE pending_plan_id IN ('clinic-monthly', 'clinic-semiannual', 'clinic-yearly',
                           'plan-clinic-m', 'plan-clinic-s', 'plan-clinic-a');
