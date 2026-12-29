-- The pricing page shows these lists: keep only what the product delivers.
UPDATE plans SET features = REPLACE(features, 'App mobile,', '');
UPDATE plans SET features = REPLACE(features, 'API de integração,', '');
UPDATE plans SET features = REPLACE(features, 'Gerente de conta dedicado,', '');
