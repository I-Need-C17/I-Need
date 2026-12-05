# 8 Materiali di testing

## 8.1 Hardware

- Postazioni di sviluppo dei Team Members.
- Connessione a Internet per il primo download del modello AI.

## 8.2 Software

| Strumento | Versione | Utilizzo |
|---|---|---|
| Java / Spring Boot | 17+ / 3.x | Esecuzione del backend da testare |
| JUnit | 5 | Driver dei test di unità e di integrazione |
| Mockito | 5 | Mock dei repository e stub del Modulo AI |
| Spring Boot Test (MockMvc) | 3.x | Test del livello Control e delle API REST |
| Selenium WebDriver | 4 | Test di sistema sull'interfaccia web |
| Google Chrome, Mozilla Firefox | Ultima versione stabile | Browser per i test di sistema (RNF_I_1) |
| PostgreSQL | 15 | Database di test dedicato, reinizializzato prima di ogni suite |
| Docker, Docker Compose | Ultima versione stabile | Ambiente di test con i quattro container dell'SDD |
| Python, FastAPI | 3.11+ | Esecuzione del Modulo AI nella fase 6 di integrazione |
| Git, GitHub (Issues) | — | Versionamento dei test e tracciamento degli incident |

## 8.3 Ambienti

- **Ambiente di sviluppo**: frontend eseguito localmente con hot-reload e backend avviato dall'IDE; usato per i test di unità.
- **Ambiente di test**: stack Docker Compose che replica la configurazione di produzione descritta nell'SDD (frontend-web, backend-api, ai-service, db sulla rete dedicata ineed-test-network, definita come ineed-network in compose.test.yml), con un database di test separato da quello di sviluppo; usato per i test di integrazione e di sistema.
