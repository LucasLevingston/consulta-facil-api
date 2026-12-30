-- NEW_MESSAGE notifications point at their conversation so reading it can clear them.
ALTER TABLE notifications ADD COLUMN conversation_id VARCHAR(36);
ALTER TABLE notifications ADD CONSTRAINT fk_notification_conversation
    FOREIGN KEY (conversation_id) REFERENCES conversations(id) ON DELETE CASCADE;
CREATE INDEX idx_notification_conversation ON notifications(conversation_id);
