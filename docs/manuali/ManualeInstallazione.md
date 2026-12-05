# Manuale di Installazione — I-Need (Team C17)

## 1. Introduzione e ambito di consegna

Il presente manuale descrive la procedura di installazione, configurazione, avvio e verifica locale della piattaforma **I-Need**, progetto GPS/IS dell'Università di Salerno per la coabitazione solidale tra **Host** e **Guest** sotto la supervisione degli **Operator**.

Ai fini della consegna universitaria (MVP, versione `1.0.0`), il deployment riproduce esclusivamente in locale l'architettura definita dallo System Design Document ([SDD §3.3](../sdd/MappingHardwareSoftware.md)) tramite **Docker Compose**. Non è prevista la pubblicazione del sistema su una VPS pubblica né su Internet.

---

## 2. Architettura di deployment locale

Lo stack applicativo è orchestrato da [`compose.yml`](../../compose.yml) in quattro container isolati collegati sulla rete bridge interna `ineed-network`:

| Servizio (`compose.yml`) | Immagine / Tecnologia | Porta interna | Esposizione sull'host (default) | Ruolo |
|---|---|---|---|---|
| `frontend-web` | `nginx:alpine` + build statico SPA React 18 / Bootstrap 5 | `443` (HTTPS), `80` (HTTP→HTTPS), `8081` (HTTP interno) | `127.0.0.1:443`, `127.0.0.1:80` | Unico punto d'ingresso HTTPS locale e reverse proxy verso `/api/v1/` |
| `backend-api` | `eclipse-temurin:17-jre-alpine` + Spring Boot `3.4.5` (Java 17) | `8080` | Solo rete interna `ineed-network` | API REST `/api/v1/*`, logica applicativa, sicurezza JWT e JPA/Hibernate |
| `ai-service` | `python:3.11-slim` + FastAPI `0.115.12` + `sentence-transformers` `4.1.0` | `8000` | Solo rete interna `ineed-network` | Calcolo compatibilità (`paraphrase-multilingual-MiniLM-L12-v2` su CPU) |
| `db` | `postgres:15-alpine` (PostgreSQL 15) | `5432` | Solo rete interna `ineed-network` | Persistenza relazionale ACID e colonne JSONB per i questionari |

### Volumi persistenti

- **`postgres_data`** (montato in `/var/lib/postgresql/data` su `db`): conserva lo schema e i dati del database tra riavvii dei container.
- **`hf_model_cache`** (montato in `/cache/huggingface` su `ai-service`, tramite `HF_HOME`): conserva su disco i file del modello NLP (~470 MB), evitando download ripetuti da Hugging Face dopo il primo caricamento.

---

## 3. Prerequisiti hardware e software

| Requisito | Specifica minima | Note |
|---|---|---|
| **Sistema operativo** | Linux, macOS oppure Windows 10/11 (con WSL 2 / Docker Desktop) | Su Windows, [`.gitattributes`](../../.gitattributes) forza fine riga `LF` su script `.sh`, `mvnw`, `Dockerfile` e `nginx.conf` |
| **Runtime container** | Docker Engine + Docker Compose v2 (`docker compose`) | Necessario per costruire ed eseguire i 4 container |
| **Shell POSIX** | `bash` e `psql` non richiesti sull'host in modalità Compose | Su Windows è sufficiente **Git Bash** per eseguire `backend/scripts/carica-dataset.sh` (usa `psql` dentro il container `db`) |
| **CPU e RAM** | 2 vCPU, almeno **4 GB di RAM libera** | `compose.yml` riserva `2g` di memoria a `ai-service` per il modello NLP |
| **Spazio su disco** | ~3–4 GB liberi | Immagini Docker, dipendenze Java/Node/PyTorch CPU e cache `hf_model_cache` |
| **Rete** | Connessione Internet solo al primo build e al primo download del modello NLP | Dopo il build e la preparazione di `hf_model_cache`, il sistema opera interamente offline in locale |
| **Porte locali** | `127.0.0.1:443` e `127.0.0.1:80` libere (oppure porte alternative in `.env`) | Configurabili tramite `FRONTEND_HTTPS_PORT` e `FRONTEND_HTTP_PORT` |

---

## 4. Configurazione delle variabili d'ambiente (`.env`)

Tutte le impostazioni di ambiente sono definite nel template [`.env.example`](../../.env.example).

1. Copiare il template nella root del repository:
   - **Linux / macOS / Git Bash:**
     ```bash
     cp .env.example .env
     ```
   - **Windows PowerShell:**
     ```powershell
     Copy-Item .env.example .env
     ```

2. Generare due segreti casuali distinti per `POSTGRES_PASSWORD` e `JWT_SECRET` (almeno 32 byte):
   ```bash
   python -c "import secrets; print(secrets.token_hex(32))"
   ```
   *(Eseguire il comando due volte per ottenere due valori diversi.)*

3. Valorizzare il file `.env` senza mai versionarlo in Git (`.env` è escluso da `.gitignore`):

