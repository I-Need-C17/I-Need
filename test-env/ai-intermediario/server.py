"""Intermediario registrante tra backend e Modulo AI reale per il collaudo (issue #49).

Serve a verificare l'oracolo di TC_GM_1.10 sul formato di scambio (RNF_IN_1):
il backend di test chiama questo servizio al posto di ai-service; ogni richiesta
viene inoltrata senza modifiche al Modulo AI reale e la coppia richiesta/risposta
viene registrata in memoria. Il test di sistema la legge con GET /cattura e la
azzera con DELETE /cattura (porta esposta solo su loopback in compose.test.yml).

Non altera i dati scambiati: inoltra corpo, Content-Type e codice di stato.
Usa solo la libreria standard: nessuna dipendenza da installare.
"""

import json
import os
import threading
import urllib.error
import urllib.request
from datetime import datetime, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

DESTINAZIONE = os.environ.get("INEED_AI_DESTINAZIONE", "http://ai-service:8000").rstrip("/")
TIMEOUT_SECONDI = 600

_scambi = []
_blocco = threading.Lock()


def _json_o_testo(dati):
    try:
        return json.loads(dati.decode("utf-8"))
    except (UnicodeDecodeError, json.JSONDecodeError):
        return dati.decode("utf-8", errors="replace")


class GestoreRichieste(BaseHTTPRequestHandler):
    """Inoltra al Modulo AI reale e registra gli scambi delle POST."""

    def _invia(self, stato, dati, tipo="application/json"):
        self.send_response(stato)
        self.send_header("Content-Type", tipo)
        self.send_header("Content-Length", str(len(dati)))
        self.end_headers()
        self.wfile.write(dati)

    def _inoltra(self, metodo, corpo=None):
        intestazioni = {"Accept": self.headers.get("Accept", "application/json")}
        if corpo is not None:
            intestazioni["Content-Type"] = self.headers.get("Content-Type", "application/json")
        richiesta = urllib.request.Request(DESTINAZIONE + self.path, data=corpo,
                                           headers=intestazioni, method=metodo)
        try:
            with urllib.request.urlopen(richiesta, timeout=TIMEOUT_SECONDI) as risposta:
                return risposta.status, risposta.read(), risposta.headers.get(
                    "Content-Type", "application/json")
        except urllib.error.HTTPError as errore:
            return errore.code, errore.read(), errore.headers.get("Content-Type", "application/json")

    def do_GET(self):
        if self.path == "/cattura":
            with _blocco:
                dati = json.dumps(_scambi, ensure_ascii=False).encode("utf-8")
            self._invia(200, dati)
            return
        try:
            stato, dati, tipo = self._inoltra("GET")
        except OSError as errore:
            self._invia(502, json.dumps({"detail": str(errore)}).encode("utf-8"))
            return
        self._invia(stato, dati, tipo)

    def do_DELETE(self):
        if self.path == "/cattura":
            with _blocco:
                _scambi.clear()
            self._invia(200, b"[]")
        else:
            self._invia(404, b'{"detail": "Not Found"}')

    def do_POST(self):
        corpo = self.rfile.read(int(self.headers.get("Content-Length", "0")))
        try:
            stato, dati, tipo = self._inoltra("POST", corpo)
        except OSError as errore:
            stato, dati, tipo = 502, json.dumps({"detail": str(errore)}).encode("utf-8"), "application/json"
        with _blocco:
            _scambi.append({
                "ora": datetime.now(timezone.utc).isoformat(),
                "percorso": self.path,
                "richiesta": _json_o_testo(corpo),
                "stato": stato,
                "risposta": _json_o_testo(dati),
            })
        self._invia(stato, dati, tipo)

    def log_message(self, formato, *argomenti):
        print("ai-intermediario: " + formato % argomenti, flush=True)


if __name__ == "__main__":
    ThreadingHTTPServer(("0.0.0.0", 8000), GestoreRichieste).serve_forever()
