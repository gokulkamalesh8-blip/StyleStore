ALTER TABLE checkout_idempotency_keys
    ADD COLUMN encrypted_guest_token VARCHAR(512) NULL;
