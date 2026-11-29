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

## Comandi di build, test e coverage (interfacce CI #34 e SonarQube #35)

| Componente | Build | Test (JUnit XML) | Coverage | Percorso report JUnit | Percorso report Coverage |
| --- | --- | --- | --- | --- | --- |
| **Backend** | `cd backend && ./mvnw -B package -DskipTests` | `cd backend && ./mvnw -B verify` | `cd backend && ./mvnw -B verify` | `backend/target/surefire-reports/TEST-*.xml`, `backend/target/failsafe-reports/TEST-*.xml` | `backend/target/site/jacoco/jacoco.xml` |
| **Frontend** | `cd frontend && npm ci && npm run build` | `cd frontend && npm run test:ci` | `cd frontend && npm run test:coverage` | `frontend/test-results/junit.xml` | `frontend/coverage/lcov.info` |
| **AI Service** | `cd ai-service && python -m pip install -r requirements.txt` (dopo l'installazione CPU sopra) | `cd ai-service && python -m pytest --junitxml=test-results/junit.xml` | `cd ai-service && python -m pytest --junitxml=test-results/junit.xml --cov=app --cov-report=xml:coverage.xml` | `ai-service/test-results/junit.xml` | `ai-service/coverage.xml` |

> **Nota test DB backend:** `DatabaseIntegrationTest` è eseguito solo quando la variabile d'ambiente `INEED_DB_TESTS=true` è impostata con PostgreSQL 15 raggiungibile. Per i test DB eseguiti sull'host configurare le variabili del datasource e `JWT_SECRET` come per l'avvio individuale.

> **Test del modulo AI:** prima dei comandi pytest installare `python -m pip install -r requirements-dev.txt` nello stesso ambiente virtuale (con PyTorch CPU già installato). Creare, se necessario, la directory `test-results/` (ad esempio `python -c "from pathlib import Path; Path('test-results').mkdir(exist_ok=True)"`). L'immagine di runtime non contiene i test né le dipendenze dev: non è un'immagine di testing.

Le dipendenze dirette Python sono fissate; per completare la riproducibilità, generare e verificare in un ambiente pulito Python 3.11/Linux il file delle versioni transitive (ad esempio `python -m pip freeze > constraints-linux-py311.txt` dopo l'installazione CPU e delle dipendenze dev, preceduta da `python -m pip check`). Verificare una nuova installazione con `-c constraints-linux-py311.txt` e ripetere i test prima di versionare il file; mantenere la stessa sorgente PyTorch CPU. Non usare un freeze proveniente da un ambiente con librerie estranee al progetto.

### Verifica tecnica del modello AI

`/health` verifica il servizio HTTP e riporta il modello configurato, ma non prova il caricamento del modello. Con Compose avviato, verificare separatamente il download, l'inferenza CPU e la cache persistente:

```bash
docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu'); print(m.encode(['test tecnico']).shape)"
docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu', local_files_only=True); print(m.encode(['test tecnico']).shape)"
```

La prima esecuzione può richiedere accesso a Hugging Face. La seconda verifica l'uso della cache senza scaricare nuovamente il modello; per verificare la persistenza del volume ripeterla dopo `docker compose down` e `docker compose up -d --wait` (senza `-v`). Compose indica una riserva di memoria di 2 GB per il servizio AI: la macchina host locale deve comunque disporre della RAM necessaria, come previsto dallo SDD. Queste verifiche non implementano il matching di dominio.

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
