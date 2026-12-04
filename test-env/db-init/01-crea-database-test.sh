#!/bin/sh
# Crea l'utente applicativo e il database di test al primo avvio del volume
# (compose.test.yml, issue #49). L'utente non è superutente: i REVOKE/GRANT
# delle procedure ST2 (TCS §2.6) hanno quindi effetto sulle sue scritture.
set -eu

psql -v ON_ERROR_STOP=1 \
     -v utente="$INEED_TEST_DB_USER" \
     -v database="$INEED_TEST_DB_NAME" \
     -v password="$INEED_TEST_DB_PASSWORD" \
     --username "$POSTGRES_USER" --dbname postgres <<'EOSQL'
CREATE ROLE :"utente" LOGIN PASSWORD :'password';
CREATE DATABASE :"database" OWNER :"utente";
EOSQL
