# Dataset dimostrativo e di testing

Predisposizione dei dati per l'uso del sistema e per l'esecuzione ripetibile dei test (issue #40). I dati di test riprendono il dataset comune della TCS v1.0.1 ([§2.5](../docs/test/tcs/ImpostazioneTestCase.md)) e del Test Plan ([§6.5](../docs/test/tp/Approccio.md)), con le varianti richieste dalle schede delle cinque suite. Tutti i dati sono fittizi.

## Struttura

```text
backend/
├── scripts/carica-dataset.sh                     popolamento e ripristino con psql (Compose o host)
├── src/main/resources/dataset/demo/              DATASET DIMOSTRATIVO
│   ├── 00_reset.sql                              svuota tutte le tabelle delle entity
│   └── 01_dataset_dimostrativo.sql
├── src/test/resources/dataset/test/              DATASET DI TEST
│   ├── 00_reset.sql                              svuota tutte le tabelle delle entity
│   ├── 01_dataset_comune.sql                     dati comuni a tutte le suite (TCS §2.5)
│   ├── suite/TC_GR_1.sql … TC_GC_1.sql           variante di ciascuna suite
│   └── setup/setup_IP2.sql, setup_IP3.sql, setup_HI3.sql   setup dei test case di TC_GM_1
└── src/test/java/it/unisa/ineed/dataset/
    ├── CaricatoreDataset.java                    helper JUnit per popolare e ripristinare
    └── DatasetIntegrationTest.java               verifica dei dataset su PostgreSQL
```

Gli script contengono solo `TRUNCATE` e `INSERT`/`UPDATE`: lo schema resta quello generato da Hibernate a partire dalle entity (vedi [README](../README.md), «Inizializzazione dello schema PostgreSQL»). Ogni caricamento avviene in un'unica transazione: se uno script fallisce, il database resta com'era.

## Separazione tra dati dimostrativi e dati di test

| | Dataset di test | Dataset dimostrativo |
|---|---|---|
| Scopo | Condizioni iniziali delle suite TCS | Uso e dimostrazione del sistema |
| Percorso | `src/test/resources/dataset/test/` (escluso dall'artefatto di build) | `src/main/resources/dataset/demo/` (mai eseguito automaticamente dall'applicazione) |
| Database | Database di test separato (`ineed_test`, TCS §2.4), o il database dei test JUnit | Database di sviluppo (`ineed`) |
| Persone | Quelle degli scenari RAD | Persone diverse |
| Identificativi utente | `U-GUEST-nn`, `U-HOST-nn`, `U-OP-nn` (fixture TCS) | `U-DEMO-…` |
| Email | `…@test.ineed.example` | `…@demo.ineed.example` |
| Password di tutti gli account | `Test.Ineed2027` | `Demo.Ineed2027` |

### Protezione dei dati di sviluppo e dimostrativi

Tutti gli strumenti di caricamento svuotano le tabelle, per questo verificano il database di destinazione prima di toccare i dati.

- **Database di test.** `CaricatoreDataset` e i comandi `test`, `setup` e `crea-db-test` dello script lavorano solo su un database di test. Il nome deve contenere il segmento `test` separato da `_` o `-` (per esempio `ineed_test` o `ineed-test-2`, ma non `contest`). In alternativa il nome va elencato in `INEED_DATASET_DB_AMMESSI` (nomi separati da virgola), oppure, solo nei test JUnit, nella proprietà di sistema `ineed.dataset.db-ammessi`. In ogni altro caso l'operazione è rifiutata prima di aprire la transazione. `CaricatoreDataset` legge il nome con `select current_database()`, quindi il controllo vale qualunque sia la configurazione del datasource.
- **Dati dimostrativi in un database di test.** Se il database contiene account `U-DEMO-*`, lo script rifiuta `test` e `setup`, e `CaricatoreDataset` rifiuta `ripristinaSuite`, `eseguiSetup` e `svuota`. I dati dimostrativi si sostituiscono o si cancellano solo con le operazioni esplicite `caricaDatasetDimostrativo()` e `rimuoviDatasetDimostrativo()`. `DatasetIntegrationTest` le usa per verificare il dataset dimostrativo e poi ripulire il database.
- **Dati di sviluppo.** Il comando `demo` rifiuta i database di test. Se il database contiene account che non appartengono al dataset dimostrativo, li cancella solo con `demo --conferma`.

Lo script di caricamento rifiuta quindi il dataset dimostrativo sul database di test e il dataset di test sul database di sviluppo. `DatasetIntegrationTest` verifica che nel dataset di test non compaiano identificativi o email dimostrativi. I domini `.example` sono riservati (RFC 2606). Le password sono memorizzate come hash BCrypt compatibili con il `BCryptPasswordEncoder` di `SecurityConfig`.

## Dataset di test

### Utenti (account preconfigurati)

| Ruolo | idUtente – nominativo – email |
|---|---|
| Guest | U-GUEST-01 Marco Rossi `marco.rossi@`, U-GUEST-02 Luca `luca@`, U-GUEST-03 Sara `sara@`, U-GUEST-04 Andrea Neri `andrea.neri@`, U-GUEST-05 Davide Moretti `davide.moretti@`, U-GUEST-06 Elena Conti `elena.conti@` |
| Host | U-HOST-01 Emanuele Russo `emanuele.russo@`, U-HOST-02 Giulia Bianchi `giulia.bianchi@`, U-HOST-03 Marta Verdi `marta.verdi@`, U-HOST-04 Chiara Galli `chiara.galli@`, U-HOST-05 Paolo Ferri `paolo.ferri@` |
| Operator | U-OP-01 Luigi `luigi@`, U-OP-02 Jean Claude `jean.claude@` |

Tutte le email terminano con `test.ineed.example`. Aree geografiche, alloggi, richieste, proposte, convivenze, questionario QP-01 (domande D-01…D-05) e le 55 risposte di Host e Guest sono quelli della TCS v1.0.1 §2.5. Sono compresi i record da cui nascono le convivenze: la richiesta storica RA-2026-0001 di Sara e le proposte accettate PA-2026-0001, PA-2027-0001 e PA-2027-0003. La disponibilità di ogni alloggio comprende il periodo delle proposte e delle convivenze che lo riguardano: AL-2026-0001 è disponibile dal 01/03/2026 e AL-2027-0004 dal 01/02/2027.

### Varianti per suite

| Suite | Rispetto al dataset comune | Note |
|---|---|---|
| TC_GR_1 | + AL-2027-0001 | RA-2027-0001 assente: Marco Rossi non ha richieste, proposte o convivenze (SG1) |
| TC_GA_1 | + RA-2027-0001 | AL-2027-0001 assente: Emanuele Russo non ha alloggi |
| TC_GM_1 | + AL-2027-0001, RA-2027-0001 | Host idonei per RA-2027-0001: Emanuele Russo e Paolo Ferri (HI4) |
| TC_GM_2 | + AL-2027-0001, RA-2027-0001, PA-2027-0006 | Ripristinare prima di ogni test case |
| TC_GC_1 | + AL-2027-0001, RA-2027-0001 | CV-2027-0001, CV-2027-0002 ATTIVA; CV-2026-0001 CONCLUSA |

Script di setup di TC_GM_1, da eseguire sul dataset della suite nel punto indicato dalla scheda:

| Script | Test case | Effetto |
|---|---|---|
| `setup_IP2.sql` | TC_GM_1.4 | RA-2027-0006 passa a Milano – Navigli; PA-2027-0009 IN_ATTESA_RISPOSTA tra Emanuele Russo ed Elena Conti |
| `setup_IP3.sql` | TC_GM_1.5 | PA-2027-0010 IN_ATTESA_RISPOSTA tra Paolo Ferri e Marco Rossi |
| `setup_HI3.sql` | TC_GM_1.9 | Fine disponibilità di AL-2027-0005 al 31/05/2027: unico Host idoneo Emanuele Russo |

### Scelte di dettaglio non fissate dalla TCS

- **Nominativi.** Per Luca, Sara, Luigi e Jean Claude gli scenari indicano solo il nome: il cognome è vuoto, così il nominativo mostrato coincide con quello degli oracoli.
- **Identificativi.** Le aree sono `AG-MI-NAVIGLI`, `AG-MI-ISOLA` e `AG-MI-CITTASTUDI`; le risposte sono `R-<idUtente>-<idDomanda>`. Le date di nascita sono fittizie.
- **Opzioni delle domande chiuse.** `Domanda.opzioni` è un array JSON in cui forma maschile e femminile sono voci distinte (es. `"Non fumatore"`, `"Non fumatrice"`): così ogni risposta coincide esattamente con un'opzione ammessa. Per le domande a testo libero l'array è vuoto (`[]`).

## Dataset dimostrativo

Un Operator, cinque Host e cinque Guest, tutti con il questionario compilato. Lo stato di partenza permette di mostrare i cinque casi d'uso:

| Caso d'uso | Situazione pronta |
|---|---|
| UC_GR_1 | Irene Sala (Guest) non ha richieste, proposte o convivenze |
| UC_GA_1 | Silvia Rinaldi (Host) non ha ancora un alloggio |
| UC_GM_1 | Francesca Leone (Operator): RA-2027-0101 di Matteo Colombo ha due Host idonei (Anna Ferraro, Giorgio Testa); RA-2027-0104 di Alessia Fontana nessuno |
| UC_GM_2 | PA-2027-0101 tra Laura Marino e Federica Bruno, in attesa di entrambe le risposte |
| UC_GC_1 | CV-2027-0101 ATTIVA (Franco Greco – Simone Gallo), CV-2026-0101 CONCLUSA (Laura Marino – Alessia Fontana, alloggio AL-2026-0101) |

Account: `<nome>.<cognome>@demo.ineed.example`, password `Demo.Ineed2027`.

## Procedure

### Test JUnit (livelli Service con repository reali, integrazione)

```java
@Autowired DataSource dataSource;

CaricatoreDataset dataset = new CaricatoreDataset(dataSource);
dataset.ripristinaSuite(CaricatoreDataset.SuiteTest.TC_GM_1);   // prima della suite o del test case
dataset.eseguiSetup(CaricatoreDataset.ScriptSetup.IP2);         // solo per TC_GM_1.4
dataset.svuota();                                               // rifiutato se ci sono dati U-DEMO-*
```

Il test richiede PostgreSQL con lo schema generato da Hibernate, come `DatabaseIntegrationTest`: `@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")` e `INEED_DB_TESTS=true`. Il database deve essere di test (vedi «Protezione dei dati di sviluppo e dimostrativi»): in CI è `ineed_test`. `CaricatoreDataset.PASSWORD_TEST` contiene la password in chiaro degli account, da usare nei test di login.

### Stack Docker Compose (test di sistema e dimostrazione)

Lo script legge `POSTGRES_USER` e `POSTGRES_DB` dal file `.env` della root ed esegue `psql` nel container `db`. Il file `.env` non viene eseguito come script shell, ma letto come elenco `CHIAVE=valore`, senza espansioni né sostituzioni di comandi. Sono ammessi commenti, il prefisso `export` e i valori tra apici; le altre chiavi, compresi i segreti, sono ignorate. Le variabili già presenti nell'ambiente hanno la precedenza, come in Docker Compose. Con `INEED_DB_MODE=locale` usa invece il `psql` dell'host e le variabili `PGHOST`, `PGPORT`, `PGUSER` e `PGPASSWORD`.

```bash
# Dataset dimostrativo nel database di sviluppo (lo schema deve esistere: avvio del backend con JPA_DDL_AUTO=update)
backend/scripts/carica-dataset.sh demo
# Se il database contiene dati di sviluppo, il caricamento li cancella solo con conferma esplicita
backend/scripts/carica-dataset.sh demo --conferma

# Database di test separato, con utente applicativo non amministratore (una sola volta)
INEED_TEST_DB_PASSWORD=<password-locale> backend/scripts/carica-dataset.sh crea-db-test
# ... avvio del backend su ineed_test con JPA_DDL_AUTO=update per creare lo schema ...

# Prima di ogni suite (e prima dei test case che lo richiedono)
backend/scripts/carica-dataset.sh test TC_GM_2
# Setup dei singoli test case di TC_GM_1
backend/scripts/carica-dataset.sh setup IP2
```

Il caricamento svuota il database di destinazione. Le procedure di guasto della TCS (`REVOKE INSERT/UPDATE … FROM ineed_test`) si eseguono come amministratore `POSTGRES_USER` e vanno annullate con il `GRANT` corrispondente prima del ripristino successivo.

## Verifica

`DatasetIntegrationTest` (eseguito con `INEED_DB_TESTS=true`, come nella CI) controlla quanto segue.

- **Popolamento.** Per ogni suite: utenti per ruolo, aree, questionario, cinque risposte per ogni Host e Guest e nessuna per gli Operator.
- **Integrità.** Risposte chiuse tra le opzioni ammesse; ruoli coerenti con le associazioni; periodi validi; stato della proposta coerente con gli esiti; convivenze nate da una proposta accettata delle stesse parti sull'alloggio dell'Host; proposte e convivenze nell'area e nel periodo di disponibilità dell'alloggio (RF_GM_1); al più una richiesta attiva per Guest; password BCrypt valide ed email fittizie univoche.
- **Precondizioni delle suite.** Quelle delle schede TC_GR_1, TC_GA_1, TC_GM_1 (con HI1, HI2, HI4 e i setup IP2, IP3, HI3), TC_GM_2 (comprese le risposte chiuse mostrate negli oracoli di TC_GM_1.10, TC_GM_2.4, TC_GM_2.7 e TC_GM_2.9, e le risposte libere inviate al Modulo AI) e TC_GC_1 (filtri di `findByFiltri`, compreso l'elenco vuoto di SC_GC_2, e proposte di origine delle convivenze).
- **Ripristino.** Dopo modifiche ai dati, il ripristino riporta ogni suite all'impronta iniziale (MD5 per tabella), indipendentemente dalla suite caricata prima. Uno script non valido non lascia popolamenti parziali.
- **Dataset dimostrativo.** Completezza, situazioni dei cinque casi d'uso e separazione dai dati di test.

`CaricatoreDatasetTest` gira sempre, anche senza PostgreSQL. Verifica:
- i nomi di database ammessi e rifiutati, e l'elenco esplicito;
- che su un database di sviluppo l'helper si fermi senza aprire la transazione né eseguire script;
- che su un database di test con account dimostrativi reset, setup e svuotamento siano rifiutati;
- che la rimozione esplicita dei dati dimostrativi funzioni.

Su PostgreSQL, `DatasetIntegrationTest` verifica che con il dataset dimostrativo caricato le operazioni sul dataset di test vengano rifiutate e i dati restino invariati, con la stessa impronta MD5 per tabella.

## Punti da verificare con il team

1. **Collegamento del backend Compose al database di test.** `compose.yml` collega `backend-api` con `POSTGRES_USER`, che nell'immagine ufficiale è superutente: su di esso le `REVOKE` delle procedure ST2 non hanno effetto. Per i test di sistema il backend deve usare l'utente non amministratore `ineed_test` (creato da `crea-db-test`). Collegare `backend-api` a quell'utente richiede una modifica della configurazione Compose, da decidere e gestire dal team.
