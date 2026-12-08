-- KhmerCraft PostgreSQL bootstrap (P0-T10).
-- Mounted into docker-entrypoint-initdb.d for an empty volume. On an existing volume, rerun with:
--   docker compose -f deploy/compose/docker-compose.dev.yml exec -T postgres \
--     psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d khmercraft \
--     -f /docker-entrypoint-initdb.d/10-service-schemas.sql
-- Password values come from per-service environment variables; never put them in this file.
\set ON_ERROR_STOP on
\getenv api_gateway_password DB_API_GATEWAY_PASSWORD
\getenv discovery_server_password DB_DISCOVERY_SERVER_PASSWORD
\getenv config_server_password DB_CONFIG_SERVER_PASSWORD
\getenv auth_password DB_AUTH_PASSWORD
\getenv catalog_password DB_CATALOG_PASSWORD
\getenv store_password DB_STORE_PASSWORD
\getenv cart_password DB_CART_PASSWORD
\getenv order_password DB_ORDER_PASSWORD
\getenv payment_password DB_PAYMENT_PASSWORD
\getenv media_password DB_MEDIA_PASSWORD
\getenv review_password DB_REVIEW_PASSWORD
\getenv payout_password DB_PAYOUT_PASSWORD
\getenv promotion_password DB_PROMOTION_PASSWORD
\getenv pos_password DB_POS_PASSWORD
\getenv support_password DB_SUPPORT_PASSWORD
\getenv notification_password DB_NOTIFICATION_PASSWORD
\getenv analytics_password DB_ANALYTICS_PASSWORD
\getenv admin_password DB_ADMIN_PASSWORD
\getenv share_password DB_SHARE_PASSWORD
\getenv reference_service_password DB_REFERENCE_PASSWORD

-- TODO(decision): The spec defines per-service schemas and roles but not their identifiers.
-- Default applied: schema = service name with underscores; role = svc_<schema>. See Q-34.
-- TODO(decision): The spec sets a 20% connection reserve but no per-role cap.
-- Default applied: cap each service login at 4 connections; see Q-35 and docs/ops/database.md.
-- psql output is suppressed while passwords are expanded into CREATE/ALTER ROLE statements.
\o /dev/null
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_api_gateway', :'api_gateway_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_api_gateway') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_api_gateway', :'api_gateway_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_discovery_server', :'discovery_server_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_discovery_server') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_discovery_server', :'discovery_server_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_config_server', :'config_server_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_config_server') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_config_server', :'config_server_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_auth', :'auth_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_auth') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_auth', :'auth_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_catalog', :'catalog_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_catalog') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_catalog', :'catalog_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_store', :'store_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_store') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_store', :'store_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_cart', :'cart_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_cart') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_cart', :'cart_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_order', :'order_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_order') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_order', :'order_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_payment', :'payment_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_payment') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_payment', :'payment_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_media', :'media_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_media') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_media', :'media_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_review', :'review_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_review') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_review', :'review_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_payout', :'payout_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_payout') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_payout', :'payout_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_promotion', :'promotion_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_promotion') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_promotion', :'promotion_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_pos', :'pos_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_pos') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_pos', :'pos_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_support', :'support_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_support') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_support', :'support_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_notification', :'notification_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_notification') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_notification', :'notification_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_analytics', :'analytics_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_analytics') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_analytics', :'analytics_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_admin', :'admin_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_admin') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_admin', :'admin_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_share', :'share_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_share') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_share', :'share_password') \gexec
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_reference_service', :'reference_service_password')
 WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'svc_reference_service') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L CONNECTION LIMIT 4', 'svc_reference_service', :'reference_service_password') \gexec
\o

REVOKE CONNECT, TEMPORARY ON DATABASE khmercraft FROM PUBLIC;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO PUBLIC;

-- D10/P2 uses PostgreSQL full-text plus trigram name matching. UUIDv7 generation is application-side;
-- no UUID extension is required.
CREATE EXTENSION IF NOT EXISTS pg_trgm WITH SCHEMA public;

DO $bootstrap$
DECLARE
    service_row RECORD;
BEGIN
    FOR service_row IN
        SELECT * FROM (VALUES
            ('api_gateway', 'svc_api_gateway'),
            ('discovery_server', 'svc_discovery_server'),
            ('config_server', 'svc_config_server'),
            ('auth', 'svc_auth'),
            ('catalog', 'svc_catalog'),
            ('store', 'svc_store'),
            ('cart', 'svc_cart'),
            ('order', 'svc_order'),
            ('payment', 'svc_payment'),
            ('media', 'svc_media'),
            ('review', 'svc_review'),
            ('payout', 'svc_payout'),
            ('promotion', 'svc_promotion'),
            ('pos', 'svc_pos'),
            ('support', 'svc_support'),
            ('notification', 'svc_notification'),
            ('analytics', 'svc_analytics'),
            ('admin', 'svc_admin'),
            ('share', 'svc_share'),
            ('reference_service', 'svc_reference_service')
        ) AS services(schema_name, role_name)
    LOOP
        EXECUTE format('CREATE SCHEMA IF NOT EXISTS %I AUTHORIZATION %I', service_row.schema_name, service_row.role_name);
        EXECUTE format('ALTER SCHEMA %I OWNER TO %I', service_row.schema_name, service_row.role_name);
        EXECUTE format('GRANT USAGE, CREATE ON SCHEMA %I TO %I', service_row.schema_name, service_row.role_name);
        EXECUTE format('GRANT CONNECT ON DATABASE khmercraft TO %I', service_row.role_name);
        EXECUTE format(
            'ALTER ROLE %I IN DATABASE khmercraft SET search_path TO %I, public',
            service_row.role_name,
            service_row.schema_name);
    END LOOP;
END
$bootstrap$;
