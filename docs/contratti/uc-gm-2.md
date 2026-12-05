# Contratto REST — UC_GM_2: Risposta alla proposta di abbinamento

## Informazioni generali

- **Base path:** `/api/v1/matching`
- **Caso d'uso:** UC_GM_2 — Risposta alla proposta di abbinamento
- **Ruolo autorizzato:** `HOST` e `GUEST` (Convivente destinatario della proposta)
- **Autenticazione:** richiesta su tutti gli endpoint tramite sessione/token JWT gestito dall'applicazione.
- **Identità del Convivente:** ricavata esclusivamente dal principal autenticato; non è accettato alcun identificativo utente nel payload.
- **Formato:** JSON (`application/json`); le date sono stringhe ISO-8601 nel formato `YYYY-MM-DD`.

Tutti gli endpoint sono protetti lato backend per il ruolo Host o Guest. Le risposte di errore applicano il gestore comune delle eccezioni (`GestoreEccezioniApi`): il corpo segue il formato `RispostaErroreDTO` comune all'applicazione (`stato`, `errore`, `messaggio`, `percorso`, `istante`).

La classe Control (`RispostaPropostaAbbinamentoControl`) delega esclusivamente al `PropostaAbbinamentoService`; non accede direttamente a repository o entity.

## DTO

### `PropostaAbbinamentoDTO`

Rappresentazione sintetica di una proposta di abbinamento, usata nell'elenco delle proposte ricevute:

```json
{
  "codice": "PA-2027-0005",
  "codiceRichiesta": "RA-2027-0004",
  "idHost": "U-HOST-01",
  "nomeHost": "Giulia",
  "cognomeHost": "Bianchi",
  "idGuest": "U-GUEST-02",
  "nomeGuest": "Luca",
  "cognomeGuest": "Verdi",
  "idOperator": "U-OP-01",
  "stato": "IN_ATTESA_RISPOSTA",
  "esitoHost": "ACCETTATA",
  "esitoGuest": "IN_ATTESA"
}
```

Campi:
- `codice`: codice della proposta nel formato `PA-AAAA-NNNN`.
- `codiceRichiesta`: codice della richiesta abitativa associata.
- `idHost`, `nomeHost`, `cognomeHost`: identificativo e nominativo dell'Host.
- `idGuest`, `nomeGuest`, `cognomeGuest`: identificativo e nominativo del Guest.
- `idOperator`: identificativo dell'Operator che ha avviato la proposta.
- `stato`: stato della proposta; valori `IN_ATTESA_RISPOSTA`, `ACCETTATA`, `RIFIUTATA`.
- `esitoHost`, `esitoGuest`: risposta di ciascuna parte; valori `IN_ATTESA`, `ACCETTATA`, `RIFIUTATA`.

### `ControparteDTO`

Dati essenziali della controparte mostrati nel dettaglio della proposta:

```json
{
  "idConvivente": "U-HOST-01",
  "nome": "Giulia",
  "cognome": "Bianchi",
  "ruolo": "HOST"
}
```

Campi:
- `idConvivente`: identificativo dell'utente.
- `nome`, `cognome`: nominativo.
- `ruolo`: ruolo del Convivente; `HOST` o `GUEST`.

### `AlloggioSintesiDTO`

Riepilogo dell'alloggio dell'Host:

```json
{
  "codice": "AL-2026-0001",
  "indirizzo": "Via Giovanni Pacini 14",
  "tipologia": "Stanza singola in appartamento condiviso",
  "idArea": "area-003",
  "citta": "Milano",
  "zona": "Città Studi",
  "dataInizioDisponibilita": "2027-01-01",
  "dataFineDisponibilita": "2027-07-31",
  "stato": "DISPONIBILE"
}
```

### `PreferenzaHostDTO`

Risposta a una domanda del questionario delle preferenze visibile alla controparte:

```json
{
  "idDomanda": "D-01",
  "testoDomanda": "Sei fumatore?",
  "valore": "No"
}
```

### `DettaglioPropostaDTO`

Dettaglio completo della proposta, comprendente alloggio, controparte, periodo, preferenze e flag di risposta:

```json
{
  "proposta": { ... },
  "alloggio": { ... },
  "controparte": { ... },
  "dataInizio": "2027-02-01",
  "dataFine": "2027-06-30",
  "preferenze": [ ... ],
  "puoRispondere": true
}
```

