# Contratto REST — UC_GC_1: Consultazione stato convivenze

## Informazioni generali

- **Base path:** `/api/v1/convivenze`
- **Control REST:** `it.unisa.ineed.convivenza.ConsultazioneStatoConvivenzeControl` (delega esclusivamente a `ConvivenzaService`)
- **Caso d'uso:** `UC_GC_1` — Consultazione stato convivenze (`RF_GC_2`; `RNF_U_2`, `RNF_A_1`, `RNF_A_2`, `RNF_A_3`)
- **Issue di riferimento:** `#48` (implementazione), `#72` (allineamento di documenti e contratti)
- **Ruolo autorizzato:** `OPERATOR` su tutti gli endpoint
- **Autenticazione:** richiesta su tutti gli endpoint tramite sessione/token JWT gestito dall'applicazione.
- **Identità dell'Operator:** ricavata esclusivamente dal principal autenticato; non è accettato alcun identificativo utente nei parametri.
- **Formato:** JSON (`application/json`); le date sono stringhe ISO-8601 nel formato `YYYY-MM-DD`.
- **Natura:** sola consultazione. Il caso d'uso non prevede endpoint di scrittura; nessuna chiamata modifica convivenze, proposte, richieste o alloggi (`RNF_A_3`).

Tutti gli endpoint sono protetti lato backend per il ruolo Operator. Le risposte di errore applicano il gestore comune delle eccezioni (`GestoreEccezioniApi`): il corpo segue il formato `RispostaErroreDTO` comune all'applicazione (`stato`, `errore`, `messaggio`, `percorso`, `istante`) e non introduce un envelope specifico per UC_GC_1. Il campo `messaggio` è quello mostrato nell'area messaggi del client (`RNF_U_2`).

## DTO

### `ConvivenzaDTO`

Riga dell'elenco delle convivenze. Corrisponde alle colonne «Codice», «Host», «Guest», «Periodo» e «Stato» della pagina «Elenco convivenze» (SC_GC_1):

```json
{
  "codice": "CV-2027-0001",
  "idHost": "U-HOST-03",
  "nomeHost": "Marta",
  "cognomeHost": "Verdi",
  "idGuest": "U-GUEST-04",
  "nomeGuest": "Andrea",
  "cognomeGuest": "Neri",
  "dataInizio": "2027-02-01",
  "dataFinePrevista": "2027-07-31",
  "stato": "ATTIVA"
}
```

Campi:
- `codice`: codice della convivenza nel formato `CV-AAAA-NNNN`.
- `idHost`, `nomeHost`, `cognomeHost`: identificativo e nominativo dell'Host.
- `idGuest`, `nomeGuest`, `cognomeGuest`: identificativo e nominativo del Guest.
- `dataInizio`: data di inizio della convivenza.
- `dataFinePrevista`: data di fine prevista della convivenza.
- `stato`: stato della convivenza; valori `ATTIVA`, `CONCLUSA`.

Nome e cognome sono restituiti separati, come in `uc-gm-2.md`; il cognome può essere una stringa vuota (per esempio «Luca», «Sara» o «Jean Claude» nel dataset). La composizione del nominativo da mostrare («Marta Verdi») è compito del client. Gli identificativi sono restituiti per completezza e per la navigazione, ma non sono mai usati come criterio di filtro.

### `AlloggioConvivenzaDTO`

Abitazione sede della convivenza, mostrata nel dettaglio:

```json
{
  "codice": "AL-2027-0003",
  "indirizzo": "Via Vigevano 8",
  "tipologia": "Stanza singola",
  "citta": "Milano",
  "zona": "Navigli"
}
```

Campi:
- `codice`: codice dell'alloggio.
- `indirizzo`: indirizzo dell'alloggio.
- `tipologia`: tipologia dell'alloggio.
- `citta`, `zona`: città e zona dell'area geografica dell'alloggio.

### `DettaglioConvivenzaDTO`

Dettaglio di una convivenza: nominativi di Host e Guest, abitazione, data di inizio, data di fine prevista e stato (UC_GC_1, passo 4):

```json
{
  "convivenza": {
    "codice": "CV-2027-0001",
    "idHost": "U-HOST-03",
    "nomeHost": "Marta",
    "cognomeHost": "Verdi",
    "idGuest": "U-GUEST-04",
    "nomeGuest": "Andrea",
    "cognomeGuest": "Neri",
    "dataInizio": "2027-02-01",
    "dataFinePrevista": "2027-07-31",
    "stato": "ATTIVA"
  },
  "alloggio": {
    "codice": "AL-2027-0003",
    "indirizzo": "Via Vigevano 8",
    "tipologia": "Stanza singola",
    "citta": "Milano",
    "zona": "Navigli"
  }
}
```

