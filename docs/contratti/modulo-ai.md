# Contratto HTTP/JSON — Modulo AI (`ai-service`)

- **Versione**: `1.0.0`
- **Issue di riferimento**: `#43` (*Implementazione e integrazione del Modulo AI*), coordinata con `#40` (`QP-01`, `D-01..D-05`)
- **Requisiti**: `UC_GM_1`, `RF_GM_2`, `RNF_I_2`, `RNF_IN_1`, `RNF_P_1`, `RNF_S_1`
- **Componenti coinvolti**: `ModuloAIAdapter` (`backend`) ↔ `ai-service` (FastAPI)

---

## 1. Perimetro e allineamento architetturale

**SDD** (`docs/sdd/ArchitetturaSistema.md`, §3.1–3.2), **RAD** (`SD_UC_GM_1_AvvioPropostaAbbinamento.mmd`), **ODD** (`CD_GestioneMatching.puml`, `DesignPattern.md` §2.2), **Test Plan** (`Approccio.md` §6.4), **TCS** (`TC_GM_1.md`), **`AGENTS.md`** e la **Issue #43** definiscono concordemente la responsabilità del Modulo AI sul calcolo del punteggio di compatibilità per **singola coppia Host–Guest**:

- `ModuloAIClient.calcolaCompatibilita(elencoDomande, risposteHost, risposteGuest): Double`
- `MatchingService` resta responsabile di filtrare gli Host idonei, invocare `ModuloAIClient` per ciascun Host idoneo, assegnare i punteggi e ordinare la graduatoria (`ordinaPerPunteggioDecrescente`).
- `ai-service` non accede mai direttamente al database PostgreSQL e riceve tutti i dati necessari in JSON dal backend Java tramite rete interna Docker (`http://ai-service:8000` in Compose).

---

## 2. Endpoint esposti

### 2.1 `GET /health`
Endpoint tecnico esistente per la verifica della disponibilità del servizio e del modello configurato (`sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2`).

**Risposta `200 OK`**:
```json
{
  "status": "ok",
  "service": "ai-service",
  "model": "sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2"
}
```

### 2.2 `POST /api/v1/compatibility`
Calcola il punteggio di compatibilità tra un Host e un Guest a partire dalle domande del questionario (`QP-01`) e dalle rispettive risposte.

- **Headers**: `Content-Type: application/json`, `Accept: application/json`

#### Request JSON
```json
{
  "domande": [
    {
      "idDomanda": "D-01",
      "testo": "Abitudine al fumo",
      "opzioni": [
        "Non fumatore",
        "Non fumatrice",
        "Fumatore solo all’esterno",
        "Fumatrice solo all’esterno",
        "Fumatore",
        "Fumatrice"
      ],
      "peso": 1.0
    },
    {
      "idDomanda": "D-04",
      "testo": "Descrivi le tue abitudini quotidiane in casa",
      "opzioni": [],
      "peso": 1.0
    }
  ],
  "risposteHost": [
    { "idDomanda": "D-01", "valore": "Non fumatore" },
    { "idDomanda": "D-04", "valore": "Lavoro da casa nei giorni feriali e cucino spesso la sera." }
  ],
  "risposteGuest": [
    { "idDomanda": "D-01", "valore": "Non fumatrice" },
    { "idDomanda": "D-04", "valore": "Studio al pomeriggio in casa e vado a dormire presto." }
  ]
}
```

| Campo | Tipo | Obbligatorio | Vincoli e semantica |
|---|---|---|---|
| `domande` | `array<DomandaDTO>` | Sì | Almeno 1 domanda; `idDomanda` univoci |
| `domande[].idDomanda` | `string` | Sì | Stringa non vuota |
| `domande[].testo` | `string` | Sì (può essere `""`) | Testo descrittivo della domanda |
| `domande[].opzioni` | `array<string>` | No (default `[]`) | Array non vuoto → domanda **strutturata (chiusa)**; array vuoto `[]` → domanda a **testo libero** |
| `domande[].peso` | `number` | No (default `1.0`) | Strettamente positivo (`> 0.0`) |
| `risposteHost` | `array<RispostaDTO>` | Sì | Può essere vuoto se esistono risposte confrontabili altrove; al più una risposta per `idDomanda` |
| `risposteGuest` | `array<RispostaDTO>` | Sì | Può essere vuoto se esistono risposte confrontabili altrove; al più una risposta per `idDomanda` |
| `risposte*[] .idDomanda` | `string` | Sì | Identificativo della domanda a cui la risposta si riferisce |
| `risposte*[] .valore` | `string` | Sì | Valore scelto (per domande chiuse) o testo libero |

