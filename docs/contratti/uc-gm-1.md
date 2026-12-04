# Contratto REST — UC_GM_1: Avvio proposta di abbinamento

## Informazioni generali

- **Base path:** `/api/v1/matching`
- **Control REST:** `it.unisa.ineed.matching.AvvioPropostaAbbinamentoControl` (delega esclusivamente ai Service `RichiestaAbitativaService`, `MatchingService` e `PropostaAbbinamentoService`)
- **Caso d'uso:** `UC_GM_1` — Avvio proposta di abbinamento (`RF_GM_1`, `RF_GM_2`, `RF_GM_3`)
- **Ruolo autorizzato:** `OPERATOR` su tutti gli endpoint
- **Autenticazione:** richiesta su tutti gli endpoint tramite sessione/token JWT gestito dall'applicazione.
- **Identità dell'Operator:** ricavata esclusivamente dal principal autenticato; non è accettato alcun identificativo utente nel payload (`idOperator` non può essere fornito dal client).
- **Formato:** JSON (`application/json`); le date sono stringhe ISO-8601 nel formato `YYYY-MM-DD`.

Tutti gli endpoint sono protetti lato backend per il ruolo `OPERATOR`. Le risposte di errore utilizzano esclusivamente il formato comune `RispostaErroreDTO` (`stato`, `errore`, `messaggio`, `percorso`, `istante`) gestito da `GestoreEccezioniApi`, senza introdurre un envelope specifico per `UC_GM_1`. Il campo `messaggio` è mostrato nell'area messaggi del client.

---

## DTO

### `RichiestaAttivaOperatorDTO`

Rappresentazione sintetica di una richiesta abitativa `ATTIVA` consultabile dall'Operator:

```json
{
  "codice": "RA-2027-0001",
  "idGuest": "U-GUEST-01",
  "nomeGuest": "Marco",
  "cognomeGuest": "Rossi",
  "idArea": "AREA-MI-NAV",
  "citta": "Milano",
  "zona": "Navigli",
  "dataInizioPermanenza": "2027-02-01",
  "dataFinePermanenza": "2027-06-30",
  "stato": "ATTIVA"
}
```

Campi:
- `codice`: codice della richiesta abitativa (`RA-AAAA-NNNN`).
- `idGuest`, `nomeGuest`, `cognomeGuest`: dati identificativi del Guest richiedente.
- `idArea`, `citta`, `zona`: area geografica richiesta.
- `dataInizioPermanenza`, `dataFinePermanenza`: periodo di permanenza richiesto.
- `stato`: stato corrente della richiesta (`ATTIVA`).

### `HostGraduatoriaDTO`

Elemento della graduatoria degli Host idonei:

```json
{
  "idHost": "U-HOST-01",
  "nome": "Emanuele",
  "cognome": "Russo",
  "codiceAlloggio": "AL-2027-0001",
  "citta": "Milano",
  "zona": "Navigli",
  "indirizzo": "Via Ripa di Porta Ticinese 25",
  "tipologia": "Stanza singola in appartamento condiviso",
  "dataInizioDisponibilita": "2027-02-01",
  "dataFineDisponibilita": "2027-06-30",
  "punteggio": 0.87
}
```

Campi:
- `idHost`, `nome`, `cognome`: dati identificativi dell'Host idoneo.
- `codiceAlloggio`, `citta`, `zona`, `indirizzo`, `tipologia`: sintesi dell'alloggio associato all'Host.
- `dataInizioDisponibilita`, `dataFineDisponibilita`: periodo di disponibilità dell'alloggio.
- `punteggio`: punteggio di compatibilità nell'intervallo `[0.0, 1.0]` restituito da `ModuloAIClient`.

### `GraduatoriaHostDTO`

Risposta della ricerca degli Host idonei per una richiesta attiva:

```json
{
  "richiesta": {
    "codice": "RA-2027-0001",
    "idGuest": "U-GUEST-01",
    "nomeGuest": "Marco",
    "cognomeGuest": "Rossi",
    "idArea": "AREA-MI-NAV",
    "citta": "Milano",
    "zona": "Navigli",
    "dataInizioPermanenza": "2027-02-01",
    "dataFinePermanenza": "2027-06-30",
    "stato": "ATTIVA"
  },
  "hostIdonei": [
    {
      "idHost": "U-HOST-01",
      "nome": "Emanuele",
      "cognome": "Russo",
      "codiceAlloggio": "AL-2027-0001",
      "citta": "Milano",
      "zona": "Navigli",
      "indirizzo": "Via Ripa di Porta Ticinese 25",
      "tipologia": "Stanza singola in appartamento condiviso",
      "dataInizioDisponibilita": "2027-02-01",
      "dataFineDisponibilita": "2027-06-30",
      "punteggio": 0.87
    }
  ]
}
```

