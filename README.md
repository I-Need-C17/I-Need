<div align="center">
  <img src="frontend/public/logo-ineed.svg" alt="I-Need" width="220">

  <h1>I-Need</h1>
  <p><strong>Coabitazione solidale, compatibilità e supervisione umana.</strong></p>
  <p>Università degli Studi di Salerno · Gestione dei Progetti Software (GPS) / Ingegneria del Software (IS) · Team C17</p>

  <a href="https://github.com/I-Need-C17/I-Need/actions/workflows/ci.yml"><img src="https://github.com/I-Need-C17/I-Need/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a>
  <a href="https://github.com/I-Need-C17/I-Need/actions/workflows/sonarqube.yml"><img src="https://github.com/I-Need-C17/I-Need/actions/workflows/sonarqube.yml/badge.svg?branch=main" alt="SonarQube workflow"></a>
  <img src="https://img.shields.io/badge/MVP-1.0.0-blue" alt="Versione MVP 1.0.0">
  <img src="https://img.shields.io/badge/Deployment-locale-lightgrey" alt="Deployment locale">

  <br>
  <a href="https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need"><img src="https://sonarcloud.io/api/project_badges/measure?project=I-Need-C17_I-Need&amp;metric=alert_status" alt="Quality Gate"></a>
  <a href="https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need"><img src="https://sonarcloud.io/api/project_badges/measure?project=I-Need-C17_I-Need&amp;metric=coverage" alt="Coverage"></a>
  <a href="https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need"><img src="https://sonarcloud.io/api/project_badges/measure?project=I-Need-C17_I-Need&amp;metric=reliability_rating" alt="Reliability Rating"></a>
  <a href="https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need"><img src="https://sonarcloud.io/api/project_badges/measure?project=I-Need-C17_I-Need&amp;metric=security_rating" alt="Security Rating"></a>
  <a href="https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need"><img src="https://sonarcloud.io/api/project_badges/measure?project=I-Need-C17_I-Need&amp;metric=sqale_rating" alt="Maintainability Rating"></a>

  <p><a href="#funzionalità">Funzionalità</a> · <a href="#architettura">Architettura</a> · <a href="#avvio-rapido">Avvio rapido</a> · <a href="#documentazione">Documentazione</a> · <a href="#testing-e-qualità">Testing</a></p>
</div>

## Il progetto

**I-Need** è una piattaforma web per la coabitazione solidale che mette in relazione chi offre uno spazio abitativo (**Host**) e chi cerca una sistemazione (**Guest**), con la supervisione di un **Operator**.

Il sistema supporta la selezione degli abbinamenti attraverso filtri di idoneità e un modulo di calcolo della compatibilità basato sulle risposte ai questionari, integrando tecniche di Natural Language Processing (NLP). La decisione di inviare una proposta resta all'Operator; la sua accettazione compete a Host e Guest.

Il progetto nasce nell'ambito dei corsi universitari GPS e IS e comprende analisi dei requisiti, progettazione, implementazione, verifica e validazione del Minimum Viable Product (MVP).

## Funzionalità

| Ruolo | Funzionalità implementate |
| --- | --- |
| **Guest** | Inserimento della richiesta abitativa; consultazione e risposta alle proposte di abbinamento. |
| **Host** | Registrazione dell'alloggio e della disponibilità; consultazione e risposta alle proposte di abbinamento. |
| **Operator** | Ricerca degli Host idonei, graduatoria di compatibilità, invio delle proposte e consultazione delle convivenze. |

