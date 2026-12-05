# Accesso utente e autorizzazioni (backend)

Sottosistema Autenticazione (SDD §3.2) per gli account preconfigurati: login e logout (RF_GU_3, RF_GU_4), identificazione dell'utente, token JWT e controllo degli accessi per ruolo (RNF_A_1, DG_2). Issue #42.

## Decisione: accesso dimostrativo con form email e password

L'accesso dimostrativo avviene con un **form di login (email e password)** sugli account già presenti nel database (dataset di test e dimostrativo, issue #40). Non si usa la selezione di un account da un elenco. Motivi:

- **ODD.** È la modalità prevista da `CD_Autenticazione` (`login(email, password): String`). La selezione di un account richiederebbe un'operazione diversa, quindi uno scostamento dai modelli.
- **TCS.** Il login con JWT valido è la precondizione di tutte le suite (TCS §2.4); i test di sistema lo eseguono con le credenziali del dataset.
- **Controlli lato server.** Il server verifica sempre le credenziali, come per un sistema reale. Nessun account è accessibile senza password.

Gli account e le password sono quelli documentati in [DATASET.md](DATASET.md): `Test.Ineed2027` per il dataset di test, `Demo.Ineed2027` per quello dimostrativo.

## Componenti

| Classe | Package | Ruolo |
|---|---|---|
| `AutenticazioneService` | `autenticazione` | Façade del sottosistema, con le operazioni del Class Diagram ODD |
| `AutenticazioneControl` | `autenticazione` | API REST `/api/v1/auth` |
| `FiltroAutenticazioneJwt` | `autenticazione` | Legge il token dall'header e autentica la richiesta |
| `ConfigurazioneToken` | `autenticazione` | Chiave di firma e durata dei token |
| `ControlliAccesso` | `autenticazione` | Controlli di ruolo e titolarità per i Service degli UC |
| `RichiestaLoginDTO`, `RispostaLoginDTO`, `UtenteAutenticatoDTO` | `autenticazione` | Contratto JSON delle API |
| `SecurityConfig` | `config` | Catena di Spring Security, stateless |
| `GestoreEccezioniApi`, `GestoreRisposteSicurezza`, `RispostaErroreDTO` | `config` | Risposte di errore JSON comuni |

`AutenticazioneService` espone esattamente le operazioni dell'ODD: `login`, `logout`, `generaToken`, `validaToken`, `getUtenteAutenticato` e `verificaRuolo`. Oltre agli attributi del diagramma (`utenteRegistratoRepository`, `passwordEncoder`) usa due dettagli implementativi privati, che non cambiano l'interfaccia:

- la configurazione del token;
- l'elenco in memoria dei token revocati con il logout.

## API

| Metodo e percorso | Accesso | Risposta |
|---|---|---|
| `POST /api/v1/auth/login` con `{"email", "password"}` | pubblico | 200 `{"token", "tipo": "Bearer", "utente": {...}}`; 401 credenziali errate; 400 campi mancanti |
| `POST /api/v1/auth/logout` | token valido | 204; il token è revocato |
| `GET /api/v1/auth/utente` | token valido | 200 `{"idUtente", "nome", "cognome", "email", "ruolo"}` |

Le password non compaiono mai nelle risposte. In caso di credenziali errate il messaggio è unico («Email o password non corretti.»), così non rivela se l'email esiste.

## Token JWT

- **Trasporto.** Il token viaggia nell'header `Authorization: Bearer <token>`; l'autenticazione è stateless, senza sessione HTTP (SDD §3.3).
- **Contenuto.** Firma HMAC con la chiave `JWT_SECRET`, che deve essere lunga almeno 32 byte. Il token contiene:
  - un identificativo univoco (`jti`);
  - l'emittente `ineed-backend`;
  - l'`idUtente` come soggetto;
  - il ruolo, solo a titolo informativo;
  - le date di emissione e di scadenza.
- **Durata.** Predefinita 8 ore, modificabile con la proprietà `ineed.jwt.durata` in formato ISO-8601, per esempio `PT2H`.
- **Ruolo letto dal database.** A ogni richiesta il backend rilegge l'utente dal database tramite l'`idUtente`. Il ruolo usato per le autorizzazioni è sempre quello persistito, mai quello scritto nel token. Se l'utente viene rimosso, il token non è più accettato.
- **Logout.** Revoca il token: da quel momento è rifiutato con 401. L'elenco dei token revocati è in memoria e si azzera al riavvio. I token emessi prima del riavvio sono comunque legati alla chiave e scadono normalmente.
- **Senza `JWT_SECRET`.** Nei test automatici e nell'avvio locale senza `.env` viene usata una chiave casuale valida solo per il processo corrente, e il log lo segnala. In Docker Compose `JWT_SECRET` è obbligatoria.

## Controlli di accesso (RNF_A_1)

1. **Autenticazione.** Sono pubblici solo l'health e il login. Ogni altro endpoint richiede un token valido: senza token, con token scaduto, revocato, malformato o firmato con un'altra chiave la risposta è **401**.
2. **Ruolo.** Ogni Control degli UC dichiara il ruolo sui propri metodi, per esempio:

   ```java
   @PostMapping("/api/v1/richieste-abitative")
   @PreAuthorize("hasRole('GUEST')")
   public ... registra(@AuthenticationPrincipal UtenteRegistrato guest, ...) { ... }
   ```

   Un utente con un altro ruolo riceve **403**. L'utente autenticato si ottiene con `@AuthenticationPrincipal UtenteRegistrato`.
3. **Titolarità.** Nei Service, che secondo l'ODD applicano il controllo per ruolo (pattern Façade), si usano i metodi di `ControlliAccesso`:
   - `richiediRuolo(autenticazioneService, utente, ruolo)`;
   - `richiediTitolarita(utente, titolare)`, per esempio per verificare che il Guest sia il destinatario della proposta (TC_GM_2.1).

   In caso di esito negativo viene sollevata `AccessDeniedException`, che le API traducono in **403**.

## Errori

Tutti gli errori delle API hanno lo stesso corpo JSON, `RispostaErroreDTO`:

```json
{ "stato": 403, "errore": "Forbidden", "messaggio": "Operazione non consentita per il tuo ruolo.", "percorso": "/api/v1/...", "istante": "..." }
```

Il campo `messaggio` è pensato per l'area messaggi delle schermate (RNF_U_2). Le eccezioni non gestite producono 500 con un messaggio di errore tecnico generico, senza dettagli interni.

## Verifiche

| Test | Livello | Contenuto |
|---|---|---|
| `AutenticazioneServiceTest` | Service (fase 2) | Categorie: email, password, stato del token (valido, firma estranea, scaduto, emittente estraneo, malformato, revocato, assente), utente persistito, ruolo |
| `AutenticazioneControlTest` | Control, MockMvc (fase 5) | Login, logout, utente corrente, 400, 401, assenza della password nelle risposte |
| `ControlliAccessoTest` | Control, MockMvc (fase 5) | Matrice ruolo × area (200 o 403), 401 senza token o con token non valido, titolarità della risorsa |
| `AutenticazioneIntegrationTest` | Integrazione con PostgreSQL (`INEED_DB_TESTS=true`) | Account di test dei tre ruoli, credenziali errate, logout, ruolo letto dai dati persistiti |
