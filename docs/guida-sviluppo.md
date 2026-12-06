# Guida tecnica di sviluppo — I-Need

Progetto GPS/IS dell'Università di Salerno per la coabitazione solidale tra Host e Guest, con supervisione degli Operator.

## Struttura

- [frontend/](../frontend/): SPA React/Bootstrap.
- [backend/](../backend/): Java/Spring Boot, Spring Data JPA e PostgreSQL.
- [ai-service/](../ai-service/): Python/FastAPI per il calcolo della compatibilità.
- [docs/](): RAD, SDD, ODD, modelli, contratti e specifiche di testing; consultare l'[indice](README.md).
- [AGENTS.md](../AGENTS.md): contesto, convenzioni e regole comuni.
- [.github/agents/](../.github/agents/): Pianificatore, Implementatore, Tester e Revisore.
- [Template task agente](../.github/ISSUE_TEMPLATE/task-agente.yml), [task manuale](../.github/ISSUE_TEMPLATE/task-documentale.yml) e [template PR](../.github/pull_request_template.md).

I tre componenti sono stati inizializzati con il bootstrap dello stack tecnologico previsto dal SDD. La CI applicativa è configurata nella #34; l'integrazione con SonarQube Cloud e la coverage sono configurate nella #35.

## Stack adottato e prerequisiti

- **Backend (`backend/`)**: Java 17 (target), Spring Boot `3.4.5`, Spring Security, JJWT `0.12.6`, Spring Data JPA/Hibernate, PostgreSQL driver, Validation, Actuator, Maven con Maven Wrapper (`./mvnw` / `mvnw.cmd`), JaCoCo `0.8.12`. Package radice: `it.unisa.ineed`.
- **Frontend (`frontend/`)**: Node.js 22+ (container `node:22-alpine` / `nginx:alpine`), React `18.3.x` (JavaScript), Vite `6.x`, Bootstrap `5.3.x`, React Router `7.x`, Axios `^1.9.0` (versione risolta nel lockfile), `npm` con `package-lock.json`, Vitest `3.x` + Testing Library + `@vitest/coverage-v8`.
- **Modulo AI (`ai-service/`)**: Python `3.11+` (container `python:3.11-slim`), FastAPI `0.115.12`, Uvicorn `0.34.2`, Pydantic `2.11.3`, scikit-learn `1.6.1`, sentence-transformers `4.1.0` (`paraphrase-multilingual-MiniLM-L12-v2`, cache `HF_HOME`), `pytest` + `pytest-cov`.
- **Database e infrastruttura**: PostgreSQL `15` (`postgres:15-alpine`), Nginx (`nginx:alpine`) reverse proxy HTTPS, Docker e Docker Compose (`compose.yml`, rete interna `ineed-network`, volumi `postgres_data` e `hf_model_cache`).

## Deployment locale e avvio

Ai fini del progetto universitario, Docker Compose riproduce in locale l'architettura di deployment prevista dallo SDD e costituisce l'ambiente di consegna e collaudo. Non è prevista la pubblicazione su una VPS o su Internet. `compose.yml` esegue lo stack completo in configurazione analoga alla produzione, mentre `compose.dev.yml` consente l'accesso diretto ai servizi interni per lo sviluppo.

1. Creare il file `.env` nella root a partire dal template (su Windows: `Copy-Item .env.example .env`):
   ```bash
   cp .env.example .env
   ```
   Impostare `POSTGRES_PASSWORD` e `JWT_SECRET` con due valori casuali distinti (ad esempio eseguire due volte `python -c "import secrets; print(secrets.token_hex(32))"`). Compose rifiuta valori mancanti o vuoti e configura il datasource del backend usando gli stessi parametri del database. Non versionare `.env`. Se un volume PostgreSQL esiste già, adeguare le credenziali al database inizializzato: modificare `.env` non aggiorna automaticamente la password del ruolo esistente.
