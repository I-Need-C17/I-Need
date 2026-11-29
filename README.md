# I-Need — Team C17

Progetto GPS/IS dell'Università di Salerno per la coabitazione solidale tra Host e Guest, con supervisione degli Operator.

## Struttura

- [frontend/](frontend/): SPA React/Bootstrap.
- [backend/](backend/): Java/Spring Boot, Spring Data JPA e PostgreSQL.
- [ai-service/](ai-service/): Python/FastAPI per il calcolo della compatibilità.
- [docs/](docs/): RAD, SDD, ODD, modelli, contratti e specifiche di testing; consultare l'[indice](docs/README.md).
- [AGENTS.md](AGENTS.md): contesto, convenzioni e regole comuni.
- [.github/agents/](.github/agents/): Pianificatore, Implementatore, Tester e Revisore.
- [Template task agente](.github/ISSUE_TEMPLATE/task-agente.yml), [task manuale](.github/ISSUE_TEMPLATE/task-documentale.yml) e [template PR](.github/pull_request_template.md).

I tre componenti sono stati inizializzati con il bootstrap dello stack tecnologico previsto dal SDD; la CI applicativa (#34) e l'integrazione con SonarQube Cloud (#35) saranno configurate nelle rispettive issue dedicate.

## Stack adottato e prerequisiti

- **Backend (`backend/`)**: Java 17 (target), Spring Boot `3.4.5`, Spring Security, JJWT `0.12.6`, Spring Data JPA/Hibernate, PostgreSQL driver, Validation, Actuator, Maven con Maven Wrapper (`./mvnw` / `mvnw.cmd`), JaCoCo `0.8.12`. Package radice: `it.unisa.ineed`.
- **Frontend (`frontend/`)**: Node.js 22+ (container `node:22-alpine` / `nginx:alpine`), React `18.3.x` (JavaScript), Vite `6.x`, Bootstrap `5.3.x`, React Router `7.x`, Axios `1.9.x`, `npm` con `package-lock.json`, Vitest `3.x` + Testing Library + `@vitest/coverage-v8`.
- **Modulo AI (`ai-service/`)**: Python `3.11+` (container `python:3.11-slim`), FastAPI `0.115.12`, Uvicorn `0.34.2`, Pydantic `2.11.3`, scikit-learn `1.6.1`, sentence-transformers `4.1.0` (`paraphrase-multilingual-MiniLM-L12-v2`, cache `HF_HOME`), `pytest` + `pytest-cov`.
- **Database e infrastruttura**: PostgreSQL `15` (`postgres:15-alpine`), Nginx (`nginx:alpine`) reverse proxy HTTPS, Docker e Docker Compose (`compose.yml`, rete interna `ineed-network`, volumi `postgres_data` e `hf_model_cache`).

## Configurazione e avvio locale

1. Creare il file `.env` nella root a partire dal template con valori fittizi di sviluppo:
   ```bash
   cp .env.example .env
   ```
2. Avviare l'intero stack con Docker Compose:
   ```bash
   docker compose up -d --build
   ```
   - La SPA è raggiungibile su `https://localhost/` (certificato self-signed generato automaticamente all'avvio del container Nginx in `/etc/nginx/certs/`).
   - Le API REST sono instradate dal reverse proxy su `https://localhost/api/v1/*` (verifica salute: `https://localhost/api/v1/health`).
   - `db`, `backend-api` e `ai-service` restano isolati sulla rete interna `ineed-network`. Per esporre temporaneamente le loro porte su `127.0.0.1` durante lo sviluppo locale usare:
     ```bash
     docker compose -f compose.yml -f compose.dev.yml up -d
     ```
3. Avvio individuale in sviluppo (con PostgreSQL attivo su `localhost:5432`):
   - **Backend**: `cd backend && ./mvnw spring-boot:run` (su Windows `.\mvnw.cmd spring-boot:run`)
   - **Frontend**: `cd frontend && npm ci && npm run dev`
   - **Modulo AI**: `cd ai-service && pip install -r requirements.txt && uvicorn app.main:app --reload --port 8000`

## Comandi di build, test e coverage (interfacce CI #34 e SonarQube #35)

| Componente | Build | Test (JUnit XML) | Coverage | Percorso report JUnit | Percorso report Coverage |
| --- | --- | --- | --- | --- | --- |
| **Backend** | `cd backend && ./mvnw -B package -DskipTests` | `cd backend && ./mvnw -B verify` | `cd backend && ./mvnw -B verify` | `backend/target/surefire-reports/TEST-*.xml`, `backend/target/failsafe-reports/TEST-*.xml` | `backend/target/site/jacoco/jacoco.xml` |
| **Frontend** | `cd frontend && npm ci && npm run build` | `cd frontend && npm run test:ci` | `cd frontend && npm run test:coverage` | `frontend/test-results/junit.xml` | `frontend/coverage/lcov.info` |
| **AI Service** | `cd ai-service && pip install -r requirements.txt` | `cd ai-service && pytest --junitxml=test-results/junit.xml` | `cd ai-service && pytest --cov=app --cov-report=xml:coverage.xml` | `ai-service/test-results/junit.xml` | `ai-service/coverage.xml` |

> **Nota test DB backend:** `DatabaseIntegrationTest` è eseguito solo quando la variabile d'ambiente `INEED_DB_TESTS=true` è impostata con PostgreSQL 15 raggiungibile.

## Flusso di lavoro

1. Un PM o TM con Write crea una Issue, assegna uno o più responsabili e applica `fase:piano`.
2. Il Pianificatore verifica anche la coerenza dei modelli e pubblica il piano. Un collaboratore Write lo verifica e applica `fase:implementazione` per autorizzare.
3. L'Implementatore crea il branch del task e la Draft PR, assegnata ai responsabili della Issue; il runner pubblica le modifiche e avvia la CI.
4. Applicare `fase:test`. Il Tester indipendente deriva i test dalle specifiche, avvia o riusa la CI sul commit corrente, attende l'esito e pubblica il recap reale. Prima del bootstrap i test applicativi non sono eseguiti.
5. Verificare CI, test e Test Frame. Selezionare Ready for review; il Revisore AI è consultivo, si avvia anche per PR interne aperte Ready e per nuovi commit su PR non Draft.
6. Una persona Write diversa dall'autore e dai responsabili esamina e approva il commit corrente. Attendere la CI finale `repository-checks`, poi merge manuale.

Per iterazioni usare `AGENTE PIANO:` sulla Issue, `AGENTE CORREGGI:` e `AGENTE TEST:` sulla PR. Se il piano cambia dopo l'apertura della PR, indicare anche `PIANO APPROVATO: ID` nella richiesta di correzione. Vedi la [guida operativa](docs/agentic-workflow-iterazioni.md).

I commit agentici sono attribuiti al bot con Copilot coautore; l'assegnatario che avvia implementazione, test o correzione è coautore automatico. Tutti i responsabili, il richiedente e il run restano tracciati. Avviare la fase come assegnatario implica aver contribuito al task; l'attribuzione tecnica non prova da sola il contributo.

Lo sviluppo manuale è supportato con branch, Issue/PR, verifiche e review umana indipendente. I PM caricano ODD e diagrammi; i TM caricano Category Partition, Test Frame e Test Case con task documentali manuali. Manifest, configurazioni, workflow e artefatti approvati sono gestiti da contributi umani tracciati.

## Configurazione

- [.github/workflows/esegui-fase.yml](.github/workflows/esegui-fase.yml): runner condiviso; generazione e pubblicazione separate.
- [.github/scripts/agent_workflow.py](.github/scripts/agent_workflow.py): contesto, autorizzazioni, perimetro, commit e pubblicazione.
- [.github/workflows/ci.yml](.github/workflows/ci.yml): CI indipendente, inizialmente strutturale (whitespace, YAML, link Markdown, test del workflow, sintassi script).
- [.github/scripts/verify-project.sh](.github/scripts/verify-project.sh): punto di estensione per i controlli applicativi del bootstrap.
- Secret repository: `COPILOT_GITHUB_TOKEN`. Nessun token Copilot al codice applicativo.
- Protezioni previste per main: PR, approvazione umana, revoca delle approvazioni obsolete, conversazioni risolte, `repository-checks`, blocco force push e cancellazione; CODEOWNERS indica i reviewer. Mai merge automatico o bypass per eludere verifiche.

La CI parte sui push manuali, dopo i commit agentici e sulla review umana finale. Attualmente la CI esegue i controlli strutturali (la CI applicativa e l'integrazione SonarQube saranno completate nelle issue #34 e #35): i controlli applicativi con Maven, npm, Python, PostgreSQL/Compose, report di test, coverage e SonarQube Cloud (progetto dedicato, variabili `SONAR_PROJECT_KEY` e `SONAR_ORGANIZATION`, secret `SONAR_TOKEN`) vanno collegati ai comandi e ai percorsi di report documentati sopra.
