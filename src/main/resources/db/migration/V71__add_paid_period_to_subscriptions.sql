-- Value paid for the current period, used as credit when the subscriber changes plan.
ALTER TABLE subscriptions ADD COLUMN paid_value DECIMAL(19, 8);
ALTER TABLE subscriptions ADD COLUMN paid_from TIMESTAMP;
ALTER TABLE subscriptions ADD COLUMN paid_until TIMESTAMP;
ALTER TABLE subscriptions ADD COLUMN pending_credit_at TIMESTAMP;
ALTER TABLE subscriptions ADD COLUMN pending_first_charge_at TIMESTAMP;

-- Subscribers whose current period was paid by a recorded charge keep that value as credit.
-- Trials and periods still waiting for the first charge have no matching charge.
UPDATE subscriptions
SET paid_value = (SELECT MAX(p.gross_amount) FROM subscription_payments p
                  WHERE p.subscription_id = subscriptions.id AND p.mp_payment_id = subscriptions.mp_payment_id),
    paid_until = expires_at,
    paid_from = CASE (SELECT pl.billing_period FROM plans pl WHERE pl.slug = subscriptions.plan_id)
                    WHEN 'ANNUAL' THEN expires_at - INTERVAL '1' YEAR
                    WHEN 'SEMIANNUAL' THEN expires_at - INTERVAL '6' MONTH
                    ELSE expires_at - INTERVAL '30' DAY
                END
WHERE status = 'ACTIVE'
  AND expires_at IS NOT NULL
  AND EXISTS (SELECT 1 FROM subscription_payments p
              WHERE p.subscription_id = subscriptions.id AND p.mp_payment_id = subscriptions.mp_payment_id);