2. Avviare l'intero stack con Docker Compose:
   ```bash
   docker compose up -d --build
   ```
   - La SPA è raggiungibile su `https://localhost/` (certificato self-signed generato automaticamente all'avvio del container Nginx in `/etc/nginx/certs/`). Le porte HTTP/HTTPS sono pubblicate su loopback; il certificato self-signed è sufficiente per il collaudo locale. Non è necessario esporre pubblicamente il sistema né configurare certificati TLS pubblici.
   - Le API REST sono instradate dal reverse proxy su `https://localhost/api/v1/*` (verifica salute: `https://localhost/api/v1/health`).
   - `db`, `backend-api` e `ai-service` restano isolati sulla rete interna `ineed-network`. Per esporre temporaneamente le loro porte su `127.0.0.1` durante lo sviluppo locale usare:
     ```bash
     docker compose -f compose.yml -f compose.dev.yml up -d
     ```
3. Avvio individuale in sviluppo (con PostgreSQL attivo su `localhost:5432`):
   - **Backend**: impostare nell'ambiente della shell `SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ineed` (adeguare il nome del DB se diverso), `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `JWT_SECRET` coerenti con `.env`; quindi `cd backend && ./mvnw spring-boot:run` (su Windows `.\mvnw.cmd spring-boot:run`). Spring Boot non carica automaticamente il file `.env` della root.
   - **Frontend**: `cd frontend && npm ci && npm run dev`
   - **Modulo AI**: usare un ambiente virtuale Python 3.11 attivo, `cd ai-service`, installare prima PyTorch CPU (`python -m pip install --index-url https://download.pytorch.org/whl/cpu torch==2.6.0`, per Linux x86_64 come nel container), quindi `python -m pip install -r requirements.txt` e avviare `uvicorn app.main:app --reload --port 8000`. Per l'esecuzione nativa impostare `HF_HOME` su una directory locale scrivibile.

### Inizializzazione dello schema PostgreSQL

Lo schema è generato da Hibernate in base alle entity JPA. Per inizializzare un database vuoto, avviare temporaneamente il backend con `JPA_DDL_AUTO=update` (in Compose, impostando la variabile nel file `.env`; per l'avvio individuale, impostandola nell'ambiente della shell). Dopo che l'applicazione è partita correttamente, riportare il valore a `validate` o rimuovere l'override: questo mantiene la validazione all'avvio senza aggiornamenti automatici successivi. `update` non elimina i dati esistenti. L'applicazione non inserisce dati automaticamente: i dataset dimostrativo e di test si caricano con `backend/scripts/carica-dataset.sh` (nei test JUnit con `CaricatoreDataset`), come descritto in [backend/DATASET.md](../backend/DATASET.md).

### Accesso utente e struttura dell'interfaccia

L'accesso avviene con email e password degli account preconfigurati del dataset. Le API usano un token JWT nell'header `Authorization` e controllano i permessi per ruolo. `JWT_SECRET` deve contenere almeno 32 byte; senza di essa, fuori da Docker Compose, il backend usa una chiave casuale valida solo fino al riavvio. Decisioni, API e convenzioni per gli UC sono descritte in [backend/AUTENTICAZIONE.md](../backend/AUTENTICAZIONE.md) e [frontend/INTERFACCIA.md](../frontend/INTERFACCIA.md).

## Comandi di build, test e coverage (interfacce CI #34 e SonarQube #35)

| Componente | Build | Test (JUnit XML) | Coverage | Percorso report JUnit | Percorso report Coverage |
| --- | --- | --- | --- | --- | --- |
| **Backend** | `cd backend && ./mvnw -B package -DskipTests` | `cd backend && ./mvnw -B verify` | `cd backend && ./mvnw -B verify` | `backend/target/surefire-reports/TEST-*.xml`, `backend/target/failsafe-reports/TEST-*.xml` | `backend/target/site/jacoco/jacoco.xml` |
| **Frontend** | `cd frontend && npm ci && npm run build` | `cd frontend && npm run test:coverage -- --reporter=default --reporter=junit --outputFile.junit=test-results/junit.xml` | `cd frontend && npm run test:coverage` | `frontend/test-results/junit.xml` | `frontend/coverage/lcov.info` |
| **AI Service** | `cd ai-service && python -m pip install -r requirements.txt` (dopo l'installazione CPU sopra) | `cd ai-service && python -m pytest --junitxml=test-results/junit.xml` | `cd ai-service && python -m pytest --junitxml=test-results/junit.xml --cov=app --cov-report=xml:coverage.xml` | `ai-service/test-results/junit.xml` | `ai-service/coverage.xml` |

> **Nota test DB backend:** `DatabaseIntegrationTest` è eseguito solo quando la variabile d'ambiente `INEED_DB_TESTS=true` è impostata con PostgreSQL 15 raggiungibile. Per i test DB eseguiti sull'host configurare le variabili del datasource e `JWT_SECRET` come per l'avvio individuale.

> **Test del modulo AI:** prima dei comandi pytest installare `python -m pip install -r requirements-dev.txt` nello stesso ambiente virtuale (con PyTorch CPU già installato). Creare, se necessario, la directory `test-results/` (ad esempio `python -c "from pathlib import Path; Path('test-results').mkdir(exist_ok=True)"`). L'immagine di runtime non contiene i test né le dipendenze dev: non è un'immagine di testing.

Le dipendenze dirette Python sono fissate; per completare la riproducibilità, generare e verificare in un ambiente pulito Python 3.11/Linux il file delle versioni transitive (ad esempio `python -m pip freeze > constraints-linux-py311.txt` dopo l'installazione CPU e delle dipendenze dev, preceduta da `python -m pip check`). Verificare una nuova installazione con `-c constraints-linux-py311.txt` e ripetere i test prima di versionare il file; mantenere la stessa sorgente PyTorch CPU. Non usare un freeze proveniente da un ambiente con librerie estranee al progetto.

### CI applicativa (#34)

La CI ordinaria parte sui push e nei controlli già previsti dal repository. Esegue in parallelo build, test e generazione della coverage, senza duplicare le suite:

- **Backend:** Maven Wrapper `verify` con PostgreSQL 15 per il test d'integrazione; JaCoCo produce `backend/target/site/jacoco/jacoco.xml` e la cache Maven usa il POM.
- **Frontend:** `npm ci`, build e Vitest con coverage; produce `frontend/coverage/lcov.info` e la cache npm è legata a `package-lock.json`.
- **AI service:** test e helper Python in `ai-service/tests/`, unica directory raccolta da pytest; installazione Python con cache pip e pytest-cov; produce `ai-service/coverage.xml`. La CI installa PyTorch CPU `2.6.0` dalla stessa sorgente usata dal Dockerfile, poi i requirements applicativi e di test.

I report JUnit e coverage vengono caricati come artifact della stessa run CI; il job backend carica anche i bytecode Java richiesti dall'analizzatore. Il percorso ordinario non costruisce immagini Docker, non scarica il modello Hugging Face e non lo carica in memoria. I test AI ordinari devono verificare il comportamento tecnico/applicativo disponibile senza avviare il modello; eventuali test futuri di matching devono usare un mock quando il modello reale non è l'oggetto della verifica. Il pip cache riusa gli archivi dei pacchetti, non conserva l'ambiente Python già installato.

Il workflow [.github/workflows/sonarqube.yml](../.github/workflows/sonarqube.yml) parte dopo una CI ordinaria riuscita (`push` o `workflow_dispatch` con titolo `CI / ...`, inclusi i commit agentici), scarica gli artifact proprio di quella run e analizza lo stesso commit. Non parte dopo le precedenti run `CI-EXTENDED` o la CI finale su review. Non ricompila né riesegue test: usa i report in [sonar-project.properties](../sonar-project.properties) e il bytecode backend già prodotto. Il workflow è separato dalla CI applicativa e non esegue script del progetto con il token Sonar; il secret è esposto solo ai passaggi di configurazione e scansione. Se manca una credenziale o una variabile, il riepilogo indica l'analisi come non eseguita.

Per abilitare l'analisi, creare il progetto I-Need in SonarQube Cloud e configurare in **Settings > Secrets and variables > Actions**:

- secret `SONAR_TOKEN`;
- variabile `SONAR_PROJECT_KEY`;
- variabile `SONAR_ORGANIZATION`.
- facoltativamente, variabile `SONAR_HOST_URL` per la regione SonarQube Cloud dell'organizzazione (default `https://sonarcloud.io`).

Non versionare token o chiavi personali. Dopo aver configurato il progetto e le credenziali, avviare una CI ordinaria (push oppure Actions > CI > Run workflow) per ottenere un'analisi effettiva dopo il merge del workflow in `main`. Con `sonar.qualitygate.wait=true`, errori di analisi e Quality Gate negativo rendono fallito il workflow SonarQube Cloud e sono visibili nei log e nel riepilogo; non fanno parte del job né del check obbligatorio `repository-checks`, e non aggiungono condizioni di merge. L'esito del Quality Gate resta quindi informativo. Il workflow analizza i push e le CI ordinarie avviate tramite `workflow_dispatch` del repository; la decorazione automatica delle Pull Request dipende dal collegamento GitHub e dalle funzionalità del piano SonarQube Cloud adottato e va verificata nel progetto.

### Collaudo di sistema (Selenium)

I 44 test case di sistema della TCS sono automatizzati con Selenium WebDriver 4 in `backend/src/test/java/it/unisa/ineed/system/`. Girano su un ambiente di test isolato ([`compose.test.yml`](../compose.test.yml), variabili in `.env.test` da [`.env.test.example`](../.env.test.example)) con il profilo Maven `collaudo` (`./mvnw -B -P collaudo test -Dineed.system.browser=chrome|firefox`). La CI ordinaria li compila ma non li esegue. Procedure, evidenze e modelli di TIR e TSR sono in [docs/test/collaudo/](test/collaudo/README.md).

Le verifiche che richiedono l'avvio completo dello stack Docker Compose, il caricamento del modello NLP e l'inferenza reale sono eseguite localmente dai Team Member quando pertinenti alle modifiche introdotte, prima del push. Riportare nella PR i comandi utilizzati, gli esiti e le eventuali verifiche non svolte. La CI automatizzata non deve scaricare né caricare il modello NLP. Il volume Compose `hf_model_cache` persiste fra i riavvii locali.

### Verifica tecnica del modello AI

`/health` verifica il servizio HTTP e riporta il modello configurato, ma non prova il caricamento del modello. Con Compose avviato, verificare separatamente il download, l'inferenza CPU e la cache persistente:

```bash
docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu'); print(m.encode(['test tecnico']).shape)"
docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu', local_files_only=True); print(m.encode(['test tecnico']).shape)"
```

La prima esecuzione può richiedere accesso a Hugging Face. La seconda verifica l'uso della cache senza scaricare nuovamente il modello; per verificare la persistenza del volume ripeterla dopo `docker compose down` e `docker compose up -d --wait` (senza `-v`). Compose indica una riserva di memoria di 2 GB per il servizio AI: la macchina host locale deve comunque disporre della RAM necessaria, come previsto dallo SDD. Queste verifiche tecniche non sostituiscono la verifica dell'endpoint di compatibilità con il modello reale e, quando pertinente, dell'integrazione con l'Adapter. I test di sistema e di prestazione previsti dal TP e dalla TCS restano invariati.

## Flusso di lavoro

1. Un PM o TM con Write crea una Issue, assegna uno o più responsabili e applica `fase:piano`.
2. Il Pianificatore verifica anche la coerenza dei modelli e pubblica il piano. Un collaboratore Write lo verifica e applica `fase:implementazione` per autorizzare.
3. L'Implementatore crea il branch del task e la Draft PR, assegnata ai responsabili della Issue; il runner pubblica le modifiche e avvia la CI.
4. Applicare `fase:test`. Il Tester indipendente deriva i test dalle specifiche, avvia o riusa la CI sul commit corrente, attende l'esito e pubblica il recap reale. Prima del bootstrap i test applicativi non sono eseguiti.
5. Verificare CI, test e Test Frame. Selezionare Ready for review; il Revisore AI è consultivo, si avvia anche per PR interne aperte Ready e per nuovi commit su PR non Draft.
6. Una persona Write diversa dall'autore e dai responsabili esamina e approva il commit corrente. Attendere la CI finale `repository-checks`, poi merge manuale.

Per iterazioni usare `AGENTE PIANO:` sulla Issue, `AGENTE CORREGGI:` e `AGENTE TEST:` sulla PR. Se il piano cambia dopo l'apertura della PR, indicare anche `PIANO APPROVATO: ID` nella richiesta di correzione. Vedi la [guida operativa](agentic-workflow-iterazioni.md).

I commit agentici sono attribuiti al bot con Copilot coautore; l'assegnatario che avvia implementazione, test o correzione è coautore automatico. Tutti i responsabili, il richiedente e il run restano tracciati. Avviare la fase come assegnatario implica aver contribuito al task; l'attribuzione tecnica non prova da sola il contributo.

Lo sviluppo manuale è supportato con branch, Issue/PR, verifiche e review umana indipendente. I PM caricano ODD e diagrammi; i TM caricano Category Partition, Test Frame e Test Case con task documentali manuali. Manifest, configurazioni, workflow e artefatti approvati sono gestiti da contributi umani tracciati.

## Configurazione

- [.github/workflows/esegui-fase.yml](../.github/workflows/esegui-fase.yml): runner condiviso; generazione e pubblicazione separate.
- [.github/scripts/agent_workflow.py](../.github/scripts/agent_workflow.py): contesto, autorizzazioni, perimetro, commit e pubblicazione.
- [.github/workflows/ci.yml](../.github/workflows/ci.yml): CI applicativa automatizzata; il check obbligatorio `repository-checks` aggrega anche i controlli strutturali.
- [.github/workflows/sonarqube.yml](../.github/workflows/sonarqube.yml) e [sonar-project.properties](../sonar-project.properties): analisi post-CI del commit e dei report coverage della stessa run; non è un check obbligatorio.
- [.github/scripts/verify-project.sh](../.github/scripts/verify-project.sh): punto di estensione per i controlli applicativi del bootstrap.
- Secret repository: `COPILOT_GITHUB_TOKEN`. Nessun token Copilot al codice applicativo.
- Configurazione SonarQube Cloud repository: secret `SONAR_TOKEN`, variabili `SONAR_PROJECT_KEY` e `SONAR_ORGANIZATION`.
- Protezioni previste per main: PR, approvazione umana, revoca delle approvazioni obsolete, conversazioni risolte, `repository-checks`, blocco force push e cancellazione; CODEOWNERS indica i reviewer. Mai merge automatico o bypass per eludere verifiche.

La CI ordinaria parte sui push, dopo i commit agentici e sulla review umana finale; il Tester usa solo esiti ordinari di push o dispatch associati allo SHA e al branch corretti (esclude le precedenti CI estese e la CI finale su merge ref). Le verifiche Docker e modello reale sono eseguite localmente, senza sostituire la CI richiesta per il merge. Il workflow SonarQube Cloud parte solo dopo una CI ordinaria riuscita su push o dispatch (anche agentico), non dopo le precedenti run estese o la review; il relativo esito informativo è separato dal check obbligatorio.