L'MVP comprende cinque casi d'uso e autenticazione mediante account preconfigurati, con autorizzazioni distinte per ruolo. Il [Manuale d'Uso](docs/manuali/ManualeUso.md) illustra tutti i flussi e gli account dimostrativi.

## Architettura

Il sistema separa presentazione, logica applicativa, persistenza e calcolo della compatibilità. Docker Compose orchestra quattro servizi su una rete interna; soltanto Nginx espone l'accesso HTTPS locale.

```mermaid
flowchart LR
    U["Browser"]
    subgraph D["Docker Compose · rete interna"]
        F["Nginx / React SPA"]
        B["Spring Boot · API REST"]
        A["FastAPI · Modulo AI / NLP"]
        P[("PostgreSQL")]
        F -->|"/api/v1/"| B
        B -->|"HTTP / JSON"| A
        B -->|"JPA / Hibernate"| P
    end
    U -->|"HTTPS"| F
```

Il diagramma è una vista sintetica del deployment; per le specifiche complete consultare il [SDD](docs/sdd/README.md).

### Stack tecnologico

| Componente | Tecnologie |
| --- | --- |
| Frontend | React 18, JavaScript, Vite 6, Bootstrap 5, React Router |
| Backend | Java 17, Spring Boot 3.4.5, Spring Security, JWT, Spring Data JPA, Maven |
| Modulo AI | Python 3.11, FastAPI, scikit-learn, Sentence Transformers, PyTorch CPU |
| Persistenza | PostgreSQL 15 |
| Infrastruttura | Docker Compose, Nginx, HTTPS locale |
| Testing e qualità | JUnit, JaCoCo, Vitest, pytest, Selenium, GitHub Actions, SonarQube Cloud |

Il modulo AI utilizza il modello multilingue `paraphrase-multilingual-MiniLM-L12-v2` per l'elaborazione semantica delle risposte libere. Non accede direttamente al database.

## Avvio rapido

**Prerequisiti:** Git, Docker con Compose v2, almeno 4 GB di RAM libera e connessione Internet per il primo build e il download del modello. Su Windows utilizzare Git Bash per gli script shell.

### 1. Clonare e configurare

```bash
git clone https://github.com/I-Need-C17/I-Need.git
cd I-Need
cp .env.example .env
```

Su PowerShell usare `Copy-Item .env.example .env`.

Nel file `.env` impostare due segreti casuali distinti per `POSTGRES_PASSWORD` e `JWT_SECRET` (almeno 32 byte; ad esempio generando due volte `python -c "import secrets; print(secrets.token_hex(32))"`). Non versionare il file. Per il primo avvio su un database vuoto impostare temporaneamente `JPA_DDL_AUTO=update`.

### 2. Avviare lo stack

```bash
docker compose up -d --build
docker compose ps
```

Quando tutti i servizi sono healthy, riportare `JPA_DDL_AUTO=validate` nel file `.env` e riapplicare la configurazione:

```bash
docker compose up -d backend-api
docker compose ps
```

Seguire il [Manuale di Installazione, §5.2](docs/manuali/ManualeInstallazione.md#52-primo-download-warm-up-e-verifica-cache-del-modulo-ai-hf_model_cache) per scaricare e verificare il modello NLP. Il primo caricamento a freddo può causare un timeout temporaneo durante la ricerca degli Host.

### 3. Caricare il dataset dimostrativo

Dopo che il backend è nuovamente healthy:

```bash
bash backend/scripts/carica-dataset.sh demo
```

Il dataset contiene 11 account fittizi e situazioni iniziali per i cinque casi d'uso. Il caricamento ripristina i dati: consultare le [protezioni e istruzioni del dataset](backend/DATASET.md) prima di utilizzarlo su un database non vuoto.

### 4. Accedere all'applicazione

Aprire **[https://localhost/](https://localhost/)** e accettare l'avviso del certificato self-signed generato per il deployment locale.

| Ruolo | Email dimostrativa |
| --- | --- |
| Guest | `irene.sala@demo.ineed.example` |
| Host | `silvia.rinaldi@demo.ineed.example` |
| Operator | `francesca.leone@demo.ineed.example` |

Password comune dei soli account dimostrativi: `Demo.Ineed2027`.

Per arrestare lo stack preservando dati e cache: `docker compose down`.

> Per la procedura completa, la configurazione, il warm-up NLP e la risoluzione dei problemi consultare il [Manuale di Installazione](docs/manuali/ManualeInstallazione.md). Per le istruzioni di sviluppo, build, test e coverage consultare la [Guida tecnica di sviluppo](docs/guida-sviluppo.md).

## Struttura del repository

```text
I-Need/
├── frontend/       # SPA React e reverse proxy Nginx
├── backend/        # API REST, logica applicativa e persistenza
├── ai-service/     # Microservizio di compatibilità
├── docs/           # Artefatti progettuali, test e manuali
├── test-env/       # Ambiente e strumenti di collaudo
├── .github/        # CI, workflow agentici e template
├── compose.yml     # Deployment locale
├── compose.dev.yml # Configurazione di sviluppo
└── compose.test.yml # Ambiente isolato di collaudo
```

## Documentazione

La documentazione versionata costituisce la baseline di riferimento per requisiti, design e testing.

| Documento | Contenuto |
| --- | --- |
| [RAD](docs/rad/README.md) | Requirements Analysis Document: requisiti, scenari, casi d'uso e modelli |
| [SDD](docs/sdd/README.md) | System Design Document: architettura, sottosistemi, persistenza e deployment |
| [ODD](docs/odd/README.md) | Object Design Document: Class Diagram e design pattern |
| [TP](docs/test/tp/README.md) | Test Plan |
| [TCS](docs/test/tcs/README.md) | Test Case Specification e tracciabilità |
| [TIR](docs/test/collaudo/TIR.md) / [TSR](docs/test/collaudo/TSR.md) | Incident ed esiti del collaudo |
| [Manuale di Installazione](docs/manuali/ManualeInstallazione.md) | Configurazione, deployment e verifiche |
| [Manuale d'Uso](docs/manuali/ManualeUso.md) | Account dimostrativi e guida ai casi d'uso |
| [Guida tecnica di sviluppo](docs/guida-sviluppo.md) | Build, test, coverage, CI e configurazione del workflow |

Consultare anche l'[indice completo](docs/README.md) e i [contratti applicativi](docs/contratti/).

## Testing e qualità

La pipeline [CI](https://github.com/I-Need-C17/I-Need/actions/workflows/ci.yml) esegue build, test e generazione dei report di coverage dei tre componenti. Il workflow [SonarQube Cloud](https://github.com/I-Need-C17/I-Need/actions/workflows/sonarqube.yml) analizza gli artefatti della CI sullo stesso commit. Le metriche aggiornate sono disponibili nella [dashboard SonarQube Cloud](https://sonarcloud.io/project/overview?id=I-Need-C17_I-Need).

Il collaudo di sistema utilizza Selenium WebDriver e un ambiente Docker Compose isolato. Secondo il [Test Summary Report](docs/test/collaudo/TSR.md), la regressione finale del **5 dicembre 2026** sulla revisione `8282e46` ha registrato:

| Verifica | Esito documentato |
| --- | --- |
| Test case di sistema — Chrome | 44/44 superati |
| Test case di sistema — Firefox | 44/44 superati |
| Prestazioni del matching (modello già caricato) | 30/30 misure entro 10 s |
| Incident | 4 risolti; 1 residuo di gravità bassa accettato |

Il test di indisponibilità del modulo AI è stato eseguito con il servizio simulato, come previsto dalla procedura MA2. Per dettagli, limiti ed approvazione formale fare riferimento al TSR e al [collaudo di sistema](docs/test/collaudo/README.md).

## Processo di sviluppo

Il progetto integra le pratiche di Software Engineering e Project Management con un workflow agentico basato su GitHub Copilot:

- **Pianificatore:** analisi del task e dei modelli, proposta del piano.
- **Implementatore:** realizzazione delle modifiche autorizzate.
- **Tester:** progettazione ed esecuzione indipendente dei test derivati dalle specifiche.
- **Revisore:** supporto alla valutazione tecnica della Pull Request.

Il team mantiene responsabilità e controllo sulle decisioni: approvazione dei piani, tracciabilità tramite Issue e Pull Request, revisione umana indipendente e merge manuale dopo i controlli previsti.

Riferimenti: [AGENTS.md](AGENTS.md), [profili degli agenti](.github/agents/), [guida operativa](docs/agentic-workflow-iterazioni.md).

## Team e contesto accademico

**Team C17 — I-Need**
Università degli Studi di Salerno
Gestione dei Progetti Software / Ingegneria del Software

I contributi al repository sono consultabili nella [cronologia GitHub](https://github.com/I-Need-C17/I-Need/graphs/contributors).

## Stato del progetto

MVP universitario, versione di consegna prevista **1.0.0**. Il deployment è esclusivamente locale, destinato a dimostrazione e collaudo accademico; non è previsto un servizio pubblico in produzione.
