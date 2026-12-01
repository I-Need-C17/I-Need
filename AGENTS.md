# I-Need — Team C17

## Contesto

Progetto universitario GPS/IS dell'Università di Salerno per la coabitazione solidale. Host offre uno spazio abitativo, Guest cerca una sistemazione e Operator supervisiona abbinamenti e convivenze; rispettare anche gli altri attori e generalizzazioni definiti nel RAD. Usare soltanto dati fittizi. La documentazione versionata in [docs/](docs/) è la baseline del progetto: consultare gli artefatti pertinenti, non inventare requisiti.
Il perimetro implementativo dell'MVP è limitato ai cinque casi d'uso UC_GR_1, UC_GA_1, UC_GM_1, UC_GM_2 e UC_GC_1, alla gestione semplificata dell'accesso utente mediante account preconfigurati e alle componenti trasversali strettamente necessarie. Gli altri requisiti del RAD non costituiscono attività implementative autorizzate per questa versione.

## Ruoli e autorizzazioni

- PM e TM con Write possono aprire Issue, assegnare responsabili e avviare gli agenti. La label `fase:implementazione` applicata dopo il piano costituisce autorizzazione esplicita.
- Il Tester deriva i test dalle specifiche, l'Implementatore non modifica test. Il Revisore AI è consultivo, non può approvare una PR.
- Una persona Write diversa dall'autore e dai responsabili del task verifica e approva il commit corrente. Merge manuale con CI positiva e review indipendente. Mai push diretto su main o auto-merge.

## Stack, architettura e comandi

- Client Layer: SPA React 18 (`^18.3.1`), JavaScript, Vite 6, Bootstrap 5 (`^5.3.5`), React Router 7 (`^7.18.7`), Axios (`^1.9.0`), package manager `npm` con `frontend/package-lock.json`; componenti Boundary coerenti con mockup e navigazione RAD. Test con Vitest (`frontend/vitest.config.js`), Testing Library e `@vitest/coverage-v8` (`npm run test:ci`, `npm run test:coverage`).
- Business Layer: Java 17 (target), Spring Boot `3.4.5`, Maven con Maven Wrapper (`backend/mvnw`, `backend/mvnw.cmd`), Spring Security, JJWT `0.12.6`, Spring Data JPA/Hibernate, Validation, Actuator, JaCoCo `0.8.12`; Control REST/JSON (API sotto `/api/v1/`), Service per logica applicativa. Package radice: `it.unisa.ineed`.
- Data Layer: Spring Data JPA/Hibernate; repository ed entity; PostgreSQL 15 (`postgres:15-alpine`) accessibile dal Data Layer, non dal frontend o dal modulo AI. Test tecnico DB: `DatabaseIntegrationTest` abilitato con `INEED_DB_TESTS=true`.
- Modulo AI separato: Python `3.11+` (`python:3.11-slim`), FastAPI `0.115.12`, Uvicorn `0.34.2`, Pydantic `2.11.3`, scikit-learn `1.6.1`, sentence-transformers `4.1.0` e modello `sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2` (cache `HF_HOME`), dipendenze in `ai-service/requirements.txt` e `ai-service/requirements-dev.txt`, test con `pytest` e `pytest-cov` (`ai-service/pyproject.toml`). Riceve dati JSON dal backend, non accede direttamente a PostgreSQL.
- Deployment SDD riprodotto esclusivamente in locale per consegna e collaudo universitari: `compose.yml` (più `compose.dev.yml` opzionale per accesso diretto ai servizi durante lo sviluppo) con `frontend-web` (Nginx/HTTPS su `nginx:alpine`), `backend-api` (`eclipse-temurin:17-jre-alpine`), `ai-service` (`python:3.11-slim`) e `db` (`postgres:15-alpine`) su rete interna `ineed-network`, volumi persistenti `postgres_data` e `hf_model_cache`, template variabili `.env.example` (segreti da valorizzare esplicitamente, porte del frontend su loopback); nel deployment locale standard solo il reverse proxy è accessibile dall'host, tramite HTTPS con certificato self-signed. Non è prevista una VPS pubblica. Rispettare i contratti e le responsabilità del deployment approvato.

