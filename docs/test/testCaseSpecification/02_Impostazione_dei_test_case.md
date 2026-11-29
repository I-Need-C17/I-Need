# 2 Impostazione dei test case

## 2.1 Struttura delle schede

Ogni test case è descritto da una scheda che raccoglie le sette voci della test case specification. La corrispondenza tra le voci dello standard e i campi della scheda è la seguente.

| Voce | Campo della scheda | Contenuto |
|---|---|---|
| Test case specification identifier | Test case ID | Codice univoco TC_<suite>.<n>, ereditato dal Test Plan |
| Test items | Test item | Caso d'uso e flusso esercitato, requisiti verificati |
| Input specifications | Pre-condizione e Flusso di eventi (tabella Input/Valore) | Stato iniziale del sistema e valori concreti di input, cioè il test frame tradotto in dati |
| Output specifications | Oracolo | Output, messaggi e stato finale del database attesi |
| Environmental needs | Ambiente | Livello di esecuzione, driver, stub e dataset; il resto è comune (sezione 2.3) |
| Special procedural requirements | Pre-condizione e Flusso di eventi | Passi di setup (script, arresto di un container, attivazione di uno stub) ed esecuzione |
| Intercase dependencies | Dipendenze | Test case che devono precedere quello descritto |

## 2.2 Notazione del Category Partition e tracciabilità

Le specifiche adottano le annotazioni del metodo di Ostrand e Balcer:

- **[property X]**: la scelta assegna la proprietà X al frame;
- **[if X]**: la scelta è usata solo se il frame parziale possiede già la proprietà X;
- **[error]**: la scelta provoca un errore; genera un solo frame, non combinato con le altre categorie;
- **[single]**: situazione rara o ridondante; genera un solo frame, non combinato.

Il numero di frame di una suite è dato dalle combinazioni ammesse dai selettori più un frame per ogni scelta [error] e [single]. Secondo le convenzioni del Test Plan (sezione 2.4), il frame di un test case è la sequenza dei codici delle scelte (es. SG1-CO1-PE1-ST1-AF1); per i frame [error] e [single] si riporta solo il codice della scelta, perché il frame generato è costituito dalla sola scelta annotata e non viene combinato con le altre categorie.

Per eseguire un frame isolato servono comunque dati concreti anche per i parametri che il frame non fissa. La pre-condizione della scheda li riporta come «valori di setup»: sono valori validi scelti dal tester per rendere eseguibile e osservabile la scelta annotata, non fanno parte del frame e non costituiscono una combinazione con altre scelte. Per esempio, TC_GC_1.5 ha frame RS2: lo stato «Conclusa» e l'intervallo di febbraio 2027 sono i valori di setup che producono l'elenco vuoto richiesto da RS2, e non le scelte FS3 e PI2.

Convenzioni UI. «Cerca Host idonei» segue UC_GM_1 e il Test Plan e corrisponde a «Cerca Host compatibili» in SC_GM_1/2. «Torna alle proposte» segue gli scenari e corrisponde a «Torna all’elenco» del flusso 5.c di UC_GM_2. Le etichette si riferiscono alle stesse azioni nei rispettivi flussi.

La colonna Esito esprime il raggiungimento dell’obiettivo del caso d’uso. «Errato» si applica anche all’annullamento senza completamento. Il test passa quando l’esito e il comportamento effettivo coincidono con l’oracolo.

Il nome del test case rimanda alla suite e quindi al caso d'uso; il frame rimanda alle scelte della specifica; il campo Test item rimanda al flusso del RAD e ai requisiti. Gli stessi codici saranno usati nel TIR e nel TSR.

## 2.3 Requisiti d'ambiente comuni

Salvo diversa indicazione nella scheda, ogni test case richiede l'ambiente di test descritto nella sezione 8 del Test Plan:

