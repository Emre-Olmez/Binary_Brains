#!/bin/sh
# Executed by the official image on the initial empty cluster only.
(
    set -eu
    export APP_PASSWORD="$(cat /run/app-secret/password)"
    psql -X --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" -v ON_ERROR_STOP=1 <<'SQL'
\getenv app_password APP_PASSWORD
CREATE ROLE bb_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';
REVOKE ALL ON DATABASE binary_brains FROM PUBLIC;
GRANT CONNECT ON DATABASE binary_brains TO bb_app;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO bb_app;
SQL
)