#### Response JSON (`200 OK`)
```json
{
  "score": 0.8421,
  "structuredScore": 1.0,
  "semanticScore": 0.6052
}
```

| Campo | Tipo | Descrizione |
|---|---|---|
| `score` | `number` | Punteggio finale normalizzato in `[0.0, 1.0]` (arrotondato a 4 cifre decimali), restituito come `Double` da `ModuloAIAdapter` |
| `structuredScore` | `number \| null` | Punteggio sulle sole domande strutturate in `[0.0, 1.0]`, oppure `null` se nessuna domanda strutturata è confrontabile |
| `semanticScore` | `number \| null` | Punteggio semantico sui soli testi liberi in `[0.0, 1.0]`, oppure `null` se nessuna domanda a testo libero è confrontabile |

#### Codici di errore
- **`422 Unprocessable Entity`**:
  - payload JSON sintatticamente o strutturalmente non valido (es. `domande` vuoto, `idDomanda` duplicato o vuoto, `peso <= 0`);
  - risposta a una domanda chiusa non appartenente alle `opzioni` ammesse della domanda (dopo normalizzazione);
  - nessuna coppia di risposte confrontabili tra Host e Guest (né strutturate né a testo libero).
- **`500 Internal Server Error`**: errore interno durante l'elaborazione o caricamento del modello NLP in `ai-service` (il backend Java tramite `ModuloAIAdapter` / `GestoreEccezioniApi` traduce in `503 Service Unavailable` verso il client l'indisponibilità o risposta non conforme di `ai-service`).

---

## 3. Regole di calcolo e normalizzazione

1. **Classificazione delle domande**:
   - `opzioni` non vuota → blocco **strutturato**;
   - `opzioni` vuota (`[]`) → blocco **semantico (testo libero)**, coerente con `QP-01` (`D-01..D-03` chiuse, `D-04..D-05` libere).
2. **Normalizzazione delle opzioni chiuse (`D-01`)**:
   - Rimozione spazi superflui, conversione apostrofi tipografici (`’`, `‘` → `'`) e conversione in minuscolo.
   - Mappatura canonica delle varianti maschile/femminile (es. `fumatrice` → `fumatore`), in modo che `"Non fumatore"` coincida con `"Non fumatrice"`, `"Fumatore solo all’esterno"` con `"Fumatrice solo all’esterno"` e `"Fumatore"` con `"Fumatrice"`.
3. **Score strutturato (similarità coseno pesata)**:
   - Si considerano le domande chiuse in cui sia Host sia Guest hanno fornito una risposta non vuota.
   - Per ciascuna domanda $i$ con peso $w_i$ e opzioni canoniche distinte di cardinalità $K_i$, si costruisce il blocco one-hot pesato con valore $\sqrt{w_i}$ sulla posizione dell'opzione scelta e `0.0` sulle altre.
   - La similarità coseno (`scikit-learn`) sui vettori concatenati produce un valore in `[0.0, 1.0]`.
4. **Score semantico (embedding NLP)**:
   - Si considerano le domande a testo libero in cui sia Host sia Guest hanno fornito un testo non vuoto.
   - Le risposte vengono codificate su CPU con `sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2` (caricamento lazy con cache `HF_HOME`).
   - Per ogni coppia $j$ si calcola la similarità coseno tra i due embedding (limitata in `[0.0, 1.0]`) e si esegue la media pesata per $w_j$.
5. **Aggregazione e gestione dei dati parziali**:
   - Se entrambi i blocchi hanno almeno una coppia confrontabile:
     $$\text{score} = 0.60 \times \text{structuredScore} + 0.40 \times \text{semanticScore}$$
   - Se è presente solo il blocco strutturato: $\text{score} = \text{structuredScore}$.
   - Se è presente solo il blocco a testo libero: $\text{score} = \text{semanticScore}$.
   - Se nessun blocco ha coppie confrontabili: HTTP `422`.
6. **Validazione lato `ModuloAIAdapter`**:
   - Verifica `score != null`, valore finito (`Double.isFinite`) e compreso in `[0.0, 1.0]`; qualsiasi risposta malformata, HTTP non-2xx o errore di rete genera `ModuloAIException` (`RNF_IN_1`).
