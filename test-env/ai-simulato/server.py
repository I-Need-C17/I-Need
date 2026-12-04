"""Server HTTP simulato del Modulo AI per il collaudo (issue #49).

Implementa lo stub «Server HTTP simulato del Modulo AI» del Test Plan (§6.4) e
la procedura della scelta MA2 della TCS (§2.6, TC_GM_1.6): GET /health risponde
come il servizio reale, qualunque POST riceve un JSON non conforme al contratto
(campo del punteggio mancante), che ModuloAIAdapter deve rifiutare (RNF_IN_1).
Usa solo la libreria standard: nessuna dipendenza da installare.
"""

import json
from http.server import BaseHTTPRequestHandler, HTTPServer

RISPOSTA_NON_CONFORME = {"esito": "simulato", "dettaglio": {"structuredScore": 0.9}}


class GestoreRichieste(BaseHTTPRequestHandler):
    """Risponde a /health e a qualunque POST con un corpo non conforme."""

    def _invia(self, stato, corpo):
        dati = json.dumps(corpo).encode("utf-8")
        self.send_response(stato)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(dati)))
        self.end_headers()
        self.wfile.write(dati)

    def do_GET(self):
        if self.path == "/health":
            self._invia(200, {"status": "ok", "modulo": "simulato"})
        else:
            self._invia(404, {"detail": "Not Found"})

    def do_POST(self):
        lunghezza = int(self.headers.get("Content-Length", "0"))
        self.rfile.read(lunghezza)
        self._invia(200, RISPOSTA_NON_CONFORME)

    def log_message(self, formato, *argomenti):
        print("ai-simulato: " + formato % argomenti, flush=True)


if __name__ == "__main__":
    HTTPServer(("0.0.0.0", 8000), GestoreRichieste).serve_forever()
