#!/usr/bin/env bash
# =============================================================================
# I-Need - Popolamento e ripristino dei dataset (issue #40)
#
# Esegue gli script SQL versionati con psql, in un'unica transazione:
#   - dataset dimostrativo: backend/src/main/resources/dataset/demo/
#   - dataset di test:      backend/src/test/resources/dataset/test/
#
# Uso (dalla root della repository):
#   backend/scripts/carica-dataset.sh demo [--conferma]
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
#   DB_DEMO      database del dataset dimostrativo (predefinito: POSTGRES_DB o "ineed");
#   DB_TEST      database di test separato (predefinito: "ineed_test", TCS §2.3);
#   DB_TEST_USER utente applicativo del database di test (predefinito: "ineed_test").
#
# Protezione dei dati:
#   - test, setup e crea-db-test agiscono solo su un database di test: il nome
#     deve contenere il segmento "test" separato da "_" o "-" (es. ineed_test)
#     oppure comparire in INEED_DATASET_DB_AMMESSI (nomi separati da virgola);
#     sono rifiutati anche se il database contiene account dimostrativi;
#   - demo rifiuta i database di test e, se il database contiene dati diversi
#     dal dataset dimostrativo (dati di sviluppo), li cancella solo con --conferma.
#
# Il file .env della root è letto come semplice elenco KEY=VALORE, senza
# eseguirlo: si usano solo POSTGRES_USER e POSTGRES_DB, e le variabili già
# presenti nell'ambiente hanno la precedenza, come in Docker Compose.
#
# Lo schema deve esistere: è generato da Hibernate all'avvio del backend con
# JPA_DDL_AUTO=update (README, «Inizializzazione dello schema PostgreSQL»).
# =============================================================================
set -euo pipefail

RADICE="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DIR_DEMO="$RADICE/backend/src/main/resources/dataset/demo"
DIR_TEST="$RADICE/backend/src/test/resources/dataset/test"

errore() {
    echo "Errore: $*" >&2
    exit 1
}

uso() {
    cat >&2 <<'USO'
Uso (dalla root della repository):
  backend/scripts/carica-dataset.sh demo [--conferma]
  backend/scripts/carica-dataset.sh test <TC_GR_1|TC_GA_1|TC_GM_1|TC_GM_2|TC_GC_1>
  backend/scripts/carica-dataset.sh setup <IP2|IP3|HI3>
  backend/scripts/carica-dataset.sh crea-db-test
USO
    exit 2
}

