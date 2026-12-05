# Contratto REST — UC_GR_1: Presentazione richiesta abitativa

## Informazioni generali

- **Base path:** `/api/v1/richieste-abitative`
- **Caso d'uso:** UC_GR_1 — Presentazione richiesta abitativa
- **Ruolo autorizzato:** `GUEST`
- **Autenticazione:** richiesta su tutti gli endpoint tramite sessione/token JWT gestito dall'applicazione.
- **Identità del Guest:** ricavata esclusivamente dal principal autenticato; non è accettato alcun identificativo utente nel payload.
- **Formato:** JSON (`application/json`); le date sono stringhe ISO-8601 nel formato `YYYY-MM-DD`.

Tutti gli endpoint sono protetti lato backend per il ruolo Guest. Le risposte di errore applicano il gestore comune delle eccezioni: il dettaglio del corpo dipende dal formato comune dell'applicazione e non introduce un envelope specifico per UC_GR_1.

## DTO

### `AreaDTO`

Rappresentazione di un'area geografica:

```json
{
  "id": "area-001",
  "citta": "Salerno",
  "zona": "Centro"
}
```

Campi:
- `id`: identificativo dell'area.
- `citta`: città.
- `zona`: zona o quartiere.

### `PresentabilitaDTO`

Esito della verifica di presentabilità:

```json
{
  "consentita": false,
  "motivo": "Hai già una richiesta abitativa attiva."
}
```

Campi:
- `consentita`: booleano; `true` se il Guest può presentare una richiesta.
- `motivo`: stringa con il primo motivo ostativo, oppure `null` se la presentazione è consentita.

L'ordine di priorità dei motivi, quando coesistono più condizioni, è:
1. questionario non compilato;
2. richiesta abitativa in stato `ATTIVA`;
3. proposta di abbinamento pendente (`IN_ATTESA_RISPOSTA`);
4. convivenza in stato `ATTIVA`.

Il questionario QP-01 è considerato precompilato soltanto quando il Guest ha salvato una risposta per ciascuna delle domande attualmente associate al questionario. La completezza è verificata confrontando gli identificativi delle domande con quelli delle domande a cui il Guest ha risposto; non si assume un numero fisso di domande. Questa regola recepisce la decisione approvata nell'Issue #62 e prevale sulla formulazione precedente dell'Issue #44 («almeno una risposta»).

### `RichiestaAbitativaRequest`

Payload per la registrazione:

```json
{
  "areaId": "area-001",
  "dataInizio": "2027-01-10",
  "dataFine": "2027-06-30"
}
```

Campi:
- `areaId`: obbligatorio e non vuoto; identificativo di un'area esistente.
- `dataInizio`: obbligatoria; data ISO-8601.
- `dataFine`: obbligatoria; data ISO-8601 successiva a `dataInizio`.

Il Guest non è incluso nel payload: viene associato alla richiesta usando il principal autenticato.

### `RichiestaAbitativaResponse`

Rappresentazione della richiesta registrata o recuperata:

```json
{
  "codice": "RA-2026-0001",
  "area": {
    "id": "area-001",
    "citta": "Salerno",
    "zona": "Centro"
  },
  "dataInizio": "2027-01-10",
  "dataFine": "2027-06-30",
  "stato": "ATTIVA"
}
```

Campi:
- `codice`: codice assegnato dal sistema nel formato `RA-AAAA-NNNN`.
- `area`: oggetto `AreaDTO`.
- `dataInizio`, `dataFine`: periodo richiesto.
- `stato`: stato della richiesta; alla creazione è `ATTIVA`.

## Endpoint

### `GET /aree`

Restituisce l'elenco delle aree geografiche disponibili.

- **Autorizzazione:** Guest autenticato.
- **Successo:** `200 OK`.
- **Content-Type:** `application/json`.
- **Response:** array di `AreaDTO`.

Esempio:

```json
[
  { "id": "area-001", "citta": "Salerno", "zona": "Centro" },
  { "id": "area-002", "citta": "Salerno", "zona": "Irno" }
]
```

### `GET /presentabilita`

Verifica se il Guest autenticato può presentare una nuova richiesta.

