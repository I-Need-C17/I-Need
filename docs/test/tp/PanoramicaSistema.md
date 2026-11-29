# 3 Panoramica del sistema

I-Need è una piattaforma web che digitalizza la gestione dei programmi di coabitazione solidale promossi da FHS, mettendo in relazione Host, Guest e Operator. Come descritto nell'SDD, il sistema adotta un'architettura a strati su tre livelli:

- **Client Layer**: Single Page Application in React e Bootstrap, che contiene gli oggetti boundary del RAD;
- **Business Layer**: Spring Boot 3 con Spring Security, organizzato in Control (@RestController, validazione e controllo dei permessi tramite JWT) e Service (@Service, logica di business e transazioni);
- **Data Layer**: repository Spring Data JPA ed entity che mappano le tabelle del database.

Ai tre livelli si affiancano due moduli esterni: il database **PostgreSQL**, accessibile solo dal Data Layer, e il **Modulo AI**, microservizio FastAPI che calcola il punteggio di compatibilità e riceve i dati dal Business Layer tramite HTTP e JSON.

## 3.1 Sottosistemi e componenti oggetto di test

La tabella riporta i sottosistemi dell'SDD, le componenti del Class Diagram ristrutturato che li realizzano e i casi d'uso che li coinvolgono.

| Sottosistema | Componenti principali | Casi d'uso | Ruolo nel testing |
|---|---|---|---|
| Autenticazione | AutenticazioneService, UtenteRegistratoRepository, UtenteRegistrato, Ruolo | Tutti | Prerequisito: login e verifica del ruolo sono precondizioni dei test; il controllo dei permessi è verificato nei frame di errore sul ruolo |
| Gestione richieste abitative | RichiestaAbitativaService, RichiestaAbitativaRepository, AreaGeograficaRepository, RichiestaAbitativa, AreaGeografica | UC_GR_1, UC_GM_1, UC_GM_2 | Oggetto di test |
| Gestione abitazione | AlloggioService, AlloggioRepository, Alloggio | UC_GA_1, UC_GM_1 | Oggetto di test |
| Gestione matching | MatchingService, ModuloAIClient, ModuloAIAdapter | UC_GM_1 | Oggetto di test |
| Gestione proposte | PropostaAbbinamentoService, PropostaAbbinamentoRepository, PropostaAbbinamento, Domanda, Risposta, QuestionarioPreferenze | UC_GM_1, UC_GM_2 | Oggetto di test |
| Gestione convivenza | ConvivenzaService, ConvivenzaRepository, Convivenza | UC_GC_1, UC_GM_2 | Oggetto di test |
| Modulo AI | Microservizio FastAPI | UC_GM_1 | Sostituito da stub nei test di unità e nelle prime fasi di integrazione; verificato solo nel contratto JSON |
| Interfacciamento dati persistenti | Repository Spring Data JPA ed entity JPA | Tutti | Oggetto di test nella prima fase di integrazione |
| Storage | PostgreSQL 15 | Tutti | Database di test dedicato |