Campi:
- `proposta`: oggetto `PropostaAbbinamentoDTO`.
- `alloggio`: oggetto `AlloggioSintesiDTO`.
- `controparte`: oggetto `ControparteDTO` con i dati della controparte (Host per il Guest, Guest per l'Host).
- `dataInizio`, `dataFine`: periodo di permanenza della richiesta associata.
- `preferenze`: elenco di `PreferenzaHostDTO` con le risposte visibili del questionario della controparte (domande a risposta chiusa con `opzioni` non vuote, ordinate per `idDomanda`; in `QP-01` corrispondono a `D-01`, `D-02`, `D-03`).
- `puoRispondere`: `true` se il Convivente autenticato può ancora rispondere alla proposta (proposta `IN_ATTESA_RISPOSTA` e risposta personale ancora `IN_ATTESA`).

### `RiepilogoConvivenzaDTO`

Riepilogo della convivenza attivata, restituito solo quando `convivenzaAttivata = true`:

```json
{
  "codice": "CV-2027-0001",
  "stato": "ATTIVA",
  "dataInizio": "2027-02-01",
  "dataFinePrevista": "2027-06-30"
}
```

Campi:
- `codice`: codice della convivenza nel formato `CV-AAAA-NNNN`.
- `stato`: stato della convivenza; `ATTIVA` al momento dell'attivazione.
- `dataInizio`: data di inizio della convivenza, coincide con `dataInizio` della richiesta associata.
- `dataFinePrevista`: data di fine prevista.

### `EsitoRispostaDTO`

Esito restituito dopo l'accettazione o il rifiuto della proposta:

```json
{
  "convivenzaAttivata": true,
  "dettaglio": { ... },
  "riepilogoConvivenza": {
    "codice": "CV-2027-0001",
    "stato": "ATTIVA",
    "dataInizio": "2027-02-01",
    "dataFinePrevista": "2027-06-30"
  }
}
```

Campi:
- `convivenzaAttivata`: `true` se l'accettazione ha attivato la convivenza (entrambe le parti hanno accettato); `false` se è stata registrata solo la risposta di una parte o in caso di rifiuto.
- `dettaglio`: oggetto `DettaglioPropostaDTO` con lo stato aggiornato della proposta dopo l'operazione.
- `riepilogoConvivenza`: oggetto `RiepilogoConvivenzaDTO` con i dati della convivenza appena attivata; `null` se `convivenzaAttivata = false`.

## Endpoint

### `GET /proposte/ricevute`

Restituisce l'elenco delle proposte di abbinamento ricevute dal Convivente autenticato (sia quelle pendenti sia quelle già concluse).

- **Autorizzazione:** Host o Guest autenticato.
- **Successo:** `200 OK`.
- **Response:** array di `PropostaAbbinamentoDTO`, ordinato per codice decrescente (le proposte più recenti appaiono prima).

Esempio:

```json
[
  {
    "codice": "PA-2027-0005",
    "stato": "IN_ATTESA_RISPOSTA",
    "esitoHost": "ACCETTATA",
    "esitoGuest": "IN_ATTESA",
    ...
  }
]
```

### `GET /proposte/{codice}`

Restituisce il dettaglio di una proposta ricevuta dal Convivente autenticato.

- **Autorizzazione:** Host o Guest autenticato, destinatario della proposta.
- **Parametro di percorso:** `{codice}` — codice della proposta nel formato `PA-AAAA-NNNN`.
- **Successo:** `200 OK`.
- **Response:** `DettaglioPropostaDTO`.
- **Semantica:** il campo `puoRispondere` indica se i pulsanti «Accetta proposta» e «Rifiuta proposta» devono essere resi disponibili nella UI; se `false`, il solo comando disponibile è «Torna alle proposte».

Esempio di risposta `200 OK`:

```http
GET /api/v1/matching/proposte/PA-2027-0005
Authorization: Bearer <token>
```

```json
{
  "proposta": {
    "codice": "PA-2027-0005",
    "stato": "IN_ATTESA_RISPOSTA",
    "esitoHost": "ACCETTATA",
    "esitoGuest": "IN_ATTESA"
  },
  "alloggio": {
    "indirizzo": "Via Giovanni Pacini 14",
    "tipologia": "Stanza singola in appartamento condiviso",
    "citta": "Milano",
    "zona": "Città Studi"
  },
  "controparte": {
    "nome": "Giulia",
    "cognome": "Bianchi",
    "ruolo": "HOST"
  },
  "dataInizio": "2027-02-01",
  "dataFine": "2027-06-30",
  "preferenze": [
    { "idDomanda": "D-01", "testoDomanda": "Sei fumatore?", "valore": "No" }
  ],
  "puoRispondere": true
}
```

### `POST /proposte/{codice}/accetta`

Registra l'accettazione della proposta da parte del Convivente autenticato.

- **Autorizzazione:** Host o Guest autenticato, destinatario della proposta.
- **Parametro di percorso:** `{codice}` — codice della proposta.
- **Body:** nessuno.
- **Successo:** `200 OK`.
- **Response:** `EsitoRispostaDTO`.
- **Semantica:**
  - Se la controparte non ha ancora risposto (flusso 7.a): `convivenzaAttivata = false` e il dettaglio mostra la proposta ancora `IN_ATTESA_RISPOSTA`. La UI deve mostrare un messaggio che informa che è necessaria la risposta dell'altra parte.
  - Se la controparte ha già accettato (flusso principale, SC_GM_3): `convivenzaAttivata = true`, il dettaglio mostra la proposta `ACCETTATA` e `riepilogoConvivenza` contiene il codice, lo stato, la data di inizio e la data di fine prevista della convivenza appena creata. La UI deve mostrare il riepilogo della convivenza attivata.
  - L'operazione è atomica: in caso di errore di persistenza la transazione è annullata e il sistema restituisce `500 Internal Server Error`.

Esempio di risposta `200 OK` (entrambe le parti hanno accettato):

```json
{
  "convivenzaAttivata": true,
  "dettaglio": {
    "proposta": {
      "codice": "PA-2027-0005",
      "stato": "ACCETTATA",
      "esitoHost": "ACCETTATA",
      "esitoGuest": "ACCETTATA"
    },
    "alloggio": { ... },
    "controparte": { ... },
    "dataInizio": "2027-02-01",
    "dataFine": "2027-06-30",
    "preferenze": [ ... ],
    "puoRispondere": false
  },
  "riepilogoConvivenza": {
    "codice": "CV-2027-0001",
    "stato": "ATTIVA",
    "dataInizio": "2027-02-01",
    "dataFinePrevista": "2027-06-30"
  }
}
```

### `POST /proposte/{codice}/rifiuta`

Registra il rifiuto della proposta da parte del Convivente autenticato, dopo la conferma nella finestra di dialogo del client.

- **Autorizzazione:** Host o Guest autenticato, destinatario della proposta.
- **Parametro di percorso:** `{codice}` — codice della proposta.
- **Body:** nessuno.
- **Successo:** `200 OK`.
- **Response:** `EsitoRispostaDTO` con `convivenzaAttivata = false`.
- **Semantica:** la proposta passa allo stato `RIFIUTATA`; la richiesta abitativa associata torna disponibile per futuri abbinamenti. L'operazione è atomica.

Esempio di risposta `200 OK`:

```json
{
  "convivenzaAttivata": false,
  "dettaglio": {
    "proposta": {
      "codice": "PA-2027-0005",
      "stato": "RIFIUTATA",
      "esitoHost": "ACCETTATA",
      "esitoGuest": "RIFIUTATA"
    },
    "puoRispondere": false
  },
  "riepilogoConvivenza": null
}
```

## Esiti HTTP

| Stato | Significato | Condizione |
|---|---|---|
| `200 OK` | Operazione completata | GET riuscita; accettazione o rifiuto registrati |
| `400 Bad Request` | Payload o parametri non validi | Codice proposta assente o malformato |
| `401 Unauthorized` | Autenticazione assente o non valida | Nessun principal autenticato valido |
| `403 Forbidden` | Ruolo non autorizzato o accesso a proposta altrui | Utente autenticato con ruolo Operator; Convivente che accede a proposta di un altro utente |
| `404 Not Found` | Proposta inesistente | Codice non presente nel database |
| `409 Conflict` | Operazione non consentita per lo stato della proposta | Proposta già `ACCETTATA` o `RIFIUTATA`; risposta già espressa dalla stessa parte |
| `500 Internal Server Error` | Errore tecnico | Errore di persistenza durante la registrazione della risposta (flusso 6.d) |

Il corpo delle risposte di errore segue il formato comune `RispostaErroreDTO` gestito da `GestoreEccezioniApi`.

## Vincoli e responsabilità

- L'identità del Convivente è ricavata esclusivamente dal principal JWT (`@AuthenticationPrincipal UtenteRegistrato`); nessun identificativo utente può provenire dal client.
- Il Control non crea né persiste direttamente entity e non accede ai repository.
- La verifica che il Convivente sia destinatario della proposta è responsabilità di `PropostaAbbinamentoService.individuaProposta()` e `verificaPuoRispondere()`.
- La logica di accettazione, aggiornamento dello stato e avvio della convivenza sono responsabilità di `PropostaAbbinamentoService.accetta()`, che garantisce l'atomicità mediante `@Transactional`.
- Il rifiuto è responsabilità di `PropostaAbbinamentoService.rifiuta()`, anch'esso transazionale.
- L'annullamento del rifiuto nella finestra di conferma (TC_GM_2.5) è gestito dal client e non produce alcuna chiamata all'API.
- Il ritorno all'elenco senza rispondere (TC_GM_2.6) è navigazione client-side e non produce alcuna chiamata di persistenza.
- Il codice della convivenza segue il formato `CV-AAAA-NNNN`; la generazione è responsabilità del Service.
- Le operazioni condivise `segnaAbbinata()` di `RichiestaAbitativaService` e `findByProposta()` di `ConvivenzaRepository` sono usate internamente dal Service e non sono esposte direttamente dal Control.
- Il riepilogo della convivenza attivata è ottenuto tramite `PropostaAbbinamentoService.componiRiepilogoConvivenza(proposta)`, che legge la convivenza già persistita da `findByProposta()` senza invocare nuovamente `avviaConvivenza()`; la firma di `accetta()` rimane `Boolean`.
- `RiepilogoConvivenzaDTO` è valorizzato dal Control solo quando `convivenzaAttivata = true`; negli altri casi il campo `riepilogoConvivenza` della risposta è `null`.
