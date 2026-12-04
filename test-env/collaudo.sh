#!/usr/bin/env bash
# =============================================================================
# I-Need - Esecuzione completa del collaudo di sistema (issue #49)
#
# Dalla root della repository, con Docker avviato, Java 17, Chrome e Firefox:
#   test-env/collaudo.sh
#
# 1. avvia lo stack di test (compose.test.yml) con le variabili di .env.test;
# 2. esegue i test di sistema su Chrome e Firefox con il Modulo AI reale, raggiunto
#    tramite l'intermediario che registra gli scambi JSON (TC_GM_1.10, RNF_IN_1);
# 3. esegue TC_GM_1.6 (MA2) con il backend collegato al server simulato;
# 4. riporta il backend sul Modulo AI reale e raccoglie report ed evidenze in
#    collaudo-esiti/<data-ora>/ (cartella non versionata).
# Un test fallito non interrompe lo script: gli esiti sono nei report JUnit.
# Guida: docs/test/collaudo/README.md
# =============================================================================
set -uo pipefail

RADICE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$RADICE"
COMPOSE=(docker compose -f compose.test.yml --env-file .env.test)
ESITI="$RADICE/collaudo-esiti/$(date +%Y%m%d-%H%M%S)"
BROWSER=(chrome firefox)
# Esito complessivo: 0 solo se tutte le esecuzioni Maven terminano con successo.
# Un test fallito non interrompe la raccolta delle evidenze, ma rende lo script non positivo.
ESITO_COMPLESSIVO=0

errore() { echo "Errore: $*" >&2; exit 1; }

[[ -f .env.test ]] || errore "manca .env.test: copiare .env.test.example e valorizzarlo."
command -v docker >/dev/null || errore "comando docker non trovato."
docker info >/dev/null 2>&1 || errore "Docker non è avviato."
# Java 17 (README): su macOS lo si seleziona anche se il Java predefinito è un altro.
if [[ -x /usr/libexec/java_home ]] && JAVA17="$(/usr/libexec/java_home -v 17 2>/dev/null)"; then
    export JAVA_HOME="$JAVA17"
    export PATH="$JAVA_HOME/bin:$PATH"
fi
command -v java >/dev/null || errore "Java 17 non trovato."
java -version 2>&1 | head -1 | grep -q '"17' || errore "serve Java 17: $(java -version 2>&1 | head -1)."

set -a
# shellcheck disable=SC1091
. ./.env.test
set +a
mkdir -p "$ESITI"
# Report ed evidenze di esecuzioni precedenti non devono confondersi con questa.
rm -rf backend/target/system-test-reports backend/target/system-test-evidenze
{ echo "commit: $(git rev-parse HEAD 2>/dev/null || echo n/d)"; echo "inizio: $(date)";
  java -version 2>&1 | head -1; docker --version; } > "$ESITI/ambiente.txt"

echo "== Avvio dello stack di test (il primo avvio scarica il modello AI)"
INEED_TEST_AI_URL=http://ai-intermediario:8000 "${COMPOSE[@]}" up -d --build --wait \
    || errore "stack di test non avviato: vedere '${COMPOSE[*]} logs'."

# Il servizio AI carica il modello alla prima richiesta (download e caricamento
# superano il timeout di lettura di ModuloAIAdapter): lo si prepara prima dei test.
echo "== Preparazione del Modulo AI (download e caricamento del modello)"
"${COMPOSE[@]}" exec -T ai-service python - <<'PY' || errore "Modulo AI non pronto."
import json
import time
import urllib.request

corpo = json.dumps({
    "domande": [{"idDomanda": "D-04", "testo": "Abitudini quotidiane", "opzioni": []}],
    "risposteHost": [{"idDomanda": "D-04", "valore": "Lavoro da casa e cucino la sera."}],
    "risposteGuest": [{"idDomanda": "D-04", "valore": "Studio in casa il pomeriggio."}],
}).encode("utf-8")
for tentativo in range(60):
    try:
        richiesta = urllib.request.Request(
            "http://127.0.0.1:8000/api/v1/compatibility", data=corpo,
            headers={"Content-Type": "application/json"})
        with urllib.request.urlopen(richiesta, timeout=600) as risposta:
            print("Modulo AI pronto:", risposta.read().decode("utf-8"))
            break
    except Exception as errore:
        print("In attesa del modello:", errore)
        time.sleep(10)
