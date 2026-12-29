-- Textos dos planos anunciam recursos que o código não entrega:
--  * "Suporte prioritário": não há fluxo de atendimento prioritário no código.
--  * "Relatórios básicos" / "Relatórios avançados": os relatórios existentes são só do admin (/admin/analytics, /admin/reports).
--  * "Confirmação automática": a confirmação é manual (ConfirmAppointmentService).
-- Só o texto muda: os registros de planos e plan_features permanecem.
UPDATE plans SET features = REPLACE(features, 'Suporte prioritário,', '') WHERE features LIKE '%Suporte prioritário,%';
UPDATE plans SET features = REPLACE(features, 'Relatórios avançados,', '') WHERE features LIKE '%Relatórios avançados,%';
UPDATE plans SET features = REPLACE(features, 'Relatórios básicos,', '') WHERE features LIKE '%Relatórios básicos,%';
UPDATE plans SET features = REPLACE(features, 'Confirmação automática,', '') WHERE features LIKE '%Confirmação automática,%';
UPDATE plans SET description = REPLACE(description, 'telemedicina, IA e suporte prioritário.', 'telemedicina e IA.') WHERE description LIKE '%suporte prioritário%';