I manifest, lockfile, configurazioni e comandi applicativi di build, test e coverage sono documentati in [README.md](README.md) (report JUnit in `backend/target/surefire-reports/TEST-*.xml`, `backend/target/failsafe-reports/TEST-*.xml`, `frontend/test-results/junit.xml`, `ai-service/test-results/junit.xml`; report coverage in `backend/target/site/jacoco/jacoco.xml`, `frontend/coverage/lcov.info`, `ai-service/coverage.xml`). Non importare versioni o dipendenze da altri progetti. La CI ordinaria esegue build/test/coverage dei tre componenti e PostgreSQL, oltre ai controlli strutturali. Le verifiche Docker Compose, inferenza CPU reale e cache del modello sono locali, a cura dei Team Member quando pertinenti alle modifiche, prima del push; riportare comandi ed esiti nella PR. Il workflow SonarQube Cloud separato analizza il commit e gli artifact della stessa CI ordinaria riuscita (`push` o `workflow_dispatch`, inclusi i commit agentici); esclude le precedenti run `CI-EXTENDED` e la CI finale su review, e non è un check obbligatorio. Non dichiarare verifiche non svolte.

## Struttura e fonti

- `backend/`, `frontend/`, `ai-service/`: componenti applicativi. Creare solo i file necessari al task autorizzato.
- `docs/rad/`: requisiti, attori, scenari, UC, UI e modelli RAD.
- `docs/sdd/`: architettura, sottosistemi, persistenza, deployment e Class Diagram ristrutturato.
- `docs/odd/`: Class Diagram di sottosistema e Design Pattern.
- `docs/test/`: Category Partition, Test Frame, Test Case e altre specifiche di testing quando disponibili.
- `docs/contratti/`: contratti e interfacce approvati.
- `.github/agents/`: quattro profili Copilot. Il runner include nel prompt AGENTS.md e il profilo approvato.

Non spostare, rinominare, riscrivere o eliminare gli artefatti progettuali. I PM caricano ODD e diagrammi; i TM gestiscono manualmente Category Partition, Test Frame e Test Case. Gli agenti consultano queste fonti, non le modificano. Le modifiche alle regole del workflow sono umane.

## Convenzioni di implementazione

Usare esattamente nomi, ID, tipi, firme, attributi, operazioni e responsabilità dei modelli approvati; il Class Diagram ristrutturato SDD e i Class Diagram ODD definiscono il riferimento per il codice. Verificare Sequence Diagram, UC, contratti e pattern applicabili. Segnalare incoerenze al team, non correggere autonomamente le specifiche.

I sottosistemi funzionali del SDD sono Autenticazione, Gestione richieste abitative, Gestione abitazione, Gestione matching, Gestione proposte e Gestione convivenza; Interfacciamento dati persistenti è trasversale, Modulo AI è separato, Storage è PostgreSQL.

- Java: package in minuscolo, classi/interfacce PascalCase, metodi e attributi camelCase, costanti UPPER_SNAKE_CASE. Il package radice è `it.unisa.ineed`; organizzare Control, Service e DTO nei package dei sottosistemi (`autenticazione`, `richieste`, `abitazione`, `matching`, `proposte`, `convivenza`) e la persistenza in `it.unisa.ineed.persistence` (`entity` e `repository`), rispettando le firme ODD. Evitare duplicazioni di DAO e Repository.
- React: componenti e pagine PascalCase, file JSX omonimi; variabili, funzioni e moduli camelCase, hook con prefisso use. Usare Bootstrap e rispettare Boundary, mockup e navigazione (`frontend/src/components/`, `frontend/src/pages/`, `frontend/src/services/`, `frontend/src/hooks/`). Le chiamate REST passano dai servizi frontend (`frontend/src/services/apiClient.js`), non replicare logica di business nel browser. Nessuna introduzione di TypeScript o PWA senza decisione del team.
- Python: moduli, funzioni e variabili snake_case, classi PascalCase, costanti UPPER_SNAKE_CASE. Separare API FastAPI, validazione Pydantic e calcolo della compatibilità secondo i contratti. Non introdurre accesso diretto al database. Sorgenti in `ai-service/app/`.
- Test: `backend/src/test/`, `frontend/tests/` o file `.test`/`.spec` e `__tests__` in `frontend/src/`, `ai-service/tests/`. I test Python e i relativi helper devono risiedere esclusivamente in `ai-service/tests/` (directory raccolta da pytest); i percorsi di test Python sotto `app/`, `src/` o `test/` non sono modificabili dagli agenti. Identificare i Test Frame coperti; test indipendenti, nessun cambio del codice applicativo da parte del Tester. Comandi e percorsi dei report sono documentati in [README.md](README.md).