Campi:
- `richiesta`: oggetto `RichiestaAttivaOperatorDTO` relativo alla richiesta selezionata.
- `hostIdonei`: array di `HostGraduatoriaDTO` ordinato in senso decrescente per `punteggio` (con tie-break deterministico per `idHost` crescente); è vuoto (`[]`) quando nessun Host soddisfa contemporaneamente i vincoli geografici, temporali e di assenza impegni.

### `PreferenzaHostDTO`

Singola risposta chiusa del questionario delle preferenze dell'Host:

```json
{
  "idDomanda": "D-01",
  "testoDomanda": "Abitudine al fumo",
  "valore": "Non fumatore"
}
```

### `AlloggioSintesiDTO` e `DettaglioHostDTO`

Dettaglio completo di profilo, alloggio e preferenze dell'Host selezionato (`PropostaAbbinamentoService.getDettagliGenerali`):

```json
{
  "idHost": "U-HOST-01",
  "nome": "Emanuele",
  "cognome": "Russo",
  "email": "emanuele.russo@example.test",
  "dataNascita": "1990-05-14",
  "alloggio": {
    "codice": "AL-2027-0001",
    "indirizzo": "Via Ripa di Porta Ticinese 25",
    "tipologia": "Stanza singola in appartamento condiviso",
    "idArea": "AREA-MI-NAV",
    "citta": "Milano",
    "zona": "Navigli",
    "dataInizioDisponibilita": "2027-02-01",
    "dataFineDisponibilita": "2027-06-30",
    "stato": "DISPONIBILE"
  },
  "preferenze": [
    {
      "idDomanda": "D-01",
      "testoDomanda": "Abitudine al fumo",
      "valore": "Non fumatore"
    },
    {
      "idDomanda": "D-02",
      "testoDomanda": "Orari di quiete negli ambienti comuni",
      "valore": "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00"
    },
    {
      "idDomanda": "D-03",
      "testoDomanda": "Condivisione degli spazi comuni",
      "valore": "Disponibile a condividere gli spazi comuni"
    }
  ]
}
```

Vincolo su `preferenze`: l'elenco espone **esclusivamente le risposte alle domande chiuse** (`opzioni` non vuote), ordinate per `idDomanda` (`D-01`, `D-02`, `D-03`); le risposte a testo libero (`D-04`, `D-05`) non vengono mostrate all'utente e restano utilizzate soltanto per il calcolo semantico verso il Modulo AI (`ImpostazioneTestCase.md` §2.5).

### `RichiestaPropostaDTO` (payload del `POST`)

```json
{
  "codiceRichiesta": "RA-2027-0001",
  "idHost": "U-HOST-01"
}
```

Campi:
- `codiceRichiesta`: obbligatorio e non vuoto (`@NotBlank`).
- `idHost`: obbligatorio e non vuoto (`@NotBlank`).

### `PropostaAbbinamentoDTO`

Rappresentazione della proposta di abbinamento registrata:

```json
{
  "codice": "PA-2027-0006",
  "codiceRichiesta": "RA-2027-0001",
  "idHost": "U-HOST-01",
  "nomeHost": "Emanuele",
  "cognomeHost": "Russo",
  "idGuest": "U-GUEST-01",
  "nomeGuest": "Marco",
  "cognomeGuest": "Rossi",
  "idOperator": "U-OP-01",
  "stato": "IN_ATTESA_RISPOSTA",
  "esitoHost": "IN_ATTESA",
  "esitoGuest": "IN_ATTESA"
}
```

Campi:
- `codice`: codice assegnato dal sistema nel formato `PA-AAAA-NNNN` (`AAAA` anno di registrazione, `NNNN` primo progressivo libero a 4 cifre `0001..9999`).
- `stato`: alla creazione è `IN_ATTESA_RISPOSTA`.
- `esitoHost`, `esitoGuest`: alla creazione sono entrambi `IN_ATTESA`.

---

## Endpoint

### `GET /api/v1/matching/richieste`

Restituisce l'elenco delle richieste abitative in stato `ATTIVA`.

- **Autorizzazione:** Operator autenticato (`OPERATOR`).
- **Fonte dati:** `RichiestaAbitativaService.recuperaRichiesteAttive()`.
- **Successo:** `200 OK`, array di `RichiestaAttivaOperatorDTO` (ordinato per codice). Le richieste `ABBINATA` o `ANNULLATA` non compaiono nell'elenco.

### `GET /api/v1/matching/richieste/{codice}/host-idonei`

