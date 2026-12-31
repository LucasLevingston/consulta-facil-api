-- Own claim for the WhatsApp reminder, apart from reminder_sent_at (e-mail). Before, WhatsApp waited for the
-- e-mail to be delivered, so with no e-mail provider configured it never went out.
ALTER TABLE appointments ADD COLUMN whatsapp_reminder_sent_at TIMESTAMP;
-- A reminder claimed before this column existed went out on WhatsApp as well (the e-mail had to be delivered
-- first), so it is marked as claimed here: no WhatsApp is sent again for it. Claims given back are NULL already.
UPDATE appointments SET whatsapp_reminder_sent_at = reminder_sent_at WHERE reminder_sent_at IS NOT NULL;
