# Contratto REST — UC_GA_1: Registrazione alloggio

## Informazioni generali

- **Base path:** `/api/v1/abitazione`
- **Caso d'uso:** UC_GA_1 — Registrazione alloggio
- **Ruolo autorizzato:** `HOST`
- **Autenticazione:** richiesta su tutti gli endpoint tramite sessione/token JWT gestito dall'applicazione.
- **Identità dell'Host:** ricavata esclusivamente dal principal autenticato; non è accettato alcun identificativo utente nel payload.
- **Formato:** JSON (`application/json`); le date sono stringhe ISO-8601 nel formato `YYYY-MM-DD`.

Tutti gli endpoint sono protetti lato backend per il ruolo Host. Le risposte di errore usano il formato comune `RispostaErroreDTO` (`stato`, `errore`, `messaggio`, `percorso`, `istante`) e non introducono un envelope specifico per UC_GA_1, neppure per gli errori `400`. Il campo `messaggio` è quello mostrato nell'area messaggi del client.

## DTO

### `AreaGeograficaDTO`

```json
{
  "idArea": "area-001",
  "citta": "Milano",
  "zona": "Navigli"
}
```

- `idArea`: identificativo dell'area.
- `citta`: città.
- `zona`: zona o quartiere.

Il client raggruppa le aree per città e filtra le zone in base alla città selezionata.

### `RichiestaAlloggioDTO` (payload del POST)

```json
{
  "idArea": "area-001",
  "indirizzo": "Via Ripa di Porta Ticinese 25",
  "tipologia": "Stanza singola in appartamento condiviso",
  "dataInizioDisponibilita": "2027-02-01",
  "dataFineDisponibilita": "2027-06-30"
}
```

- `idArea`: obbligatorio e non vuoto; identificativo di un'area esistente.
- `indirizzo`: obbligatorio e non vuoto.
- `tipologia`: obbligatoria; una tra:
  - `Stanza singola in appartamento condiviso`
  - `Stanza doppia in appartamento condiviso`
  - `Appartamento intero`
- `dataInizioDisponibilita`: obbligatoria.
- `dataFineDisponibilita`: obbligatoria e successiva a `dataInizioDisponibilita`.

L'Host non è incluso nel payload: viene associato all'alloggio dal principal autenticato.

### `AlloggioDTO`

```json
{
  "codice": "AL-2026-0001",
  "indirizzo": "Via Ripa di Porta Ticinese 25",
  "tipologia": "Stanza singola in appartamento condiviso",
  "dataInizioDisponibilita": "2027-02-01",
  "dataFineDisponibilita": "2027-06-30",
  "stato": "DISPONIBILE",
  "idArea": "area-001",
  "citta": "Milano",
  "zona": "Navigli"
}
```

- `codice`: assegnato dal sistema nel formato `AL-AAAA-NNNN`, con `AAAA` anno di registrazione e `NNNN` progressivo a 4 cifre (primo progressivo libero per quell'anno).
- `stato`: alla creazione è `DISPONIBILE`.

## Endpoint

### `GET /aree`

Elenco delle aree geografiche per i menu Città e Zona.

- **Autorizzazione:** Host autenticato.
- **Successo:** `200 OK`, array di `AreaGeograficaDTO`.

### `GET /`

Alloggio associato all'Host autenticato.

- **Autorizzazione:** Host autenticato.
- **Successo:** `200 OK` con `AlloggioDTO`; `204 No Content` se l'Host non ha ancora registrato un alloggio (il client mostra «Non hai ancora inserito un'abitazione» e non usa dati alternativi).
- **Fonte dati:** `AlloggioService.recuperaAlloggio`, che legge solo dal repository.

### `POST /`

Registra l'alloggio dell'Host autenticato.

- **Autorizzazione:** Host autenticato.
- **Body:** `RichiestaAlloggioDTO`.
- **Successo:** `201 Created` con `AlloggioDTO` dell'alloggio appena registrato, restituito direttamente dal Service senza una seconda lettura.

Esempio:

```http
POST /api/v1/abitazione
Content-Type: application/json
Authorization: Bearer <token>
```

## Esiti HTTP

| Stato | Significato | Condizione |
|---|---|---|
| `200 OK` | Lettura completata | `GET /aree` o `GET /` con alloggio presente |
| `201 Created` | Alloggio registrato | `POST /` completato |
| `204 No Content` | Nessun alloggio | `GET /` per Host senza alloggio |
| `400 Bad Request` | Dati mancanti o non validi | Campo obbligatorio mancante, tipologia non ammessa, area inesistente, data di fine uguale o precedente all'inizio. Corpo `RispostaErroreDTO`, `messaggio` con i campi da correggere |
| `401 Unauthorized` | Autenticazione assente o non valida | Nessun principal autenticato valido |
| `403 Forbidden` | Ruolo non autorizzato | Utente autenticato senza ruolo Host |
| `409 Conflict` | Alloggio già presente | L'Host possiede già un alloggio (vincolo 0..1) |
| `500 Internal Server Error` | Errore tecnico | Salvataggio non riuscito. Nessun alloggio viene registrato né associato all'Host; il `messaggio` invita a riprovare |

## Vincoli e responsabilità

- La creazione dell'entity `Alloggio`, la verifica dei dati, la generazione del codice e la registrazione sono responsabilità di `AlloggioService`. Il Control gestisce HTTP, autorizzazione e mapping dei DTO; non crea entity né accede ai repository.
- Le aree per i menu sono fornite da `AlloggioService.recuperaAree()`.
- Un errore di validazione o di persistenza non lascia registrazioni parziali né conferme ingannevoli.
- L'annullamento della compilazione e la validazione lato client non producono chiamate `POST`.
- Non è previsto un endpoint per modificare o annullare un alloggio già registrato.
- Operazione condivisa con il matching: `AlloggioService.coprePeriodo(a, inizio, fine)`, vera se `inizio <= fine`, `dataInizioDisponibilita <= inizio` e `fine <= dataFineDisponibilita`, estremi inclusi, indipendentemente dallo stato. Un intervallo richiesto invertito (`fine` prima di `inizio`) restituisce falso. Firme di `registraAlloggio`, `recuperaAlloggio` e `coprePeriodo` invariate.