| Variabile | Predefinito (`.env.example`) | Obbligatoria | Descrizione |
|---|---|---|---|
| `POSTGRES_DB` | `ineed` | Sì | Nome del database PostgreSQL |
| `POSTGRES_USER` | `ineed_user` | Sì | Utente amministratore del database in Compose |
| `POSTGRES_PASSWORD` | *(vuota)* | **Sì** | Password del database (`Compose` rifiuta valori mancanti/vuoti) |
| `JWT_SECRET` | *(vuota)* | **Sì** | Chiave HMAC-SHA per la firma JWT (minimo 32 byte) |
| `AI_SERVICE_URL` | `http://ai-service:8000` | Sì | URL interno del microservizio AI su `ineed-network` |
| `JPA_DDL_AUTO` | `validate` | Sì | Strategia DDL Hibernate (`update` solo alla prima inizializzazione, poi `validate`) |
| `AI_MODEL_NAME` | `sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2` | Sì | Identificativo del modello SentenceTransformer |
| `HF_HOME` | `/cache/huggingface` | Sì | Directory di cache Hugging Face montata su `hf_model_cache` |
| `VITE_API_BASE_URL` | `/api/v1` | Sì | Prefisso API usato dalla SPA dietro il reverse proxy Nginx |
| `FRONTEND_BIND_ADDRESS` | `127.0.0.1` | Sì | Indirizzo di bind locale (loopback) delle porte Nginx |
| `FRONTEND_HTTPS_PORT` | `443` | Sì | Porta HTTPS locale pubblicata sull'host |
| `FRONTEND_HTTP_PORT` | `80` | Sì | Porta HTTP locale (reindirizzata con `301` verso HTTPS) |

> **Avvertenza sul volume `postgres_data`:** `POSTGRES_PASSWORD` viene applicata da PostgreSQL solo alla creazione iniziale del volume. Modificare `.env` in seguito non aggiorna automaticamente la password di un database già inizializzato.

---

## 5. Installazione e primo avvio da ambiente pulito

### 5.1 Inizializzazione dello schema PostgreSQL e avvio dei container

Lo schema relazionale è generato da Hibernate a partire dalle entity JPA. Su un database vuoto:

1. Nel file `.env`, impostare temporaneamente:
   ```env
   JPA_DDL_AUTO=update
   ```
2. Costruire le immagini e avviare lo stack in background dalla root del repository:
   ```bash
   docker compose up -d --build
   ```
3. Verificare che tutti e quattro i servizi raggiungano lo stato `healthy`:
   ```bash
   docker compose ps
   ```
4. Riportare immediatamente in `.env` la validazione rigorosa dello schema e riapplicare il solo `backend-api`:
   ```env
   JPA_DDL_AUTO=validate
   ```
   ```bash
   docker compose up -d backend-api
   docker compose ps
   ```

### 5.2 Primo download, warm-up e verifica cache del Modulo AI (`hf_model_cache`)

All'avvio del container `ai-service`, l'endpoint `/health` verifica la disponibilità del servizio HTTP FastAPI ma **non precarica in memoria il modello NLP** (caricamento *lazy* alla prima inferenza). Dopo un avvio a freddo senza cache, il primo download e caricamento di `paraphrase-multilingual-MiniLM-L12-v2` può superare il timeout di `8 s` configurato in `ModuloAIAdapter` lato backend, generando un temporaneo `503 Service Unavailable` alla primissima ricerca di Host idonei; dalla richiesta successiva l'inferenza su CPU scende stabilmente sotto il secondo.

Per precaricare il modello nel volume persistente `hf_model_cache` e verificarne l'uso offline:

1. Primo download e inferenza CPU (richiede accesso a Hugging Face se `hf_model_cache` è vuoto):
   ```bash
   docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu'); print(m.encode(['test tecnico']).shape)"
   ```
   Output atteso: `(1, 384)`.
2. Verifica dell'esecuzione **solo da cache locale** (`local_files_only=True`):
   ```bash
   docker compose exec -T ai-service python -c "from app.config import settings; from sentence_transformers import SentenceTransformer; m = SentenceTransformer(settings.ai_model_name, device='cpu', local_files_only=True); print(m.encode(['test tecnico']).shape)"
   ```
   Output atteso: `(1, 384)`.
3. Per verificare la persistenza di `hf_model_cache` tra riavvii, arrestare e riavviare senza `-v` (`docker compose down && docker compose up -d`) e ripetere il comando con `local_files_only=True`.

### 5.3 Caricamento del dataset dimostrativo

L'applicazione non inserisce dati all'avvio. Per popolare il database con gli 11 account dimostrativi e le situazioni iniziali dei cinque casi d'uso (vedi [backend/DATASET.md](../../backend/DATASET.md)):

```bash
backend/scripts/carica-dataset.sh demo
```

*(Su Windows PowerShell, avviare tramite Git Bash: `bash backend/scripts/carica-dataset.sh demo`.)*

