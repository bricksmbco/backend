-- ==============================================================================
-- Flyway Migration V20: Add missing "email" column to user_accounts
--
-- The UserAccount JPA entity maps an "email" field, but V1__init_schema.sql
-- never created it. In dev (ddl-auto: update) Hibernate silently added the
-- column, which masked the mismatch. In prod (ddl-auto: none, Flyway owns the
-- schema) the first INSERT into user_accounts fails with:
--   ERROR: column "email" of relation "user_accounts" does not exist
--
-- IF NOT EXISTS keeps this idempotent for dev databases that already have the
-- column.
-- ==============================================================================

ALTER TABLE user_accounts ADD COLUMN IF NOT EXISTS email VARCHAR(150);