Campi:
- `convivenza`: oggetto `ConvivenzaDTO`.
- `alloggio`: oggetto `AlloggioConvivenzaDTO`.

## Endpoint

### `GET /api/v1/convivenze`

Restituisce l'elenco delle convivenze, completo oppure filtrato (UC_GC_1, flusso principale e flussi alternativi 3.a e 3.b).

- **Autorizzazione:** Operator autenticato.
- **Parametri di query:** tutti facoltativi. Un parametro assente o valorizzato con una stringa vuota equivale a filtro non applicato.

| Parametro | Tipo | Filtro (UI) | Semantica |
|---|---|---|---|
| `stato` | `ATTIVA` \| `CONCLUSA` | «Stato» | Assente = «Tutti» |
| `inizioDa` | data `YYYY-MM-DD` | «Periodo di inizio – dal» | `dataInizio >= inizioDa` |
| `inizioA` | data `YYYY-MM-DD` | «Periodo di inizio – al» | `dataInizio <= inizioA` |
| `fineDa` | data `YYYY-MM-DD` | «Periodo di fine – dal» | `dataFinePrevista >= fineDa` |
| `fineA` | data `YYYY-MM-DD` | «Periodo di fine – al» | `dataFinePrevista <= fineA` |
| `nominativoHost` | stringa | «Host» | Nominativo dell'Host (vedi sotto) |
| `nominativoGuest` | stringa | «Guest» | Nominativo del Guest (vedi sotto) |

- **Successo:** `200 OK`.
- **Response:** array di `ConvivenzaDTO`, anche vuoto.
- **Ordinamento:** per `dataInizio` decrescente (la convivenza iniziata più di recente compare per prima); a parità di `dataInizio`, per `codice` crescente.
- **Semantica:**
  - **Nessun filtro:** restituisce tutte le convivenze, `ATTIVA` e `CONCLUSA` (`ConvivenzaService.recuperaConvivenze()`).
  - **Con almeno un filtro:** i criteri sono prima validati (`ConvivenzaService.verificaCriteri(...)`) e, se validi, applicati in congiunzione (`ConvivenzaService.filtraConvivenze(...)`).
  - **Validazione dei periodi:** per ciascun periodo, se sono valorizzati entrambi gli estremi, la data «al» non può precedere la data «dal»; date uguali sono ammesse (intervallo di un giorno). Un periodo con un solo estremo valorizzato è valido e limita la ricerca da un solo lato.
  - **Criteri non validi (`RNF_A_2`):** la ricerca non viene eseguita e si risponde `400 Bad Request` con uno dei messaggi seguenti:
    - periodo di inizio non valido: `Periodo di inizio non valido: la data «al» non può precedere la data «dal».`
    - periodo di fine non valido: `Periodo di fine non valido: la data «al» non può precedere la data «dal».`
    - entrambi non validi: i due messaggi precedenti, nell'ordine indicato e separati da uno spazio.
  - **Filtro per nominativo** (`nominativoHost`, `nominativoGuest`):
    - il valore è confrontato con «nome + spazio + cognome» dell'utente, privato degli spazi iniziali e finali (così un cognome vuoto non lascia uno spazio finale);
    - la corrispondenza è esatta e senza distinzione tra maiuscole e minuscole («marta verdi» trova Marta Verdi; «Verdi» da solo non trova alcuna convivenza);
    - prima del confronto gli spazi superflui del valore ricevuto (iniziali, finali e multipli) sono normalizzati;
    - in caso di omonimi sono restituite le convivenze di tutti gli utenti con quel nominativo;
    - un nominativo senza corrispondenze non è un criterio non valido: produce un elenco vuoto.
  - **Nessun risultato (flusso 3.b):** `200 OK` con array vuoto `[]`. Non è un errore: il client mostra il messaggio `Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.` (SC_GC_2).
  - **Errore tecnico (flusso 2.c):** se il recupero non è possibile (per esempio database non raggiungibile) si risponde `500 Internal Server Error` con il messaggio tecnico comune; non viene mai restituito un elenco vuoto o parziale al posto dell'errore.

Esempio di richiesta con filtri (SC_GC_2, seconda ricerca):

```http
GET /api/v1/convivenze?stato=ATTIVA&inizioDa=2027-02-01&inizioA=2027-02-28
Authorization: Bearer <token>
```

Esempio di risposta `200 OK`:

```json
[
  {
    "codice": "CV-2027-0001",
    "idHost": "U-HOST-03",
    "nomeHost": "Marta",
    "cognomeHost": "Verdi",
    "idGuest": "U-GUEST-04",
    "nomeGuest": "Andrea",
    "cognomeGuest": "Neri",
    "dataInizio": "2027-02-01",
    "dataFinePrevista": "2027-07-31",
    "stato": "ATTIVA"
  }
]
```

Esempio di richiesta con filtro per nominativo (TC_GC_1.4):

```http
GET /api/v1/convivenze?nominativoHost=Marta%20Verdi
Authorization: Bearer <token>
```

Esempio di risposta `400 Bad Request` (TC_GC_1.1):

```http
GET /api/v1/convivenze?inizioDa=2027-02-28&inizioA=2027-02-01
Authorization: Bearer <token>
```

```json
{
  "stato": 400,
  "errore": "Bad Request",
  "messaggio": "Periodo di inizio non valido: la data «al» non può precedere la data «dal».",
  "percorso": "/api/v1/convivenze",
  "istante": "2027-02-15T10:00:00Z"
}
```

### `GET /api/v1/convivenze/{codice}`

Restituisce il dettaglio di una convivenza (UC_GC_1, passo 4), sia `ATTIVA` sia `CONCLUSA`.

- **Autorizzazione:** Operator autenticato.
- **Parametro di percorso:** `{codice}` — codice della convivenza nel formato `CV-AAAA-NNNN`.
- **Successo:** `200 OK`.
- **Response:** `DettaglioConvivenzaDTO` (`ConvivenzaService.recuperaDettaglio(codice)`).
- **Semantica:** le convivenze concluse restano consultabili nello storico (`RNF_A_3`, TC_GC_1.8); il comando «Torna all'elenco» è navigazione client-side.

Esempio di richiesta:

```http
GET /api/v1/convivenze/CV-2027-0001
Authorization: Bearer <token>
```

La risposta `200 OK` è quella riportata come esempio di `DettaglioConvivenzaDTO`.

## Esiti HTTP

| Stato | Significato | Condizione | `messaggio` |
|---|---|---|---|
| `200 OK` | Lettura completata | Elenco (anche vuoto) o dettaglio restituiti | — |
| `400 Bad Request` | Criteri non validi | Periodo di inizio o di fine con «al» precedente a «dal» (TC_GC_1.1) | Messaggi della sezione `GET /api/v1/convivenze` |
| `400 Bad Request` (validazione dominio) / `500 Internal Server Error` (binding query) | Parametri malformati | `stato` diverso da `ATTIVA`/`CONCLUSA`, data non nel formato `YYYY-MM-DD` (nota: su chiamata HTTP diretta, `MethodArgumentTypeMismatchException` ricade nel gestore generico con `500`) | `Richiesta non valida.` (se `400`) / messaggio `500` comune |
| `401 Unauthorized` | Autenticazione assente o non valida | Nessun principal autenticato valido | `Autenticazione richiesta: effettuare l'accesso.` |
| `403 Forbidden` | Ruolo non autorizzato | Utente autenticato con ruolo `HOST` o `GUEST` | `Operazione non consentita per il tuo ruolo.` |
| `404 Not Found` | Convivenza inesistente | `{codice}` non presente | `Convivenza non trovata.` |
| `500 Internal Server Error` | Errore tecnico | Impossibilità di recuperare i dati (flusso 2.c, TC_GC_1.2) | `Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.` |

Il corpo delle risposte di errore segue il formato comune `RispostaErroreDTO` gestito da `GestoreEccezioniApi`; i messaggi di `401`, `403`, `400` di validazione generica e `500` (incluso eventuale mismatch di binding query su parametri enum/date, non producibile dalla UI) sono quelli comuni definiti dall'applicazione.

## Vincoli e responsabilità