Lo script esegue in un'unica transazione `00_reset.sql` e `01_dataset_dimostrativo.sql` dentro il container `db`. Per protezione:
- rifiuta di scrivere il dataset dimostrativo su un database il cui nome contenga `test` (es. `ineed_test`);
- se il database di sviluppo contiene già dati non dimostrativi (`id_utente not like 'U-DEMO-%'`), richiede la conferma esplicita:
  ```bash
  backend/scripts/carica-dataset.sh demo --conferma
  ```

---

## 6. Verifica dell'installazione e accesso HTTPS locale

1. **Verifica salute Nginx (HTTPS):**
   ```bash
   curl -k https://localhost/healthz
   ```
   Output atteso: `ok`.
2. **Verifica instradamento API backend:**
   ```bash
   curl -k https://localhost/api/v1/health
   ```
   Output atteso: JSON di stato con `"status":"UP"` (HTTP `200`).
3. **Verifica reindirizzamento HTTP → HTTPS:**
   ```bash
   curl -I http://localhost/
   ```
   Output atteso: `HTTP/1.1 301 Moved Permanently` verso `https://localhost/`.
4. **Accesso da browser:** aprire `https://localhost/` con un browser moderno compatibile HTML5/CSS3/JS (`RNF_I_1`). Il container `frontend-web` genera automaticamente all'avvio un certificato self-signed in `/etc/nginx/certs/`; accettare l'avviso di sicurezza locale del browser per accedere alla pagina di login.

> Per i dettagli operativi di login, credenziali degli account dimostrativi e flussi dei cinque casi d'uso, consultare il [Manuale d'Uso](ManualeUso.md).

---

## 7. Gestione operativa e sviluppo locale

| Operazione | Comando |
|---|---|
| Stato dei container | `docker compose ps` |
| Log in tempo reale (es. backend o AI) | `docker compose logs -f backend-api ai-service` |
| Arresto pulito preservando database e cache AI | `docker compose down` |
| Riavvio rapido senza ricostruzione | `docker compose up -d` |
| Reset completo (**elimina anche `postgres_data` e `hf_model_cache`**) | `docker compose down -v` |
| Esposizione locale porte interne (`db` `5432`, `ai-service` `8000`, `backend-api` `8080` su `127.0.0.1`) | `docker compose -f compose.yml -f compose.dev.yml up -d` |

- **Compatibilità dietro reverse proxy esterno:** [`frontend/nginx.conf`](../../frontend/nginx.conf) include anche il listener HTTP interno sulla porta `8081` (non esposta né in `compose.yml` né in `compose.test.yml`) con propagazione di `X-Forwarded-Proto`.
- **Avvio individuale dei servizi fuori Docker e test automatici (`backend`, `frontend`, `ai-service`, Selenium):** consultare [README.md](../../README.md) e [docs/test/collaudo/README.md](../test/collaudo/README.md).

---

## 8. Risoluzione dei problemi comuni

| Sintomo | Causa probabile | Soluzione |
|---|---|---|
| `docker compose` fallisce con `Set POSTGRES_PASSWORD in .env` o `Set JWT_SECRET in .env` | File `.env` assente o segreti vuoti | Creare `.env` da `.env.example` e valorizzare entrambe le variabili con segreti casuali distinti |
| `backend-api` non diventa `healthy` con errore Hibernate (`missing table`) | Primo avvio eseguito su volume vuoto con `JPA_DDL_AUTO=validate` | Impostare `JPA_DDL_AUTO=update` in `.env`, eseguire `docker compose up -d backend-api`, attendere `healthy`, poi ripristinare `validate` |
| Errore `503` alla primissima esecuzione di *Cerca Host idonei* | Primo caricamento a freddo del modello `MiniLM` oltre il timeout di `8 s` | Eseguire il comando di warm-up (§5.2) e ripetere la ricerca; dalla seconda chiamata il modello è in cache |
| Avviso browser «Connessione non privata / certificato non sicuro» | Certificato TLS self-signed generato da `frontend-web` per `localhost` | Normale in ambiente locale universitario: procedere scegliendo l'eccezione nel browser |
| Errore di binding porte `80` o `443` già occupate sull'host | Altro web server attivo in locale | Liberare le porte oppure cambiare `FRONTEND_HTTPS_PORT` / `FRONTEND_HTTP_PORT` in `.env` |
| Errore `/usr/bin/env: 'sh\r'` su script in Windows | Checkout effettuato con fine riga CRLF | Verificare `git config core.autocrlf` e riallineare i file secondo [`.gitattributes`](../../.gitattributes) (`eol=lf`) |

---

## 9. Riferimenti

- [README principale del repository](../../README.md)
- [Manuale d'Uso](ManualeUso.md)
- [Dataset dimostrativo e di testing](../../backend/DATASET.md)
- [Accesso utente e autorizzazioni (backend)](../../backend/AUTENTICAZIONE.md)
- [Mapping Hardware-Software (SDD §3.3)](../sdd/MappingHardwareSoftware.md)
- [Criteri di Pass/Fail (TP §5)](../test/tp/CriteriPassFail.md)
- [Test Incident Report (TIR)](../test/collaudo/TIR.md) e [Test Summary Report (TSR)](../test/collaudo/TSR.md)
