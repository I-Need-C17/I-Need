# Collaudo di sistema (issue #49)

Questa guida descrive l'ambiente e le procedure per eseguire i 44 test case di sistema della TCS (fase 7 della strategia bottom-up, [TP §6.3](../tp/Approccio.md)) e per raccogliere le evidenze da riportare nel [TIR](TIR.md) e nel [TSR](TSR.md). Le specifiche restano quelle approvate: le schede in [`../tcs/tc/`](../tcs/tc/) sono l'oracolo, e una differenza tra scheda e sistema si registra come incident, senza modificare né la scheda né il test.

## 1. Cosa è predisposto

| Elemento | Percorso | Ruolo |
|---|---|---|
| Ambiente di test isolato | [`compose.test.yml`](../../../compose.test.yml), [`test-env/`](../../../test-env/), [`.env.test.example`](../../../.env.test.example) | Stack Compose `ineed-test` con database `ineed_test` separato da sviluppo e dimostrazione ([TP §8.3](../tp/MaterialiTesting.md), [TCS §2.4](../tcs/ImpostazioneTestCase.md)) |
| Dataset e ripristino | `backend/src/test/resources/dataset/test/`, `CaricatoreDataset` (issue #40) | Ripristinati automaticamente prima di ogni test case ([TCS §2.5](../tcs/ImpostazioneTestCase.md)) |
| Test di sistema Selenium WebDriver 4 | `backend/src/test/java/it/unisa/ineed/system/` | Cinque classi con i nomi della «Location» delle schede, un metodo `TC_<suite>_<n>_…` per scheda |
| Profilo Maven `collaudo` | `backend/pom.xml` | Esegue solo i test di sistema; la CI ordinaria li compila ma non li esegue |
| Server HTTP simulato del Modulo AI | `test-env/ai-simulato/server.py` (servizio `ai-simulato`) | Stub della scelta MA2 ([TP §6.4](../tp/Approccio.md), TC_GM_1.6) |
| Intermediario registrante del Modulo AI | `test-env/ai-intermediario/server.py` (servizio `ai-intermediario`, lettura su `127.0.0.1:58000/cattura`) | Il backend raggiunge il Modulo AI reale tramite questo servizio, che inoltra le richieste senza modificarle e registra richiesta e risposta: TC_GM_1.10 verifica così il JSON scambiato (RNF_IN_1) e lo salva in `evidenze/<browser>/TC_GM_1.10-scambi-modulo-ai-<browser>.json` |
| Verifica di completezza degli esiti | `test-env/verifica/verifica_esiti.py` (invocata da `collaudo.sh`) | Controlla per ogni browser report attesi, numero di test per suite, assenza di fallimenti, unico salto previsto (TC_GM_1.6 con il Modulo AI reale) superamento dei 44 test case, esecuzione e superamento dei tre test PR_P1 e 5 misure per frame entro 10 s in `PR_P1.csv`; in caso di discrepanze lo script termina con esito non positivo |
| Modelli di report | [TIR.md](TIR.md), [TSR.md](TSR.md) | Da compilare con gli esiti osservati |

Cypress non è usato. I test di sistema non sono eseguiti dalla CI ordinaria: richiedono lo stack completo e il Modulo AI reale, che la CI non deve scaricare (AGENTS.md).

## 2. Prerequisiti

- Docker e Docker Compose (ultima versione stabile), con almeno 4 GB di RAM disponibili per lo stack.
- Sui Mac con chip Apple il backend di test è eseguito come `linux/amd64`, perché le immagini `eclipse-temurin:17-*-alpine` non esistono per arm64. In Docker Desktop lasciare attiva l'opzione «Use Rosetta for x86_64/amd64 emulation on Apple Silicon» (Settings → General): la prima build del backend è più lenta.
- Java 17 e il Maven Wrapper del backend.
- Google Chrome e Mozilla Firefox, ultima versione stabile (RNF_I_1). Selenium Manager scarica il driver adatto al browser installato, quindi al primo avvio serve l'accesso a Internet.
- Accesso a Internet al primo avvio del servizio AI per scaricare il modello `paraphrase-multilingual-MiniLM-L12-v2` nel volume `hf_model_cache_test`.

## 3. Avvio dell'ambiente di test

Dalla root della repository:

```bash
cp .env.test.example .env.test   # poi valorizzare le password e il segreto JWT
docker compose -f compose.test.yml --env-file .env.test up -d --build --wait
```

L'ambiente è isolato da quello di sviluppo e dimostrazione:

- progetto Compose `ineed-test`, rete `ineed-test-network` e volumi `postgres_test_data` e `hf_model_cache_test`;
- database `ineed_test` con l'utente applicativo `ineed_test`, che non è superutente, così che le revoche dei permessi delle procedure ST2 abbiano effetto; il superutente `ineed_admin` è usato solo dal tester;
- porte su loopback diverse da `compose.yml`: frontend `https://localhost:8443`, PostgreSQL `127.0.0.1:55432`;
- schema generato da Hibernate all'avvio (`JPA_DDL_AUTO=update`, solo nel database di test). Il dataset di test si carica dai test, non all'avvio.

Per ripartire da zero: `docker compose -f compose.test.yml --env-file .env.test down -v`. Senza `-v` il modello resta in cache.

## 4. Esecuzione dei test di sistema

Per eseguire tutto in un passaggio (stack, Chrome, Firefox, procedura MA2, raccolta di report ed evidenze in `collaudo-esiti/<data-ora>/`), dalla root della repository:

```bash
test-env/collaudo.sh
```

I comandi singoli sono i seguenti.

Caricare le variabili di `.env.test` nella shell e lanciare il profilo `collaudo` dalla cartella `backend`:

```bash
set -a; . ./.env.test; set +a
cd backend
./mvnw -B -P collaudo test -Dineed.system.browser=chrome
./mvnw -B -P collaudo test -Dineed.system.browser=firefox
```

Su Windows impostare le stesse variabili d'ambiente (in particolare `INEED_TEST_DB_ADMIN_PASSWORD`) prima di `mvnw.cmd`.

Proprietà disponibili, tutte con un valore predefinito nel profilo:

| Proprietà | Predefinito | Uso |
|---|---|---|
| `ineed.system.browser` | `chrome` | `chrome` o `firefox` (RNF_I_1: eseguire entrambi) |
| `ineed.system.headless` | `true` | `false` per vedere il browser durante l'esecuzione |
| `ineed.system.url` | `https://localhost:8443` | Frontend dello stack di test |
| `ineed.system.db.url` | `jdbc:postgresql://localhost:55432/ineed_test` | Database di test |
| `ineed.system.modulo-ai` | `reale` | `simulato` solo per la procedura MA2 (§4.3) |

Per eseguire una sola suite o un solo test case: `-Dtest=AvvioPropostaSystemTest` oppure `-Dtest='AvvioPropostaSystemTest#TC_GM_1_10*'`.

### 4.1 Preparazione del Modulo AI

Il servizio AI carica il modello alla prima richiesta di compatibilità. Al primo avvio questo include il download del modello e supera il timeout di lettura di `ModuloAIAdapter` (8 secondi): senza preparazione i primi test di TC_GM_1 riceverebbero «Impossibile calcolare la compatibilità». `collaudo.sh` invia perciò una richiesta di compatibilità al servizio prima dei test e attende che il modello sia caricato. Lanciando i comandi a mano, inviare la stessa richiesta (vedi lo script) prima di `mvnw`. Anche le misure PR_P1 si riferiscono quindi al servizio con il modello già caricato: va riportato tra le varianze del TSR.

### 4.2 Procedure automatizzate

Ogni test case:

1. ripristina il dataset della suite (`00_reset.sql`, `01_dataset_comune.sql`, `suite/TC_<suite>.sql`) e i permessi di `ineed_test`;
2. apre un browser nuovo ed esegue il login dell'utente della scheda, che è una precondizione e non oggetto di test;
3. esegue il flusso di eventi con le etichette effettivamente implementate ([TCS §2.3](../tcs/ImpostazioneTestCase.md));
4. verifica l'oracolo, compreso lo stato finale del database con query di sola lettura. Le verifiche sono raccolte con asserzioni «soft», quindi un test fallito elenca tutte le discrepanze osservate, non solo la prima;
5. salva uno screenshot dell'ultima pagina e ripristina i permessi.

Sono automatizzate anche le procedure speciali delle schede:

- **ST2 di salvataggio** (TC_GR_1.6, TC_GA_1.5, TC_GM_1.7, TC_GM_2.3): `REVOKE INSERT/UPDATE … FROM ineed_test` dopo l'apertura della pagina e `GRANT` dopo l'azione;
- **TC_GC_1.2**: `docker compose -f compose.test.yml stop db` prima della consultazione e `start db` alla fine. Il test richiede il comando `docker` nel PATH e attende che il database torni raggiungibile;
- **script di setup** di TC_GM_1 (`setup_IP2.sql`, `setup_IP3.sql`, `setup_HI3.sql`) nel punto indicato dalla scheda;
- **chiamate dirette all'API REST** (TC_GA_1.1, TC_GM_1.1, TC_GM_2.1, TC_GM_2.2): eseguite dal browser con il token JWT della sessione;
- **PR_P1 per RNF_P_1** (metodi `PR_P1_TC_GM_1_9…`, `PR_P1_TC_GM_1_10…`, `PR_P1_TC_GM_1_11…`): 5 misure per frame tra il clic su «Cerca Host idonei» e la comparsa della graduatoria, con il dataset ripristinato prima di ogni ripetizione. I tempi sono in `PR_P1.csv`.

### 4.3 Procedura MA2 (TC_GM_1.6)

TC_GM_1.6 richiede il backend collegato al server simulato. Gli altri frame di TC_GM_1 che calcolano una graduatoria richiedono il Modulo AI reale e vengono saltati in questa configurazione: un test saltato non è superato, va eseguito nell'altra configurazione.

```bash
INEED_TEST_AI_URL=http://ai-simulato:8000 docker compose -f compose.test.yml --env-file .env.test up -d --wait backend-api
cd backend && ./mvnw -B -P collaudo test -Dineed.system.modulo-ai=simulato -Dtest='AvvioPropostaSystemTest#TC_GM_1_6*'
cd .. && docker compose -f compose.test.yml --env-file .env.test up -d --wait backend-api   # ritorno al Modulo AI reale
```

Ripetere i comandi con `-Dineed.system.browser=firefox`.

## 5. Evidenze

| Evidenza | Percorso |
|---|---|
| Esiti JUnit per browser | `backend/target/system-test-reports/<browser>/TEST-*.xml` |
| Screenshot di ogni test case, con l'esito nel nome | `backend/target/system-test-evidenze/<browser>/<Classe>.<metodo>-<SUPERATO\|FALLITO\|SALTATO>.png` |
| Misure PR_P1 | `backend/target/system-test-evidenze/<browser>/PR_P1.csv` |

Nel TIR riportare per ogni test case la revisione collaudata (commit), il browser e i percorsi delle evidenze. `target/` non è versionato: archiviare le evidenze insieme ai report.

## 6. Tracciabilità dei test case ai livelli di test

Legenda: **S** test di unità dei Service (JUnit + Mockito); **I** integrazione con PostgreSQL (`DatabaseIntegrationTest`, `*IntegrationTest`, attivi con `INEED_DB_TESTS=true`); **C** livello Control (MockMvc); **F** test dei componenti React (Vitest); **Sis** test di sistema Selenium. In tutti i livelli il nome del test contiene l'identificativo della scheda.

| Test case | S | I | C | F | Sis |
|---|---|---|---|---|---|
| TC_GR_1.1 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GR_1.2 | ✓ | — | ✓ | — | ✓ |
| TC_GR_1.3 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GR_1.4 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GR_1.5 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GR_1.6 | ✓ | ✓ | ✓ | ✓ | ✓ |
| TC_GR_1.7 | — | — | — | ✓ | ✓ |
| TC_GR_1.8 | ✓ | ✓ | ✓ | ✓ | ✓ |
| TC_GA_1.1 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GA_1.2 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GA_1.3 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GA_1.4 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GA_1.5 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GA_1.6 | — | — | — | ✓ | ✓ |
| TC_GA_1.7 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.1 | ✓ | — | ✓ | — | ✓ |
| TC_GM_1.2 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.3 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.4 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.5 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.6 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.7 | ✓ | ✓ | ✓ | ✓ | ✓ |
| TC_GM_1.8 | — | — | — | ✓ | ✓ |
| TC_GM_1.9 | ✓ | ✓ | ✓ | ✓ | ✓ |
| TC_GM_1.10 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_1.11 | — | — | ✓ | ✓ | ✓ |
| TC_GM_2.1 | ✓ | — | ✓ | — | ✓ |
| TC_GM_2.2 | ✓ | — | ✓ | — | ✓ |
| TC_GM_2.3 | — | ✓ | ✓ | — | ✓ |
| TC_GM_2.4 | ✓ | — | ✓ | — | ✓ |
| TC_GM_2.5 | — | — | — | ✓ | ✓ |
| TC_GM_2.6 | — | — | — | ✓ | ✓ |
| TC_GM_2.7 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_2.8 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GM_2.9 | ✓ | ✓ | ✓ | ✓ | ✓ |
| TC_GM_2.10 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GC_1.1 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GC_1.2 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GC_1.3 | ✓ | — | ✓ | — | ✓ |
| TC_GC_1.4 | ✓ | — | ✓ | — | ✓ |
| TC_GC_1.5 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GC_1.6 | ✓ | — | ✓ | ✓ | ✓ |
| TC_GC_1.7 | ✓ | — | ✓ | — | ✓ |
| TC_GC_1.8 | ✓ | — | ✓ | ✓ | ✓ |

Casi senza test a un livello, e perché:

- **Solo interfaccia** (TC_GR_1.7, TC_GA_1.6, TC_GM_1.8, TC_GM_2.5, TC_GM_2.6): annullamenti e ritorni senza chiamate al backend; non c'è un punto di ingresso Service o Control da esercitare.
- **TC_GM_1.11 a livello di Service**: la scelta PG2 riguarda la posizione nella graduatoria mostrata; `avviaProposta` non dipende dalla posizione e il caso è equivalente a TC_GM_1.9, quindi non si duplica il test.
- **TC_GM_2.3 a livello di Service**: `accetta` gestisce l'errore di persistenza marcando la transazione per il rollback, che esiste solo con il proxy transazionale. Il frame è verificato con repository reali su PostgreSQL (`DatabaseIntegrationTest`, atomicità) e al livello Control.

## 7. Verifiche non automatizzate

- **Contenuto della richiesta JSON al Modulo AI reale** (oracolo di TC_GM_1.10 nella fase 6): non è più una verifica manuale. L'intermediario `ai-intermediario` registra gli scambi e TC_GM_1.10 controlla endpoint, domande D-01–D-05, risposte di Marco Rossi e dei due Host confrontate con il database, punteggio di ogni risposta e coerenza dell'ordine mostrato. Lo scambio è salvato tra le evidenze. L'intermediario aggiunge solo un inoltro sulla rete interna, trascurabile rispetto ai tempi di PR_P1.
- **Etichette e testi dei passi** che la TCS indica nel flusso di eventi e non nell'oracolo: per §2.3 una differenza si registra come incident di gravità bassa, i test non la verificano. L'analisi del codice ne ha già individuate alcune (§8).
- **Regressione** ([TP §7.2](../tp/SospensioneRipresa.md)): dopo una correzione rieseguire il test case, l'intera suite e le suite che usano la componente modificata.

## 8. Discrepanze individuate dall'analisi del codice

L'analisi statica del codice frontend e backend, confrontato con gli oracoli, prevede gli esiti seguenti. Vanno confermati dall'esecuzione. Se si confermano, si registrano come incident nel TIR, con la gravità di [TP §5.3](../tp/CriteriPassFail.md) decisa dal team, e si correggono con Issue/PR dedicate. Non si adatta la scheda o il test.

| Test case | Oracolo o passo della TCS | Comportamento implementato | Effetto sul test |
|---|---|---|---|
| TC_GR_1.4 | Messaggio «Impossibile creare la richiesta: la data di fine permanenza deve essere successiva alla data di inizio permanenza. Correggi le date e riprova.» | In cima al modulo: «Selezionare città e zona e inserire entrambe le date.»; sotto i campi: «La data di fine deve essere successiva alla data di inizio.» | Corretto nel commit `8861f6a`; superato su Firefox nella prima esecuzione del 04/12/2026 |
| TC_GR_1.5 | Messaggio con «… la data di fine permanenza deve essere successiva alla data di inizio permanenza …» | Stessi messaggi di TC_GR_1.4 | Corretto nel commit `8861f6a`; superato su Firefox nella prima esecuzione del 04/12/2026 |
| TC_GR_1.7 | «Non hai ancora inserito richieste abitative» | «Non hai ancora presentato richieste abitative.» | Corretto nel commit `8861f6a`; superato su Firefox nella prima esecuzione del 04/12/2026 |
| TC_GM_1.10 | Il dettaglio Host mostra anche i «fattori di compatibilità» | `DettaglioHostView` mostrava profilo, alloggio e preferenze, nessun fattore di compatibilità. Decisione del team, approvata dal TM Matteo Marotta (MM) il 04/12/2026: il dettaglio mostra il punteggio di compatibilità calcolato per la graduatoria e la posizione dell'Host (riquadro «Compatibilità con la richiesta») | Corretto in `a652a86`; superato su Chrome e Firefox nelle esecuzioni `20261204-183632` (revisione `a41623a`) e `20261204-190534` (revisione `85c535d`) |
| TC_GC_1.2 | Con il database arrestato: messaggio di errore e invito a riprovare | Il filtro JWT carica l'utente dal database a ogni richiesta: con il database arrestato l'esito (errore 500 o 401 con ritorno al login) va osservato | Osservato il 04/12/2026: «Impossibile caricare le convivenze. Riprova più tardi.» senza tabella; superato |
| Etichette (§2.3) — voci risolte | «Data di inizio/fine permanenza» (UC_GR_1); «Data di inizio/fine disponibilità» (UC_GA_1) | Corrette rispettivamente in PR `#88` (`099f718`) e PR `#83` (`c03f530`): etichette complete e accentate presenti e verificate il 05/12/2026 | Risolte; verificate anche dai selettori `accesso.test.jsx` e `abitazione.test.jsx` |
| Etichette (§2.3) — conformità ai mockup RAD | «Torna alle proposte» (UC_GM_2); «Dashboard Guest/Host/Operator» | «Torna all’elenco» (`UC_GM_2` flusso 5.c, `UI_GUEST`, `UI_HOST`); «Home Guest/Host/Operator» (`UI_GUEST`, `UI_HOST`, `UI_OPERATOR`, `INTERFACCIA.md`) | Verificate il 05/12/2026: conformi ai mockup RAD (non costituiscono difetto) |
| Etichette (§2.3) — residua | «Elenco convivenze» (`SC_GC_1`, `UC_GC_1`, `TC_GC_1`) | Titolo pagina `Convivenze` (voce menu RAD `UI_OPERATOR`), `<section aria-label="Elenco convivenze">` | Verificata il 05/12/2026: registrata come INC-05 di gravità bassa accettata (TIR §2, TSR §8) |
| TC_GM_2.5, TC_GM_2.10 (passo 3) | «Sei sicuro di voler rifiutare la proposta PA-2027-0005 dell'Host Giulia Bianchi?» | Allineata in PR `#88` (`099f718`): «Sei sicuro di voler rifiutare la proposta PA-2027-0005 dell'Host Giulia Bianchi?» | Risolta; verificata in `proposteAbbinamento.test.jsx` e nel collaudo del 05/12/2026 |
| TC_GM_2.9 (precondizione) | La «Dashboard Guest» mostra «1 proposta in attesa di risposta» | La Home Guest mostra i collegamenti alle sezioni, in conformità al mockup `UI_GUEST.md` | Verificata il 05/12/2026: conforme al mockup RAD |

## 9. Criterio di completamento

Il collaudo è completo quando valgono tutte le condizioni di [TP §5.4](../tp/CriteriPassFail.md) per entrambi i browser:

- 44 test case eseguiti e superati;
- PR_P1 superata per TC_GM_1.9, 1.10 e 1.11;
- nessun incident aperto di gravità bloccante, alta o media;
- regressione eseguita dopo l'ultima correzione;
- CI ordinaria positiva e Quality Gate SonarQube Cloud superato sulla revisione finale (RNF_S_2, consultivo per il merge secondo la #35).

Le responsabilità sono quelle di [TP §10.1](../tp/PianificazioneTesting.md): ogni suite è assegnata a un Team Member diverso dall'autore del caso d'uso, che controlla esiti ed evidenze; l'esecuzione automatizzata con `test-env/collaudo.sh` può essere avviata da un solo Team Member per tutte le suite; il TSR è redatto da LB e approvato dai PM.