- stack Docker Compose che replica la configurazione di produzione dell'SDD: container frontend-web (Nginx), backend-api (Spring Boot 3, Java 17+), ai-service (FastAPI, Python 3.11+) e db (PostgreSQL 15) sulla rete ineed-network, con un database di test separato da quello di sviluppo;
- browser Google Chrome o Mozilla Firefox, ultima versione stabile (RNF_I_1), pilotati da Selenium WebDriver 4 come driver dei test di sistema;
- JUnit 5 e Mockito 5 per l'esecuzione degli stessi frame a livello di Service, MockMvc per il livello Control;
- utente di test autenticato con il ruolo richiesto dal caso d'uso: il login con JWT valido è una precondizione di ogni scheda, non oggetto di test;
- ripristino del dataset della suite tramite lo script di popolamento, come procedura di setup prima della suite e, quando la scheda lo indica, prima del singolo test case.

## 2.4 Dati di test

Prima di ogni suite il database di test viene reinizializzato con lo script di popolamento, che riprende i dati degli scenari del RAD (Test Plan, sezione 6.5). Quando un test case modifica dati usati da altri test case della stessa suite, la scheda lo indica nella pre-condizione e lo script viene rieseguito prima del test case: Il ripristino rende le schede indipendenti dall’ordine di esecuzione. L’autenticazione è una precondizione. Il dataset comune è il seguente.

### Utenti

| Ruolo | Utenti di test (idUtente nella fixture) |
|---|---|
| Guest | Marco Rossi (U-GUEST-01), Luca (U-GUEST-02), Sara (U-GUEST-03), Andrea Neri (U-GUEST-04), Davide Moretti (U-GUEST-05), Elena Conti (U-GUEST-06) |
| Host | Emanuele Russo (U-HOST-01), Giulia Bianchi (U-HOST-02), Marta Verdi (U-HOST-03), Chiara Galli (U-HOST-04), Paolo Ferri (U-HOST-05) |
| Operator | Luigi (U-OP-01), Jean Claude (U-OP-02) |

