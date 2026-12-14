-- A token revoked by rotation (replaced by a new one) gets a 30 s grace window for concurrent
-- refreshes from two tabs. A token revoked by logout or by reuse detection must never be accepted
-- again: the flag tells the two cases apart.
ALTER TABLE refresh_tokens ADD COLUMN rotated BOOLEAN NOT NULL DEFAULT FALSE;
