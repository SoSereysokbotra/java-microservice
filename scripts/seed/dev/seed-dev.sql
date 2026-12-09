-- KhmerCraft dev seed skeleton (P0-T16). Spec §22.3.
-- IDEMPOTENT: safe to re-run. Gated by runner scripts (KC_SEED_PROFILE=dev).
-- P0 owns no domain tables; domain inserts are TODOs for the owning phase.
-- This script is safe on a DB where only some service schemas/tables exist.

BEGIN;

-- ---------------------------------------------------------------------------
-- Reference-service demo row (P0 reference harness only). Idempotent by fixed id.
-- Skipped if reference schema/table not present.
-- ---------------------------------------------------------------------------
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.tables
    WHERE table_schema = 'reference_service' AND table_name = 'reference_pings'
  ) THEN
    INSERT INTO reference_service.reference_pings (id, occurred_at)
    VALUES ('00000000-0000-7000-8000-000000000001', NOW())
    ON CONFLICT (id) DO NOTHING;
  END IF;
END $$;

-- ---------------------------------------------------------------------------
-- P1 (auth-service): accounts (BCrypt cost 12)
-- TODO(P1/auth-service): insert admin@khmercraft.dev, seller@khmercraft.dev,
--   seller2@khmercraft.dev, buyer@khmercraft.dev with fixed UUIDv7 ids.
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- P3 (store-service): stores
-- TODO(P3/store-service): Angkor Silk Studio (angkor-silk-studio, PREMIUM,
--   FOREST, Siem Reap, VERIFIED), Kampot Pottery (kampot-pottery, STARTER,
--   CLAY, Kampot, VERIFIED).
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- P2 (catalog-service): categories + products
-- TODO(P2/catalog-service): category tree and 6 products per §22.3 including
--   Kampot Palm Sugar 500g at 4.50 USD (< $5 under-5 collection).
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- P1/P12 (settings): platform settings
-- TODO(P6/settings owner): commissionRate=3, payoutSchedule=WEEKLY,
--   payoutWeekday=5, holdDays=7, minimumPayout=10.
-- ---------------------------------------------------------------------------

-- ---------------------------------------------------------------------------
-- P9 (payout-service): payout accounts
-- TODO(P9/payout-service): Angkor Silk VERIFIED ABA ****1234; Kampot Pottery
--   PENDING_VERIFICATION.
-- ---------------------------------------------------------------------------

-- Orders intentionally empty (§22.3): tests create their own.

COMMIT;