else:
    raise SystemExit(1)
PY

for browser in "${BROWSER[@]}"; do
    echo "== Test di sistema su $browser (Modulo AI reale)"
    rm -rf backend/target/system-test-reports/"$browser"
    (cd backend && ./mvnw -B -P collaudo test -Dineed.system.browser="$browser") \
        > "$ESITI/maven-$browser-reale.log" 2>&1
    esito=$?
    [[ $esito -eq 0 ]] || ESITO_COMPLESSIVO=1
    echo "   esito Maven: $esito (dettagli in $ESITI/maven-$browser-reale.log)"
    cp -R backend/target/system-test-reports/"$browser" "$ESITI/report-$browser-reale" 2>/dev/null
done

echo "== Procedura MA2: backend collegato al server simulato"
INEED_TEST_AI_URL=http://ai-simulato:8000 "${COMPOSE[@]}" up -d --wait backend-api \
    || errore "backend non riavviato con il server simulato."
for browser in "${BROWSER[@]}"; do
    echo "== TC_GM_1.6 su $browser (Modulo AI simulato)"
    rm -rf backend/target/system-test-reports/"$browser"
    (cd backend && ./mvnw -B -P collaudo test -Dineed.system.browser="$browser" \
        -Dineed.system.modulo-ai=simulato -Dtest='AvvioPropostaSystemTest#TC_GM_1_6*') \
        > "$ESITI/maven-$browser-ma2.log" 2>&1
    esito=$?
    [[ $esito -eq 0 ]] || ESITO_COMPLESSIVO=1
    echo "   esito Maven: $esito (dettagli in $ESITI/maven-$browser-ma2.log)"
    cp -R backend/target/system-test-reports/"$browser" "$ESITI/report-$browser-ma2" 2>/dev/null
done

echo "== Ritorno al Modulo AI reale"
INEED_TEST_AI_URL=http://ai-intermediario:8000 "${COMPOSE[@]}" up -d --wait backend-api

cp -R backend/target/system-test-evidenze "$ESITI/evidenze" 2>/dev/null
echo "fine: $(date)" >> "$ESITI/ambiente.txt"

echo "== Riepilogo (test, fallimenti, errori, saltati)"
for cartella in "$ESITI"/report-*; do
    [[ -d "$cartella" ]] || continue
    for file in "$cartella"/TEST-*.xml; do
        [[ -f "$file" ]] || continue
        riga=$(grep -o '<testsuite [^>]*>' "$file" | head -1)
        nome=$(echo "$riga" | sed -E 's/.*name="([^"]*)".*/\1/')
        conta() { echo "$riga" | sed -E "s/.* $1=\"([0-9]+)\".*/\1/"; }
        echo "$(basename "$cartella")  ${nome##*.}: $(conta tests) test, $(conta failures) falliti, $(conta errors) errori, $(conta skipped) saltati"
    done
done | tee "$ESITI/riepilogo.txt"
echo "Esiti in: $ESITI"
echo "== Verifica di completezza (report attesi, conteggi, salti, 44 test case per browser)"
python3 test-env/verifica/verifica_esiti.py "$ESITI" | tee -a "$ESITI/riepilogo.txt"
[[ ${PIPESTATUS[0]} -eq 0 ]] || ESITO_COMPLESSIVO=1
if [[ $ESITO_COMPLESSIVO -ne 0 ]]; then
    echo "ESITO COMPLESSIVO: NON POSITIVO (esecuzione Maven non riuscita o esiti incompleti)" \
        | tee -a "$ESITI/riepilogo.txt"
    exit 1
fi
echo "ESITO COMPLESSIVO: POSITIVO" | tee -a "$ESITI/riepilogo.txt"
