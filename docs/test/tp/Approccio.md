# 6 Approccio

## 6.1 Tecnica di progettazione: Category Partition

Tutti i test case sono progettati con il Category Partition, metodo black-box che parte dalla specifica funzionale e rende sistematico il partizionamento del dominio di input. Per ogni caso d'uso si seguono i passi del metodo:

- **Scomposizione in funzioni testabili**: ogni caso d'uso è una funzione testabile in modo indipendente; a livello di unità le funzioni sono i metodi pubblici dei Service.
- **Parametri e oggetti d'ambiente**: i parametri sono i campi dei moduli, corrispondenti agli attributi delle entity dell'ODD; gli oggetti d'ambiente sono gli stati del sistema che influenzano l'esito (record presenti nel database, stato delle entity, disponibilità del Modulo AI e del database).
- **Categorie**: proprietà rilevanti di ogni parametro, ricavate dal RAD (flussi di errore, vincoli dei requisiti, statechart): valorizzazione, formato, lunghezza, relazione con altre date, stato.
- **Scelte**: classi di valori di ogni categoria, comprese le scelte di confine (es. data di fine uguale alla data di inizio) e quelle di errore.
- **Vincoli**: [property] e [if] eliminano le combinazioni impossibili; [error] marca gli input che il sistema deve rifiutare; [single] marca i casi rari o ridondanti da coprire una sola volta.
- **Test frame**: si generano le combinazioni ammesse dai vincoli, più un frame per ogni scelta [error] e [single].
- **Test case**: per ogni frame si scelgono valori concreti e si scrive l'oracolo prima dell'esecuzione.

## 6.2 Livelli di test

- **Test di unità**: ogni metodo pubblico dei Service (punto di accesso del pattern Façade) viene testato in isolamento, sostituendo i repository con mock. Anche a questo livello si usa il Category Partition, come richiesto da RNF_I_3: i parametri sono gli argomenti dei metodi, che possono avere categorie e casi limite propri (per esempio coprePeriodo(a, inizio, fine)). I test di unità verranno progettati durante la fase di implementazione; la TCS specifica i test case di sistema della sezione 9.
- **Test di integrazione**: verifica le interfacce tra sottosistemi e tra livelli dell'architettura, seguendo la strategia bottom-up della sezione 6.3 e riusando i test frame delle specifiche.
- **Test di sistema (funzionale)**: ogni caso d'uso viene eseguito sul sistema completo, attraverso l'interfaccia web o le API REST, con i test case della sezione 9.
- **Test di prestazione**: limitato alla misura del requisito RNF_P_1 durante l'esecuzione dei frame validi di TC_GM_1.

## 6.3 Strategia di integrazione

La strategia scelta è **bottom-up**. L'SDD descrive un'architettura a strati chiusa, in cui ogni livello usa solo i servizi del livello immediatamente sottostante, e un sistema orientato agli oggetti in cui i Service svolgono il ruolo di Façade. In questa struttura conviene partire dal livello più basso e risalire. Ogni livello viene integrato dopo che i livelli sottostanti sono stati verificati, e servono solo driver, che coincidono con le classi di test che invocano i Service: non è necessario scrivere stub per i livelli inferiori, che sono le componenti più costose da simulare. Lo svantaggio tipico della strategia, cioè il fatto che i livelli di controllo e di interfaccia vengono testati per ultimi, è attenuato perché i frame dei casi d'uso sono già esercitati a livello di Service. L'unica eccezione è il Modulo AI, servizio esterno sostituito da uno stub fino alla fase finale.

L'integrazione procede nelle fasi seguenti:

| Fase | Componenti integrate | Driver e stub | Verifiche |
|---|---|---|---|
| 1 | Interfacciamento dati persistenti + Storage: repository ed entity su PostgreSQL di test | Classi di test JUnit come driver | Mappatura delle entity, query derivate (findByCittaAndZona, existsByGuestAndStato, findByFiltri, findByHost) |
| 2 | Service senza dipendenze da altri Service: RichiestaAbitativaService, AlloggioService, ConvivenzaService, AutenticazioneService | Driver JUnit sui metodi dei Service | Frame di TC_GR_1, TC_GA_1, TC_GC_1 a livello di Service |
| 3 | MatchingService (usa AlloggioService) | Driver JUnit; stub di ModuloAIClient | Frame di TC_GM_1 fino alla graduatoria |
| 4 | PropostaAbbinamentoService (usa MatchingService e RichiestaAbitativaService; salva la convivenza tramite ConvivenzaRepository) | Driver JUnit; stub di ModuloAIClient | Frame di TC_GM_1 (invio) e TC_GM_2 |
| 5 | Livello Control: @RestController con Spring Security e JWT | MockMvc come driver | Codici HTTP, payload JSON, controllo dei permessi per ruolo |
| 6 | Modulo AI reale tramite ModuloAIAdapter | Rimozione dello stub | Contratto JSON (RNF_IN_1), ordinamento, frame MA1 e MA2; risposta malformata simulata al confine HTTP di ModuloAIAdapter |
| 7 | Client Layer (SPA React) | Selenium WebDriver come driver | Test di sistema dei cinque casi d'uso |

## 6.4 Stub e driver

| Componente | Tipo | Comportamento |
|---|---|---|
| Stub di ModuloAIClient | Stub | Implementa la stessa interfaccia di ModuloAIAdapter e restituisce punteggi predefiniti e diversi per ogni coppia Host-Guest, così da rendere verificabile l'ordinamento; per il frame MA2 solleva un'eccezione, come farebbe l'Adapter in caso di errore |
| Server HTTP simulato del Modulo AI | Stub | Risponde alle richieste di ModuloAIAdapter con JSON valido, malformato o con un errore HTTP, per verificare la conversione dei dati nella fase 6 |
| Mock dei repository (Mockito) | Stub | Restituiscono i dati previsti dal frame nei test di unità dei Service; sollevano un'eccezione di accesso ai dati per i frame ST2 |
| Mock dei Service | Stub | Sostituiscono i Service usati da altri Service o dai Controller, restituendo risultati predefiniti dal frame. |
| Classi di test JUnit per Service | Driver | Invocano i metodi dei Service con i valori del frame e confrontano il risultato con l'oracolo |
| MockMvc | Driver | Invia richieste HTTP ai @RestController con token JWT di ruoli diversi |
| Selenium WebDriver | Driver | Esegue i flussi di eventi sull'interfaccia web come farebbe l'attore |

## 6.5 Dati di test

Prima di ogni suite il database di test viene reinizializzato con uno script di popolamento che riprende i dati degli scenari del RAD, così che i test case siano ripetibili e leggibili come scenari:

- Guest: Marco Rossi, Luca, Sara, Andrea Neri, Davide Moretti, Elena Conti; Host: Emanuele Russo, Giulia Bianchi, Marta Verdi, Chiara Galli, Paolo Ferri; Operator: Luigi, Jean Claude;
- aree geografiche: Milano – Navigli, Milano – Isola, Milano – Città Studi;
- convivenze CV-2027-0001 (Marta Verdi – Andrea Neri, ATTIVA) e CV-2027-0002 (Chiara Galli – Davide Moretti, ATTIVA), più una convivenza CONCLUSA iniziata nel 2026, per i frame FS3;
- proposta PA-2027-0005 (Giulia Bianchi – Luca, esitoHost ACCETTATA, esitoGuest IN_ATTESA) e le varianti di stato richieste dai frame di TC_GM_1 e TC_GM_2 (per esempio le proposte pendenti registrate dagli script di setup di IP2 e IP3).
