ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS pending_plan_id VARCHAR(255);
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS pending_preapproval_id VARCHAR(255);
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS pending_coupon_id VARCHAR(255);
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS pending_discount DECIMAL(10, 2);
ALTER TABLE subscriptions ADD COLUMN IF NOT EXISTS pending_referral_slug VARCHAR(20);
CREATE UNIQUE INDEX IF NOT EXISTS idx_subscriptions_pending_preapproval ON subscriptions(pending_preapproval_id);
