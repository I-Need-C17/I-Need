#!/usr/bin/env bash
# =============================================================================
# I-Need - Popolamento e ripristino dei dataset (issue #40)
#
# Esegue gli script SQL versionati con psql, in un'unica transazione:
#   - dataset dimostrativo: backend/src/main/resources/dataset/demo/
#   - dataset di test:      backend/src/test/resources/dataset/test/
#
# Uso (dalla root della repository):
#   backend/scripts/carica-dataset.sh demo
#   backend/scripts/carica-dataset.sh test <TC_GR_1|TC_GA_1|TC_GM_1|TC_GM_2|TC_GC_1>
#   backend/scripts/carica-dataset.sh setup <IP2|IP3|HI3>
#   backend/scripts/carica-dataset.sh crea-db-test
#
# Destinazione (variabile INEED_DB_MODE):
#   compose (predefinita): psql dentro il container "db" di Docker Compose,
#                          con l'utente amministratore POSTGRES_USER;
#   locale:                psql dell'host, con le variabili standard PGHOST,
#                          PGPORT, PGUSER e PGPASSWORD.
#
# Database:
#   DB_DEMO     database del dataset dimostrativo (predefinito: POSTGRES_DB o "ineed");
#   DB_TEST     database di test separato (predefinito: "ineed_test", TCS §2.3);
#   DB_TEST_USER utente applicativo del database di test (predefinito: "ineed_test").
#
# Lo schema deve esistere: è generato da Hibernate all'avvio del backend con
# JPA_DDL_AUTO=update (README, «Inizializzazione dello schema PostgreSQL»).
# =============================================================================
set -euo pipefail

RADICE="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DIR_DEMO="$RADICE/backend/src/main/resources/dataset/demo"
DIR_TEST="$RADICE/backend/src/test/resources/dataset/test"

# Valori di POSTGRES_* dal file .env della root, se presente (come Docker Compose).
if [[ -f "$RADICE/.env" ]]; then
    set -a
    # shellcheck disable=SC1091
    . "$RADICE/.env"
    set +a
fi

INEED_DB_MODE="${INEED_DB_MODE:-compose}"
POSTGRES_USER="${POSTGRES_USER:-ineed_user}"
DB_DEMO="${DB_DEMO:-${POSTGRES_DB:-ineed}}"
DB_TEST="${DB_TEST:-ineed_test}"
DB_TEST_USER="${DB_TEST_USER:-ineed_test}"

errore() {
    echo "Errore: $*" >&2
    exit 1
}

uso() {
    sed -n '9,13p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
    exit 2
}

# psql sul database indicato; il resto degli argomenti passa a psql.
esegui_psql() {
    local database="$1"
    shift
    if [[ "$INEED_DB_MODE" == "compose" ]]; then
        (cd "$RADICE" && docker compose exec -T -e PGCLIENTENCODING=UTF8 db \
            psql -X -q -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$database" "$@")
    elif [[ "$INEED_DB_MODE" == "locale" ]]; then
        PGCLIENTENCODING=UTF8 psql -X -q -v ON_ERROR_STOP=1 -d "$database" "$@"
    else
        errore "INEED_DB_MODE deve essere 'compose' o 'locale' (valore: $INEED_DB_MODE)."
    fi
}

# Concatena gli script e li esegue in un'unica transazione (-1): o tutto o niente.
carica() {
    local database="$1"
    shift
    local script
    for script in "$@"; do
        [[ -f "$script" ]] || errore "script non trovato: $script"
    done
    verifica_schema "$database"
    cat "$@" | esegui_psql "$database" -1 -f -
}

verifica_schema() {
    local presente
    presente="$(esegui_psql "$1" -At -c "select to_regclass('public.utente_registrato') is not null")"
    [[ "$presente" == "t" ]] || errore "nel database '$1' manca lo schema. Avviare una volta il backend \
su questo database con JPA_DDL_AUTO=update, poi ripetere il caricamento."
}

[[ $# -ge 1 ]] || uso
comando="$1"

case "$comando" in
    demo)
        [[ "$DB_DEMO" != "$DB_TEST" ]] || errore "il dataset dimostrativo non va caricato sul database di test ($DB_TEST)."
        carica "$DB_DEMO" "$DIR_DEMO/00_reset.sql" "$DIR_DEMO/01_dataset_dimostrativo.sql"
        echo "Dataset dimostrativo caricato nel database '$DB_DEMO' (password degli account: Demo.Ineed2027)."
        ;;
    test)
        [[ $# -eq 2 ]] || uso
        suite="$2"
        [[ "$suite" =~ ^TC_(GR_1|GA_1|GM_1|GM_2|GC_1)$ ]] || errore "suite non valida: $suite"
        [[ "$DB_TEST" != "$DB_DEMO" ]] || errore "il database di test deve essere separato da quello di sviluppo ($DB_DEMO)."
        carica "$DB_TEST" "$DIR_TEST/00_reset.sql" "$DIR_TEST/01_dataset_comune.sql" "$DIR_TEST/suite/$suite.sql"
        echo "Dataset della suite $suite caricato nel database '$DB_TEST' (password degli account: Test.Ineed2027)."
        ;;
    setup)
        [[ $# -eq 2 ]] || uso
        setup="$2"
        [[ "$setup" =~ ^(IP2|IP3|HI3)$ ]] || errore "script di setup non valido: $setup"
        [[ "$DB_TEST" != "$DB_DEMO" ]] || errore "il database di test deve essere separato da quello di sviluppo ($DB_DEMO)."
        carica "$DB_TEST" "$DIR_TEST/setup/setup_$setup.sql"
        echo "Script setup_$setup.sql applicato al database '$DB_TEST'."
        ;;
    crea-db-test)
        [[ "$DB_TEST" != "$DB_DEMO" ]] || errore "il database di test deve essere separato da quello di sviluppo ($DB_DEMO)."
        [[ "$DB_TEST" =~ ^[a-z_][a-z0-9_]*$ && "$DB_TEST_USER" =~ ^[a-z_][a-z0-9_]*$ ]] \
            || errore "DB_TEST e DB_TEST_USER ammettono solo lettere minuscole, cifre e underscore."
        [[ -n "${INEED_TEST_DB_PASSWORD:-}" ]] || errore "impostare INEED_TEST_DB_PASSWORD (password locale dell'utente $DB_TEST_USER)."
        [[ "$INEED_TEST_DB_PASSWORD" != *"'"* ]] || errore "INEED_TEST_DB_PASSWORD non può contenere apici."
        if [[ "$(esegui_psql postgres -At -c "select 1 from pg_roles where rolname = '$DB_TEST_USER'")" != "1" ]]; then
            esegui_psql postgres -c "create role $DB_TEST_USER login password '$INEED_TEST_DB_PASSWORD'"
        fi
        if [[ "$(esegui_psql postgres -At -c "select 1 from pg_database where datname = '$DB_TEST'")" != "1" ]]; then
            esegui_psql postgres -c "create database $DB_TEST owner $DB_TEST_USER"
        fi
        echo "Database di test '$DB_TEST' (utente '$DB_TEST_USER') pronto. Avviare il backend su di esso con"
        echo "JPA_DDL_AUTO=update per creare lo schema, poi: backend/scripts/carica-dataset.sh test <SUITE>."
        ;;
    *)
        uso
        ;;
esac