### Design Pattern approvati (ODD)

- **Façade**: le classi Service espongono l'interfaccia dei rispettivi sottosistemi. I Control invocano i Service, senza accesso diretto a repository o entity; le collaborazioni tra sottosistemi passano dai rispettivi Service. Le transazioni e il controllo per ruolo competono ai Service secondo l'ODD.
- **Adapter**: MatchingService usa ModuloAIAdapter per convertire domande e risposte in DTO, serializzarle in JSON, inviare la richiesta HTTP POST al microservizio e convertire la risposta nel punteggio Double. Rispettare le firme approvate; non accoppiare direttamente MatchingService al formato del Modulo AI.

Fonte: [Design Pattern ODD, sezioni 2.1 e 2.2](docs/odd/DesignPattern.md).

Manifest, lockfile e configurazioni di build, runtime e infrastruttura (ad esempio application*.yml/properties, configurazioni Vite/Vitest, Nginx e Gunicorn) sono gestiti manualmente, anche se collocati in directory di codice o test. Le normali classi e i moduli di codice applicativo che implementano configurazioni restano modificabili nel perimetro autorizzato; non introdurre dipendenze o modifiche infrastrutturali senza intervento umano.

## Regole operative

- Seguire RAD, SDD, ODD, UC, Class Diagram ristrutturato e di sottosistema, Sequence Diagram, contratti, Category Partition e Test Frame approvati. Se una fonte è assente o illeggibile, dichiarare il limite; non inventare requisiti.
- Creare una Issue, assegnare responsabili, applicare `fase:piano`, verificare il piano e applicare `fase:implementazione`. L'Implementatore pubblica una Draft PR con Closes #N e responsabilità tracciate. Per ripianificare scrivere `AGENTE PIANO:`. Il controllo di coerenza dei modelli fa parte del piano.
- Applicare `fase:test` alla PR. Il Tester crea o aggiorna i test dai frame approvati. Se non servono modifiche, non produce commit fittizi. La fase Tester avvia la CI indipendente e attende l'esito reale prima di concludere, pubblicando anche eventuali errori. Prima del bootstrap dichiarare i test applicativi N/A o non eseguiti; una CI strutturale verde non equivale a test applicativi superati. Se una CI valida esiste gia per lo stesso commit, la riusa senza duplicare i test; se manca, la avvia. Un test saltato non è superato. Una CI fallita o non disponibile rende la fase Tester non superata, senza modificare automaticamente il codice.
- Usare `AGENTE CORREGGI:` per correggere il task sulla PR esistente, `AGENTE TEST:` per rieseguire il Tester. Nessuna obbligatorietà di alternare Draft/Ready per ogni correzione.
- I ruoli sono separati: Pianificatore e Revisore in sola lettura; Implementatore/Correttore limitati a codice applicativo e documentazione ordinaria; Tester limitato ai file di test. Nessuna shell libera, Git, GitHub o credenziali al modello. Pubblicazione tramite runner separato con controllo di percorsi e SHA. Le modifiche a manifest, dipendenze, workflow, documenti approvati, PDF e test frame sono umane e tracciate.
- Le modifiche applicative devono rispettare lo stesso obiettivo autorizzato. Per un requisito diverso modificare la Issue e far approvare un nuovo piano o creare un nuovo task. Non indebolire o eliminare test per ottenere verde; i test esistenti si aggiornano con motivazione e copertura equivalente o migliore.
- La CI ordinaria parte sui push manuali (anche main) e dopo ogni commit agente. Il riepilogo dei test viene aggiornato nella PR, anche se fallisce un controllo; consultare Actions per il dettaglio. La review umana finale avvia il check obbligatorio sulla PR; non occorre autorizzare CI duplicate. Il Tester riusa solo run ordinarie valide per lo stesso branch e SHA: solo eventi `push` e `workflow_dispatch`, escluse le precedenti run `CI-EXTENDED` e le CI finali su merge ref (`pull_request_review`). La CI non deve scaricare o caricare il modello Hugging Face. Le verifiche con il modello reale e lo stack completo sono locali e non devono ritardare il Tester; quando pertinenti, i Team Member verificano anche l'endpoint applicativo e l'integrazione con l'Adapter, documentando gli esiti e le eventuali verifiche non svolte nella PR. I test di sistema e prestazione previsti dal TP e dalla TCS restano invariati. Non passare token Copilot al codice applicativo. In caso di errore, leggere i log, correggere il problema reale e ripetere il controllo. Non usare bypass amministrativi per eludere verifiche.
- La coverage viene prodotta dagli stessi test ordinari: JaCoCo XML, LCOV e Coverage XML. Il workflow SonarQube Cloud consuma gli artifact della medesima run e fa checkout del suo SHA; il token Sonar è usato esclusivamente dal workflow separato, non dai job che eseguono il codice applicativo. Un errore di scansione o un Quality Gate negativo è visibile nel workflow Sonar ma non deve diventare un requisito di `repository-checks` o di merge.
- I commit AI mantengono l'autore bot, includono Copilot come coautore e riportano il vero richiedente, gli assegnatari e il run. Il runner aggiunge automaticamente il trailer Co-authored-by per l'assegnatario umano che avvia implementazione, test o correzione (assegnatari della Issue collegata, oppure della PR se non esiste una Issue). Non serve un commento aggiuntivo. Avviare la fase come assegnatario implica aver contribuito effettivamente al task; l'attribuzione tecnica non prova da sola il contributo. Gli altri assegnatari e i richiedenti non assegnati non diventano coautori automatici. Le PR agentiche ereditano gli assegnatari della Issue. Lo sviluppo manuale è consentito: branch per task, PR tracciata, Test Frame verificati, CI verde, review umana. Non è necessario invocare AI per ogni modifica.

