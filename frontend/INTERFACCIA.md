# Struttura comune dell'interfaccia (frontend)

Layout, navigazione per ruolo, routing, stato di accesso e integrazione con le API, comuni ai cinque casi d'uso dell'MVP (issue #42). Riferimenti: mockup `docs/rad/modelli/MU/`, navigational path `docs/rad/modelli/NP/`, oggetti boundary in `docs/rad/ObjectModel.md`. Per il backend vedi [backend/AUTENTICAZIONE.md](../backend/AUTENTICAZIONE.md).

## Struttura

```text
src/
├── App.jsx                         routing: /login, /guest, /host, /operator e viste dei cinque UC
├── navigazione.js                  menu, home e sezioni UC di ogni ruolo
├── components/
│   ├── AutenticazioneProvider.jsx  stato di accesso condiviso
│   ├── RottaProtetta.jsx           accesso richiesto e ruolo dell'area
│   ├── Layout.jsx                  barra laterale e contenuto (mockup)
│   ├── IconaSezione.jsx            icone SVG per menu e card di navigazione
│   ├── AreaMessaggi.jsx            area messaggi comune (RNF_U_2)
│   └── Caricamento.jsx
├── hooks/useAutenticazione.js      { stato, utente, accedi, esci }
├── utils/formattazione.js          helper condivisi per badge e classi di stato
├── pages/
│   ├── LoginPage.jsx               accesso con email e password (RF_GU_3)
│   ├── HomePage.jsx                Home Guest / Host / Operator
│   ├── AccessoNegatoPage.jsx
│   ├── SezioneInPreparazione.jsx   segnaposto generico di fallback
│   ├── RichiesteAbitativeView.jsx  elenco richieste del Guest (UC_GR_1)
│   ├── RichiestaAbitativaForm.jsx  creazione richiesta abitativa (UC_GR_1)
│   ├── AbitazioneView.jsx          consultazione abitazione dell'Host (UC_GA_1)
│   ├── AlloggioForm.jsx             inserimento abitazione dell'Host (UC_GA_1)
│   ├── ElencoRichiesteAbitativeView.jsx  elenco richieste attive (UC_GM_1)
│   ├── GraduatoriaHostView.jsx      graduatoria Host compatibili (UC_GM_1)
│   ├── DettaglioHostView.jsx        dettaglio Host e avvio proposta (UC_GM_1)
│   ├── ProposteAbbinamentoView.jsx  elenco proposte ricevute (UC_GM_2)
│   ├── DettaglioPropostaView.jsx    dettaglio e risposta proposta (UC_GM_2)
│   ├── ConvivenzeView.jsx           elenco e filtri convivenze (UC_GC_1)
│   └── DettaglioConvivenzaView.jsx  dettaglio convivenza (UC_GC_1)
└── services/
    ├── apiClient.js                client REST comune
    ├── autenticazioneService.js
    ├── sessione.js                 token e utente in sessionStorage
    ├── richiesteAbitativeService.js
    ├── abitazioneService.js
    ├── matchingService.js
    ├── proposteAbbinamentoService.js
    └── convivenzeService.js
```

## Navigazione per ruolo

| Ruolo | Home | Voci del menu (mockup) |
|---|---|---|
| Guest | `/guest` («Home Guest») | Home, Le mie richieste, Proposte di abbinamento |
| Host | `/host` («Home Host») | Home, La mia abitazione, Proposte di abbinamento |
| Operator | `/operator` («Home Operator») | Home, Richieste abitative, Convivenze |

In fondo alla barra laterale compaiono il ruolo, come nei mockup, il nominativo e il comando **Esci** (RF_GU_4). Le schede TCS chiamano «Dashboard Guest/Host/Operator» la pagina che i mockup e l'interfaccia chiamano «Home Guest/Host/Operator». Secondo la TCS §2.3, nei selettori Selenium si usano le etichette implementate.

## Punti di integrazione dei cinque UC

Le sezioni sono elencate in `SEZIONI` di `navigazione.js`. Ognuna ha la propria route protetta in `App.jsx` e monta la corrispondente vista UC implementata (con `SezioneInPreparazione` mantenuto come componente segnaposto generico).

| Ruolo | Percorso | Pagina (mockup) | UC | Boundary RAD |
|---|---|---|---|---|
| Guest | `/guest/richieste` | Le mie richieste abitative | UC_GR_1 | RichiesteAbitativeView |
| Guest | `/guest/richieste/nuova` | Crea richiesta abitativa | UC_GR_1 | RichiestaAbitativaForm |
| Guest | `/guest/proposte` | Proposte di abbinamento | UC_GM_2 | ProposteAbbinamentoView |
| Guest | `/guest/proposte/:codice` | Dettaglio proposta di abbinamento | UC_GM_2 | DettaglioPropostaView |
| Host | `/host/abitazione` | La mia abitazione | UC_GA_1 | AbitazioneView |
| Host | `/host/abitazione/nuova` | Inserisci abitazione | UC_GA_1 | AlloggioForm |
| Host | `/host/proposte` | Proposte di abbinamento | UC_GM_2 | ProposteAbbinamentoView |
| Host | `/host/proposte/:codice` | Dettaglio proposta di abbinamento | UC_GM_2 | DettaglioPropostaView |
| Operator | `/operator/richieste` | Richieste abitative | UC_GM_1 | ElencoRichiesteAbitativeView |
| Operator | `/operator/richieste/:codice` | Dettaglio richiesta abitativa | UC_GM_1 | GraduatoriaHostView |
| Operator | `/operator/richieste/:codice/host/:idHost` | Dettaglio Host | UC_GM_1 | DettaglioHostView |
| Operator | `/operator/convivenze` | Convivenze | UC_GC_1 | ConvivenzeView |
| Operator | `/operator/convivenze/:codice` | Dettaglio convivenza | UC_GC_1 | DettaglioConvivenzaView |

Per integrare una schermata, l'Issue dell'UC deve:

1. creare la pagina in `src/pages/` con il nome del boundary, per esempio `RichiesteAbitativeView.jsx`;
2. associarla alla sezione in `App.jsx` al posto di `SezioneInPreparazione`, senza cambiare il percorso;
3. creare le chiamate REST in un modulo di `src/services/`, per esempio `richiesteAbitativeService.js`, che usa `apiClient`;
4. mostrare gli esiti con `AreaMessaggi` e i messaggi del backend con `messaggioErrore(errore, predefinito)`.

## Stato di accesso e API

- `useAutenticazione()` restituisce l'utente autenticato (`idUtente`, `nome`, `cognome`, `email`, `ruolo`) e le azioni `accedi` ed `esci`. Le pagine non leggono e non salvano il token.
- `apiClient` aggiunge l'header `Authorization: Bearer <token>` a ogni richiesta. Su una risposta **401**, per esempio con token scaduto o revocato, chiude la sessione e riporta al login. Le risposte **403** e gli altri errori restano alla pagina, che li mostra nell'area messaggi.
- All'avvio, se nel browser c'è un token, il provider lo verifica con `GET /auth/utente`: ruolo e dati dell'utente vengono sempre dal server.
- Il token è conservato in `sessionStorage`, che si svuota alla chiusura della scheda.
- `RottaProtetta` reindirizza al login chi non ha effettuato l'accesso e mostra «Accesso non consentito» a chi ha un altro ruolo. Questo controllo serve solo alla navigazione: la protezione dei dati resta affidata al backend (403 e 401).

## Test

Comandi: `npm run test:ci` e `npm run test:coverage`.

- `src/__tests__/accesso.test.jsx`:
  - login corretto, errato e con campi vuoti;
  - ritorno alla sezione richiesta dopo il login;
  - uscita;
  - token non più valido;
  - home e menu dei tre ruoli;
  - aree protette e accesso negato tra ruoli;
  - punti di integrazione dei cinque UC.
- `src/__tests__/apiClient.test.js`: header Authorization, gestione del 401 (anche quando va ignorata) ed estrazione dei messaggi di errore.
