ALTER TABLE sas_case
  ADD COLUMN last_refreshed_at TIMESTAMP WITH TIME ZONE;

UPDATE sas_case c
SET last_refreshed_at = now()
WHERE c.tier_score IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sas_case_refresh_request r WHERE r.case_id = c.id);