## Pull Request e merge

GitHub richiede CI repository-checks verde e almeno un'approvazione umana; CODEOWNERS indirizza le richieste di review. Il revisore deve essere diverso dall'autore e dai responsabili del task; il team verifica questa indipendenza. La review umana è responsabile di esaminare e risolvere i rilievi reali e di verificare la copertura dei Test Frame prima di approvare. Dopo un nuovo commit le approvazioni precedenti non valgono. Per modificare un piano dopo l'apertura della PR, aggiornare la Issue, usare AGENTE PIANO: e poi AGENTE CORREGGI: nella PR con una riga PIANO APPROVATO: ID numerico del nuovo commento del bot. Non cambiare il riferimento senza approvazione. Il Revisore AI resta uno strumento di supporto e parte all'apertura di una PR non Draft, quando si seleziona Ready for review e dopo ogni nuovo commit su una PR non Draft.

## Quando un task è finito

Modifiche conformi al requisito e ai modelli, Test Frame coperti da test o prove manuali motivate, CI positiva, review umana indipendente e merge manuale. Il responsabile deve saper spiegare il risultato. I limiti delle verifiche devono essere dichiarati, non nascosti.

## Documenti di riferimento

- [Indice degli artefatti](docs/README.md).
- [RAD](docs/rad/C17_RequirementsAnalysisDocument_RAD.pdf), [SDD](docs/sdd/C17_SystemDesignDocument_SDD.pdf), [ODD](docs/odd/C17_ObjectDesignDocument_ODD.pdf).
- [Architettura SDD](docs/sdd/ArchitetturaSistema.md), [deployment SDD](docs/sdd/MappingHardwareSoftware.md), [indice ODD](docs/odd/README.md).
- [Guida operativa](docs/agentic-workflow-iterazioni.md).

Se manca una fonte leggibile, dichiarare il limite e richiedere verifica umana. Non trascrivere PDF o dedurre contratti dai soli nomi dei file.
