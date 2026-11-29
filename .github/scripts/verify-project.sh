#!/usr/bin/env bash
set -euo pipefail

# CI applicativa: i job backend, frontend e ai-service eseguono build e test e producono
# i report JUnit. Questo script (job repository-checks) li elabora: scrive il riepilogo,
# espone conteggi e nomi dei test falliti e fallisce se un report atteso manca,
# non e' valido o contiene errori. Non esegue codice applicativo.
# INEED_REPORTS_DIR indica dove sono stati scaricati i report (default: directory corrente).
python3 "$(dirname "$0")/verify_reports.py" --summary
