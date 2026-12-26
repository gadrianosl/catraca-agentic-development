ALTER TABLE ticket
  ADD COLUMN payment_processed_at TIMESTAMP NULL,
  ADD COLUMN payment_outcome VARCHAR(20) NULL;

ALTER TABLE ticket
  ADD CONSTRAINT chk_ticket_payment_outcome
  CHECK (payment_outcome IS NULL OR payment_outcome IN ('APPROVED','DECLINED'));