Gli idUtente (attributo UtenteRegistrato.idUtente dell'ODD) sono usati negli input dei test di unità e di integrazione, dove i metodi dei Service ricevono identificativi; nei test di sistema l'utente inserisce invece i nominativi nell'interfaccia.

Rispetto all'elenco del Test Plan sono aggiunti due utenti, la Guest Elena Conti e l'Host Paolo Ferri: servono a ottenere gli stati d'ambiente richiesti dai frame di TC_GM_1 (più Host idonei per la stessa richiesta, scelta HI4; alloggi compatibili con Host tutti impegnati, scelta HI2). Sono dati di setup introdotti dalla TCS a partire dal dataset del Test Plan (§6.5). Anche PA-2027-0002 (storico, SP2) e PA-2027-0006 (proposta pendente di Marco ed Emanuele) sono fixture aggiunte dalla TCS per specificare gli stati previsti nei frame di risposta. Alcuni test case di TC_GM_1 registrano inoltre, con uno script di setup, una proposta pendente aggiuntiva (PA-2027-0009 o PA-2027-0010), indicata nella pre-condizione della scheda.

### Aree geografiche

AreaGeografica (citta, zona): Milano – Navigli, Milano – Isola, Milano – Città Studi.

### Alloggi

| Codice | Host | Area | Indirizzo / tipologia | Disponibilità | Stato |
|---|---|---|---|---|---|
| AL-2026-0001 | Giulia Bianchi | Milano – Città Studi | Via Giovanni Pacini 14 – Stanza singola in appartamento condiviso | 01/02/2027 – 30/06/2027 | DISPONIBILE |
| AL-2027-0003 | Marta Verdi | Milano – Navigli | Via Vigevano 8 – Stanza singola | 01/02/2027 – 31/07/2027 | DISPONIBILE |
| AL-2027-0004 | Chiara Galli | Milano – Città Studi | Via Pascoli 21 – Stanza singola | 01/03/2027 – 31/08/2027 | DISPONIBILE |
| AL-2027-0005 | Paolo Ferri | Milano – Navigli | Alzaia Naviglio Grande 40 – Stanza singola | 15/01/2027 – 31/07/2027 | DISPONIBILE |

L'alloggio di Emanuele Russo (AL-2027-0001 – Milano, Navigli, Via Ripa di Porta Ticinese 25, Stanza singola in appartamento condiviso, 01/02/2027 – 30/06/2027) è assente nel dataset della suite TC_GA_1, perché viene registrato dal test case valido, ed è presente nei dataset delle suite TC_GM_1 e TC_GM_2.

### Richieste abitative

| Codice | Guest | Area | Periodo di permanenza | Stato |
|---|---|---|---|---|
| RA-2027-0001 | Marco Rossi | Milano – Navigli | 01/02/2027 – 30/06/2027 | ATTIVA (assente nel dataset di TC_GR_1) |
| RA-2027-0003 | Sara | Milano – Isola | 01/03/2027 – 31/08/2027 | ATTIVA |
| RA-2027-0004 | Luca | Milano – Città Studi | 01/02/2027 – 30/06/2027 | ATTIVA |
| RA-2027-0006 | Elena Conti | Milano – Città Studi | 01/03/2027 – 30/06/2027 | ATTIVA |
| RA-2027-0010 | Andrea Neri | Milano – Navigli | 01/02/2027 – 31/07/2027 | ABBINATA |
| RA-2027-0011 | Davide Moretti | Milano – Città Studi | 01/03/2027 – 31/08/2027 | ABBINATA |

### Proposte di abbinamento

| Codice | Host – Guest | stato | esitoHost | esitoGuest | Suite |
|---|---|---|---|---|---|
| PA-2027-0002 | Chiara Galli – Luca | RIFIUTATA | RIFIUTATA | IN_ATTESA | tutte (storico) |
| PA-2027-0005 | Giulia Bianchi – Luca | IN_ATTESA_RISPOSTA | ACCETTATA | IN_ATTESA | tutte |
| PA-2027-0006 | Emanuele Russo – Marco Rossi | IN_ATTESA_RISPOSTA | IN_ATTESA | IN_ATTESA | solo TC_GM_2 |

### Convivenze

| Codice | Host – Guest | Alloggio | dataInizio – dataFinePrevista | Stato |
|---|---|---|---|---|
| CV-2027-0001 | Marta Verdi – Andrea Neri | AL-2027-0003 (Milano, Navigli) | 01/02/2027 – 31/07/2027 | ATTIVA |
| CV-2027-0002 | Chiara Galli – Davide Moretti | AL-2027-0004 (Milano, Città Studi) | 01/03/2027 – 31/08/2027 | ATTIVA |
| CV-2026-0001 | Giulia Bianchi – Sara | AL-2026-0001 (Milano, Città Studi) | 01/03/2026 – 31/08/2026 | CONCLUSA |

La convivenza CONCLUSA CV-2026-0001 è quella richiesta dal Test Plan per i frame FS3: inizia fuori dal periodo febbraio 2027, così da non alterare il comportamento atteso dello scenario SC_GC_2.

### Questionari delle preferenze (estratto)

Le risposte seguenti sono quelle che il dettaglio di una proposta deve mostrare per la controparte (RF_GM_9). Per Giulia Bianchi sono riprese dallo scenario SC_GM_3; per Emanuele Russo sono valori sintetici inseriti dallo script di popolamento.

| Utente | Risposte mostrate nel dettaglio della proposta |
|---|---|
| Giulia Bianchi (Host) | «Non fumatrice»; «Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00»; «Disponibile a condividere gli spazi comuni» |
| Emanuele Russo (Host) | «Non fumatore»; «Lavora da casa nei giorni feriali»; «Disponibile a condividere la cucina» |

## 2.5 Livelli di esecuzione e procedure comuni

Le schede descrivono l'esecuzione a livello di sistema, sull'interfaccia web, perché i frame derivano dai flussi dei casi d'uso. Secondo la strategia bottom-up del Test Plan (sezione 6.3) gli stessi frame vengono eseguiti anche a livello di Service (fasi 2–4) e di Control (fase 5). Il frame resta lo stesso. Gli input vengono tradotti nella rappresentazione del livello, per esempio da nominativo a idUtente per i filtri. L'oracolo della scheda va quindi verificato per la parte osservabile a ciascun livello, come riassunto nella tabella.

| Livello | Punto di ingresso | Esito osservabile | Guasto tecnico (ST2) |
|---|---|---|---|
| Service (JUnit + Mockito, fasi 2–4) | Metodo pubblico del Service (Façade), con gli idUtente e gli oggetti della fixture | Valore restituito, eccezioni, chiamate ai repository e ai Service collaboratori (verify) | Per i casi di scrittura, il mock del repository solleva un’eccezione su save. In TC_GC_1.2 il mock di ConvivenzaRepository solleva l’eccezione su findAll. |
| Integrazione con database (fasi 1–4) | Metodo del Service con repository reali su PostgreSQL di test | Valore restituito e stato persistito di tutte le entity coinvolte | Guasto durante la scrittura interessata, con entrambe le letture e il database disponibili. Per TC_GM_2.3 il repository della convivenza fallisce su save con transazione attiva e si verifica l’invarianza dello stato persistito. |
| Control (MockMvc, fase 5) | Endpoint REST con token JWT del ruolo previsto o di un ruolo non autorizzato | Codice HTTP e corpo JSON della risposta | Service sostituito da un mock che solleva l'eccezione: si verifica la risposta d'errore |
| Sistema (Selenium, fase 7) | Interfaccia web, con le azioni del flusso di eventi | Pagine, messaggi, campi evidenziati e, con query di sola lettura, stato finale del database | Indisponibilità del database: container db arrestato prima del comando che accede ai dati e riavviato per la verifica |

L’arresto del database nel test di sistema riproduce l’indisponibilità anche durante le letture. Nei casi ST2 di registrazione il guasto di scrittura si verifica a livello Service con un mock. In integrazione con PostgreSQL, TC_GM_2.3 comprende una prova di rollback con guasto mirato su ConvivenzaRepository.save.

Le scelte d'ambiente che richiedono procedure particolari sono le seguenti.

- **Separazione dei permessi (RNF_A_1). TC_GM_2.1 verifica l’accesso a una proposta altrui a livello di sistema. I controlli per ruolo sugli endpoint dei cinque casi d’uso sono specificati in §5.3 con driver MockMvc, fixture e oracoli.**
- **Modulo AI con risposte controllate**: fino alla fase 5 lo stub di ModuloAIClient restituisce punteggi predefiniti e diversi per ogni coppia Host-Guest (Emanuele Russo – Marco Rossi: 0,87; Paolo Ferri – Marco Rossi: 0,72). In questo ambiente gli oracoli di TC_GM_1 verificano i valori esatti dei punteggi e l'identità dell'Host in ciascuna posizione.
- **Modulo AI reale (fase 6 e test di sistema): i punteggi attesi non sono fissati dalla fixture e l’ordine tra Emanuele Russo e Paolo Ferri può cambiare. Gli oracoli verificano quindi il contratto JSON (RNF_IN_1), la presenza di un punteggio per ogni Host idoneo, l'esclusione degli Host non idonei e l'ordinamento decrescente. Le scelte PG1 e PG2 sono riferite alla posizione osservata: «primo» e «secondo» sono gli Host che occupano la prima e la seconda posizione nella graduatoria mostrata, qualunque essi siano, e l'oracolo dell'invio si riferisce all'Host così individuato.**
- **Errore del Modulo AI (scelta MA2)**: fino alla fase 5 lo stub di ModuloAIClient solleva un'eccezione, come farebbe ModuloAIAdapter. Nella fase 6 e nel test di sistema ModuloAIAdapter resta nel percorso e il backend punta, tramite la configurazione dell'URL del servizio, al server HTTP simulato del Modulo AI, impostato per rispondere con un JSON malformato.
- **Misura di RNF_P_1 (procedura PR_P1)**: si applica ai frame validi di TC_GM_1 (TC_GM_1.9, TC_GM_1.10, TC_GM_1.11) eseguiti con il Modulo AI reale. Il tester misura il tempo tra il clic su «Cerca Host idonei» e la comparsa della graduatoria (Selenium registra i due istanti) e ripete la misura 5 volte; prima di ogni ripetizione che segue la registrazione di una proposta il dataset viene ripristinato. Il requisito è soddisfatto se la graduatoria compare entro 10 secondi in 5 esecuzioni su 5.
- **Verifica dello stato finale: per ogni test case si controlla il database con query di sola lettura sulle tabelle delle entity coinvolte. Per le scelte [error] l'invarianza del database (Test Plan, sezione 5.1) si verifica subito dopo l'azione errata. L’esito dopo la correzione è verificato nella procedura di recupero prevista dal Test Plan per TC_GR_1.4 e nello scenario RAD SC_GA_2 per TC_GA_1.3.**