- **Façade (ODD §2.1):** il Control invoca esclusivamente `ConvivenzaService` e non accede direttamente a repository o entity: non le recupera, non le crea e non le persiste. Riceve dal Service le entity previste dalle firme ODD (`Convivenza`, `List<Convivenza>`) e le converte nei DTO del contratto, senza esporre entity JPA nelle risposte, come negli altri Control (es. `AvvioPropostaAbbinamentoControl`).
- **Firme ODD:** `recuperaConvivenze()`, `verificaCriteri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest)`, `filtraConvivenze(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest)` e `recuperaDettaglio(codice)` di `ConvivenzaService`; `findByFiltri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest)` di `ConvivenzaRepository` (`CD_GestioneConvivenza.puml`).
- **Validazione e normalizzazione:** la validazione dei periodi e la normalizzazione dei nominativi sono responsabilità di `ConvivenzaService`. `filtraConvivenze` non esegue ricerche con criteri non validi anche se invocata senza la verifica preventiva.
- **Messaggi dei criteri non validi:** devono raggiungere il client invariati; il gestore comune deve quindi tradurre l'esito negativo della validazione in `400` con il messaggio specifico, non nel generico `Richiesta non valida.`.
- **Sola lettura:** le operazioni del Service sono transazionali in sola lettura; nessun endpoint registra, modifica o cancella dati. Attivazione, conclusione e interruzione delle convivenze, richieste di interruzione, feedback e questionari di gradimento sono fuori dall'ambito di questo contratto; `concludiConvivenza(cz)` non è esposta.
- **Integrazione con UC_GM_2:** le convivenze attivate tramite `PropostaAbbinamentoService.avviaConvivenza()` sono consultabili con gli stessi endpoint senza ulteriori passaggi; UC_GC_1 non modifica il comportamento di UC_GM_2.
- **Client (pagine `ConvivenzeView` e `DettaglioConvivenzaView`, servizio `convivenzeService.js` tramite `apiClient.js`):**
  - all'apertura della pagina «Elenco convivenze» invoca `GET /api/v1/convivenze` senza parametri;
  - «Applica filtri» invia i soli filtri valorizzati; «Reimposta filtri» svuota il modulo e ricarica l'elenco completo;
  - dopo ogni ricerca, anche senza risultati o con criteri non validi, i valori dei filtri restano compilati;
  - con criteri non validi (`400`) mostra il `messaggio` ricevuto e lascia invariata la tabella precedente (TC_GC_1.1);
  - con array vuoto mostra la tabella vuota e il messaggio `Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.` (TC_GC_1.5);
  - con errore tecnico (`500`) mostra il `messaggio` ricevuto e non presenta una tabella vuota o parziale come risultato valido (TC_GC_1.2);
  - mostra le date nel formato `gg/mm/aaaa`, compone i nominativi da nome e cognome, rispetta l'ordinamento ricevuto e non applica filtri o validazioni di business in proprio.

## Tracciabilità con TC_GC_1

| Test case | Frame | Chiamata | Esito atteso |
|---|---|---|---|
| TC_GC_1.1 | PI3 | `GET /api/v1/convivenze?inizioDa=2027-02-28&inizioA=2027-02-01` | `400`, messaggio sul periodo di inizio |
| TC_GC_1.2 | ST2 | `GET /api/v1/convivenze` con database non disponibile | `500`, messaggio tecnico |
| TC_GC_1.3 | PI2 | `GET /api/v1/convivenze?inizioDa=2027-02-01&inizioA=2027-02-28` | `200`, solo CV-2027-0001 |
| TC_GC_1.4 | FN2 | `GET /api/v1/convivenze?nominativoHost=Marta%20Verdi` | `200`, solo CV-2027-0001 |
| TC_GC_1.5 | RS2 | `?stato=CONCLUSA&inizioDa=2027-02-01&inizioA=2027-02-28`, poi `?stato=ATTIVA&...`, poi `GET /api/v1/convivenze/CV-2027-0001` | `200 []`, poi solo CV-2027-0001, poi dettaglio |
| TC_GC_1.6 | FS1-PI1-FN1-RS1-ST1 | `GET /api/v1/convivenze`, poi `GET /api/v1/convivenze/CV-2027-0001` | `200`, tre convivenze; dettaglio |
| TC_GC_1.7 | FS2-PI1-FN1-RS1-ST1 | `GET /api/v1/convivenze?stato=ATTIVA` | `200`, CV-2027-0002 e CV-2027-0001 |
| TC_GC_1.8 | FS3-PI1-FN1-RS1-ST1 | `GET /api/v1/convivenze?stato=CONCLUSA`, poi `GET /api/v1/convivenze/CV-2026-0001` | `200`, solo CV-2026-0001; dettaglio con stato `CONCLUSA` |

Con il dataset della suite l'elenco completo (TC_GC_1.6) è restituito nell'ordine CV-2027-0002, CV-2027-0001, CV-2026-0001. I filtri per periodo di fine e per Guest, gli omonimi e il nominativo senza corrispondenze sono verificati con i test di unità di `ConvivenzaService` (Test Plan, §4.2); il controllo dei permessi per ruolo con i test MockMvc del livello Control (Test Plan, §5.2).