Verifica che la richiesta `{codice}` esista e sia in stato `ATTIVA`, individua gli Host idonei (area corrispondente, periodo dell'alloggio coperto tramite `AlloggioService.coprePeriodo`, assenza di proposte `IN_ATTESA_RISPOSTA` e convivenze `ATTIVA`), calcola il punteggio di compatibilità tramite `ModuloAIClient` e restituisce la graduatoria ordinata in senso decrescente.

- **Autorizzazione:** Operator autenticato (`OPERATOR`).
- **Fonte dati:** `RichiestaAbitativaService.recuperaRichiesta(codice)` e `MatchingService.avviaRicercaHost(richiesta)`.
- **Successo:** `200 OK` con `GraduatoriaHostDTO`.
- **Nessun Host idoneo (`HI1`, `HI2`):** `200 OK` con `hostIdonei: []`; `ModuloAIClient` **non viene invocato**. Il client segnala all'Operator l'assenza di Host idonei e inibisce la graduatoria e l'invio di proposte.

### `GET /api/v1/matching/richieste/{codice}/host/{idHost}`

Restituisce profilo, alloggio e risposte chiuse alle preferenze dell'Host `{idHost}` associato alla richiesta attiva `{codice}`, previa verifica lato server dell'idoneità strutturale dell'Host rispetto alla richiesta.

- **Autorizzazione:** Operator autenticato (`OPERATOR`).
- **Fonte dati:** `PropostaAbbinamentoService.recuperaDettaglioHostIdoneo(codice, idHost)` (verifica richiesta `{codice}` esistente e `ATTIVA`, Host valido e idoneità strutturale di alloggio, area tramite `MatchingService.corrisponde` e periodo tramite `AlloggioService.coprePeriodo`, quindi delega a `getDettagliGenerali(host)`).
- **Successo:** `200 OK` con `DettaglioHostDTO`.
- **Nota di coerenza con TCS (`TC_GM_1.4`, `TC_GM_1.5`):** la `GET` impedisce l'accesso ai dati di Host non idonei per area/periodo o su richieste non attive (`409 Conflict`), mentre la verifica di disponibilità sopravvenuta (`verificaDisponibilitaParti` per proposte `IN_ATTESA_RISPOSTA` o convivenze `ATTIVA`) resta eseguita su `POST /api/v1/matching/proposte` così da preservare il flusso `IP2`/`IP3`.

### `POST /api/v1/matching/proposte`

Verifica nuovamente lato server lo stato della richiesta (`ATTIVA`), la validità dell'Host, l'idoneità dell'alloggio dell'Host rispetto alla richiesta (presenza alloggio tramite `AlloggioService.recuperaAlloggio`, compatibilità geografica tramite `MatchingService.corrisponde` e copertura temporale tramite `AlloggioService.coprePeriodo`) e la disponibilità attuale di entrambe le parti (`verificaDisponibilitaParti`), quindi registra in modo atomico la nuova proposta di abbinamento.

- **Autorizzazione:** Operator autenticato (`OPERATOR`).
- **Body:** `RichiestaPropostaDTO`.
- **Fonte dati:** `PropostaAbbinamentoService.avviaProposta(codiceRichiesta, idHost, operator)`.
- **Successo:** `201 Created` con `PropostaAbbinamentoDTO`. La richiesta abitativa associata resta nello stato `ATTIVA`.

Esempio:

```http
POST /api/v1/matching/proposte
Content-Type: application/json
Authorization: Bearer <token>

{
  "codiceRichiesta": "RA-2027-0001",
  "idHost": "U-HOST-01"
}
```

---

## Esiti HTTP

| Stato | Significato | Condizione |
|---|---|---|
| `200 OK` | Lettura o ricerca completata | `GET /richieste`, `GET /richieste/{codice}/host-idonei` (anche con `hostIdonei` vuoto) o `GET /richieste/{codice}/host/{idHost}` |
| `201 Created` | Proposta registrata | `POST /proposte` completato con stato `IN_ATTESA_RISPOSTA` ed esiti `IN_ATTESA` |
| `400 Bad Request` | Dati mancanti o non validi | Corpo mancante/non leggibile oppure `codiceRichiesta` / `idHost` vuoti. Corpo `RispostaErroreDTO` |
| `401 Unauthorized` | Autenticazione assente o non valida | Nessun principal autenticato valido |
| `403 Forbidden` | Ruolo non autorizzato | Utente autenticato senza ruolo `OPERATOR` |
| `404 Not Found` | Risorsa non trovata | Richiesta abitativa `{codice}` inesistente oppure `{idHost}` inesistente / non associato a un utente con ruolo `HOST` |
| `409 Conflict` | Conflitto di stato, idoneità o indisponibilità | Messaggi espliciti distinti in `RispostaErroreDTO.messaggio`: (1) richiesta non in stato `ATTIVA` (`SR2`, `TC_GM_1.1`, applicato a `GET /richieste/{codice}/host-idonei`, `GET /richieste/{codice}/host/{idHost}` e `POST /proposte`); (2) Host non disponibile per proposta `IN_ATTESA_RISPOSTA` o convivenza `ATTIVA` (`IP2`, `TC_GM_1.4`, su `POST /proposte`); (3) Guest non disponibile per proposta `IN_ATTESA_RISPOSTA` o convivenza `ATTIVA` (`IP3`, `TC_GM_1.5`, su `POST /proposte`); (4) Host non idoneo per la richiesta selezionata (alloggio assente, area non corrispondente o periodo non coperto, applicato a `GET /richieste/{codice}/host/{idHost}` e `POST /proposte`) |
| `503 Service Unavailable` | Errore del Modulo AI | `ModuloAIException` su chiamata al servizio AI o risposta malformata (`MA2`, `TC_GM_1.6`): nessuna proposta registrata, messaggio che invita l'Operator a riprovare |
| `500 Internal Server Error` | Errore tecnico | Errore di persistenza durante la registrazione della proposta (`ST2`, `TC_GM_1.7`): nessuna proposta registrata né modifica parziale, messaggio che invita a riprovare |

---

## Vincoli architetturali, coordinamento e UI

- **Prevalenza Façade SDD/ODD sul diagramma di analisi RAD:** il sequence diagram `docs/rad/modelli/SD/SD_UC_GM_1_AvvioPropostaAbbinamento.mmd` descrive l'analisi *Boundary–Control–Entity*; in implementazione prevale il pattern **Façade** (`DesignPattern.md` §2.1, `CD_GestioneRichiesteAbitative.puml`, `CD_GestioneMatching.puml`, `CD_GestioneProposte.puml`): `AvvioPropostaAbbinamentoControl` delega esclusivamente ai Service, non costruisce entity e non accede ai repository. `RichiestaAbitativaService.recuperaRichiesta(codice)` è l'unico punto di lettura per codice della richiesta abitativa (usato da `AvvioPropostaAbbinamentoControl` e da `PropostaAbbinamentoService.avviaProposta`, secondo il pattern Façade).
- **Pattern Adapter:** `MatchingService` collabora esclusivamente con `ModuloAIClient`; il collegamento al microservizio `ai-service` avviene tramite `ModuloAIAdapter` secondo `docs/contratti/modulo-ai.md`, senza introdurre dipendenze dal formato JSON del Modulo AI nei Service o nei Control. In `avviaRicercaHost` vengono inviate al `ModuloAIClient` tutte le domande del questionario (`D-01..D-05`) e le risposte di Host e Guest.
- **Garanzia transazionale:** `PropostaAbbinamentoService.avviaProposta(...)` (`@Transactional`) e `PropostaAbbinamentoService.registraProposta(p)` (`Propagation.NOT_SUPPORTED` con `TransactionTemplate(PROPAGATION_REQUIRES_NEW)`) **non si invocano a vicenda** ma condividono una routine privata interna di persistenza basata su `saveAndFlush`; in questo modo si evitano transazioni annidate e salvataggi isolati che possano sopravvivere al rollback dell'avvio, garantendo al contempo che `registraProposta(p)` restituisca `false` su errori SQL senza lasciare salvataggi parziali né sollevare `UnexpectedRollbackException`.
- **Coordinamento con `UC_GM_2` (#47):** `PropostaAbbinamentoService` è condiviso con `UC_GM_2`; nell'ambito di `UC_GM_1` (#46) si implementano solo `individuaHost`, `getDettagliGenerali`, `recuperaDettaglioHostIdoneo`, `verificaDisponibilitaParti`, `avviaProposta` e `registraProposta`. Il base path `/api/v1/matching` è disgiunto dagli endpoint di risposta/convivenza di `UC_GM_2`.
- **Rotte ed etichette UI (`frontend/src/navigazione.js`, `MU_OPERATOR_*`, `TC_GM_1.md`):**
  - `/operator/richieste` → `ElencoRichiesteAbitativeView` (elenco richieste attive con comando «Cerca Host idonei» / «Visualizza dettaglio»).
  - `/operator/richieste/:codice` → `GraduatoriaHostView` (informazioni sulla richiesta, graduatoria decrescente con punteggio visibile, «Visualizza dettaglio», «Invia proposta di abbinamento» e «Torna alle richieste»; in caso di assenza Host idonei, messaggio esplicito senza graduatoria né comando di invio).
  - `/operator/richieste/:codice/host/:idHost` → `DettaglioHostView` (profilo, alloggio, risposte chiuse del questionario, «Invia proposta di abbinamento», «Torna alla graduatoria» mantenendo lo stesso ordinamento per `TC_GM_1.11`, «Torna alle richieste» senza chiamate `POST` per `TC_GM_1.8`).