# Legge dal file .env solo le chiavi indicate, come testo: nessuna espansione,
# sostituzione di comandi o esecuzione. Righe vuote e commenti sono ignorati;
# sono ammessi il prefisso "export", i valori tra apici singoli o doppi e i
# commenti in coda ai valori senza apici. Una variabile già definita
# nell'ambiente non viene sovrascritta.
leggi_env() {
    local file="$1"
    shift
    local riga chiave valore ammessa
    [[ -f "$file" ]] || return 0
    while IFS= read -r riga || [[ -n "$riga" ]]; do
        riga="${riga%$'\r'}"
        [[ "$riga" =~ ^[[:space:]]*(#|$) ]] && continue
        if [[ ! "$riga" =~ ^[[:space:]]*(export[[:space:]]+)?([A-Za-z_][A-Za-z0-9_]*)[[:space:]]*=(.*)$ ]]; then
            continue
        fi
        chiave="${BASH_REMATCH[2]}"
        valore="${BASH_REMATCH[3]}"
        for ammessa in "$@"; do
            [[ "$chiave" == "$ammessa" ]] || continue
            [[ -z "${!chiave+x}" ]] || continue
            valore="${valore#"${valore%%[![:space:]]*}"}"
            if [[ "$valore" =~ ^\"(.*)\"[[:space:]]*(#.*)?$ ]] || [[ "$valore" =~ ^\'(.*)\'[[:space:]]*(#.*)?$ ]]; then
                valore="${BASH_REMATCH[1]}"
            else
                valore="${valore%%[[:space:]]#*}"
                valore="${valore%"${valore##*[![:space:]]}"}"
            fi
            printf -v "$chiave" '%s' "$valore"
        done
    done < "$file"
}

leggi_env "$RADICE/.env" POSTGRES_USER POSTGRES_DB

INEED_DB_MODE="${INEED_DB_MODE:-compose}"
POSTGRES_USER="${POSTGRES_USER:-ineed_user}"
DB_DEMO="${DB_DEMO:-${POSTGRES_DB:-ineed}}"
DB_TEST="${DB_TEST:-ineed_test}"
DB_TEST_USER="${DB_TEST_USER:-ineed_test}"

# Stessa regola di CaricatoreDataset: segmento "test" nel nome oppure nome elencato.
database_di_test() {
    local nome="${1,,}" ammesso
    [[ "$nome" =~ ^(.*[_-])?test([_-].*)?$ ]] && return 0
    IFS=',' read -r -a ammessi <<< "${INEED_DATASET_DB_AMMESSI:-}"
    for ammesso in "${ammessi[@]}"; do
        ammesso="${ammesso//[[:space:]]/}"
        [[ -n "$ammesso" && "$1" == "$ammesso" ]] && return 0
    done
    return 1
}

richiedi_database_di_test() {
    database_di_test "$1" || errore "il database '$1' non è un database di test: il nome deve contenere \
il segmento 'test' (es. ineed_test) oppure comparire in INEED_DATASET_DB_AMMESSI."
    [[ "$1" != "$DB_DEMO" ]] || errore "il database di test deve essere separato da quello di sviluppo ($DB_DEMO)."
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

verifica_schema() {
    local presente
    presente="$(esegui_psql "$1" -At -c "select to_regclass('public.utente_registrato') is not null")"
    [[ "$presente" == "t" ]] || errore "nel database '$1' manca lo schema. Avviare una volta il backend \
su questo database con JPA_DDL_AUTO=update, poi ripetere il caricamento."
}

conta_utenti() {
    esegui_psql "$1" -At -c "select count(*) from utente_registrato where $2"
}

# Concatena gli script e li esegue in un'unica transazione (-1): o tutto o niente.
carica() {
    local database="$1"
    shift
    local script
    for script in "$@"; do
        [[ -f "$script" ]] || errore "script non trovato: $script"
    done
    cat "$@" | esegui_psql "$database" -1 -f -
}

[[ $# -ge 1 ]] || uso
comando="$1"

case "$comando" in
    demo)
        conferma="no"
        if [[ $# -eq 2 && "$2" == "--conferma" ]]; then
            conferma="si"
        elif [[ $# -ne 1 ]]; then
            uso
        fi
        ! database_di_test "$DB_DEMO" || errore "il dataset dimostrativo non va caricato su un database di test ($DB_DEMO)."
        verifica_schema "$DB_DEMO"
        altri="$(conta_utenti "$DB_DEMO" "id_utente not like 'U-DEMO-%'")"
        if [[ "$altri" != "0" && "$conferma" != "si" ]]; then
            errore "il database '$DB_DEMO' contiene $altri account che non appartengono al dataset dimostrativo \
(dati di sviluppo). Il caricamento cancella tutti i dati: ripetere con 'demo --conferma' per procedere."
        fi
        carica "$DB_DEMO" "$DIR_DEMO/00_reset.sql" "$DIR_DEMO/01_dataset_dimostrativo.sql"
        echo "Dataset dimostrativo caricato nel database '$DB_DEMO' (password degli account: Demo.Ineed2027)."
        ;;
    test | setup)
        [[ $# -eq 2 ]] || uso
        if [[ "$comando" == "test" ]]; then
            [[ "$2" =~ ^TC_(GR_1|GA_1|GM_1|GM_2|GC_1)$ ]] || errore "suite non valida: $2"
            script=("$DIR_TEST/00_reset.sql" "$DIR_TEST/01_dataset_comune.sql" "$DIR_TEST/suite/$2.sql")
        else
            [[ "$2" =~ ^(IP2|IP3|HI3)$ ]] || errore "script di setup non valido: $2"
            script=("$DIR_TEST/setup/setup_$2.sql")
        fi
        richiedi_database_di_test "$DB_TEST"
        verifica_schema "$DB_TEST"
        demo_presenti="$(conta_utenti "$DB_TEST" "id_utente like 'U-DEMO-%'")"
        [[ "$demo_presenti" == "0" ]] || errore "il database '$DB_TEST' contiene $demo_presenti account del \
dataset dimostrativo: il dataset di test non viene caricato per non cancellarli."
        carica "$DB_TEST" "${script[@]}"
        if [[ "$comando" == "test" ]]; then
            echo "Dataset della suite $2 caricato nel database '$DB_TEST' (password degli account: Test.Ineed2027)."
        else
            echo "Script setup_$2.sql applicato al database '$DB_TEST'."
        fi
        ;;
    crea-db-test)
        richiedi_database_di_test "$DB_TEST"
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