- **Autorizzazione:** Guest autenticato.
- **Successo:** `200 OK`.
- **Response:** `PresentabilitaDTO`.
- **Semantica:** restituisce il primo motivo ostativo secondo l'ordine definito nella sezione DTO; se non esistono blocchi, `consentita` è `true` e `motivo` è `null`.

### `GET /`

Restituisce le richieste abitative associate esclusivamente al Guest autenticato.

- **Autorizzazione:** Guest autenticato.
- **Successo:** `200 OK`.
- **Response:** array di `RichiestaAbitativaResponse`.
- **Nota:** il client non può specificare l'identità del Guest né consultare le richieste di un altro utente.

### `POST /`

Registra una nuova richiesta abitativa per il Guest autenticato.

- **Autorizzazione:** Guest autenticato.
- **Request Content-Type:** `application/json`.
- **Body:** `RichiestaAbitativaRequest`.
- **Successo:** `201 Created`.
- **Response:** `RichiestaAbitativaResponse` con codice assegnato dal sistema e stato `ATTIVA`.

Esempio di richiesta:

```http
POST /api/v1/richieste-abitative
Content-Type: application/json
Authorization: Bearer <token>
```

```json
{
  "areaId": "area-001",
  "dataInizio": "2027-01-10",
  "dataFine": "2027-06-30"
}
```

Esempio di risposta `201 Created`:

```json
{
  "codice": "RA-2026-0001",
  "area": { "id": "area-001", "citta": "Salerno", "zona": "Centro" },
  "dataInizio": "2027-01-10",
  "dataFine": "2027-06-30",
  "stato": "ATTIVA"
}
```

La creazione dell'entità, la verifica applicativa e la registrazione sono responsabilità di `RichiestaAbitativaService`; il Control gestisce HTTP, autenticazione/autorizzazione e mapping dei DTO.

## Esiti HTTP

| Stato | Significato | Condizione |
|---|---|---|
| `200 OK` | Operazione di lettura completata | GET riuscita |
| `201 Created` | Richiesta registrata | POST completata |
| `400 Bad Request` | Payload o dati non validi | Campo obbligatorio mancante, area inesistente o periodo non valido (fine uguale o precedente all'inizio) |
| `401 Unauthorized` | Autenticazione assente o non valida | Nessun principal autenticato valido |
| `403 Forbidden` | Ruolo non autorizzato | Utente autenticato che non possiede il ruolo Guest |
| `409 Conflict` | Operazione non consentita per lo stato del Guest | Esiste almeno una condizione ostativa alla presentazione (questionario non compilato, richiesta ATTIVA, proposta pendente o convivenza ATTIVA) |
| `5xx Server Error` | Errore tecnico | Errore imprevisto o impossibilità tecnica di completare la registrazione |

Per il `POST`, una condizione ostativa deve impedire la persistenza e produrre `409 Conflict`; i dati non validi producono `400 Bad Request`; un errore tecnico durante la registrazione produce una risposta `5xx`. Il corpo delle risposte di errore segue il gestore comune: su `POST /api/v1/richieste-abitative`, le `ResponseStatusException` (`400`/`409`) mantengono lo status previsto con il messaggio comune `Richiesta non valida.`, mentre i motivi ostativi specifici sono esposti alla UI in anticipo da `GET /api/v1/richieste-abitative/presentabilita`.

## Vincoli e responsabilità

- La verifica delle condizioni ostative e la generazione del codice sono responsabilità del Service.
- L'ordine di priorità dei motivi restituiti da `GET /presentabilita` è vincolante.
- Il codice della richiesta segue il formato `RA-AAAA-NNNN`; il progressivo è ricavato dal codice massimo dell'anno corrente tramite la query dichiarata nel Repository ODD.
- Il Control non crea né persiste direttamente entity e non accede ai repository.
- L'annullamento della compilazione prima dell'invio è gestito dal client e non produce chiamate di persistenza.
- Non è previsto un endpoint autonomo per annullare una richiesta già registrata in questo caso d'uso.
- Le operazioni condivise `recuperaRichiesteAttive()` e `segnaAbbinata()` mantengono le firme ODD concordate con gli altri sottosistemi.
