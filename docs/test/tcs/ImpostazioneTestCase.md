# 2 Impostazione dei test case

## 2.1 Struttura delle schede

Ogni test case è descritto da una scheda che raccoglie le sette voci della test case specification dello standard IEEE 829-1998, nel formato "flusso di eventi + oracolo" che riprende quello dei casi d'uso del RAD. La corrispondenza tra le voci dello standard e i campi della scheda è la seguente.

| Voce IEEE 829 | Campo della scheda | Contenuto |
|---|---|---|
| Test case specification identifier | Test case ID | Codice univoco TC_&lt;suite&gt;.&lt;n&gt;, ereditato dal Test Plan |
| Test items | Test item | Caso d'uso e flusso esercitato, requisiti verificati |
| Input specifications | Pre-condizione e Flusso di eventi (tabella Input/Valore) | Stato iniziale del sistema e valori concreti di input, cioè il test frame tradotto in dati |
| Output specifications | Oracolo | Output, messaggi e stato finale del database attesi |
| Environmental needs | Ambiente | Livello di esecuzione, driver, stub e dataset; il resto è comune (§2.4) |
| Special procedural requirements | Pre-condizione e Flusso di eventi | Passi di setup (script, arresto di un container, attivazione di uno stub) ed esecuzione |
| Intercase dependencies | Dipendenze | Test case che devono precedere quello descritto |

Per ogni suite le schede sono precedute dalla specifica di Category Partition (tabella parametri, categorie, scelte e vincoli) e dal conteggio dei test frame, come previsto dal metodo.

## 2.2 Notazione del Category Partition e tracciabilità

Le specifiche adottano le annotazioni del metodo di Ostrand e Balcer:

- **[property X]**: la scelta assegna la proprietà X al frame;
- **[if X]**: la scelta è usata solo se il frame parziale possiede già la proprietà X;
- **[error]**: la scelta provoca un errore; genera un solo frame, non combinato con le altre categorie;
- **[single]**: situazione rara o ridondante; genera un solo frame, non combinato.

Il numero di frame di una suite è dato dalle combinazioni ammesse dai selettori più un frame per ogni scelta [error] e [single]. Secondo le convenzioni del Test Plan (§2.4), il frame di un test case è la sequenza dei codici delle scelte (es. SG1-CO1-PE1-ST1-AF1); per i frame [error] e [single] si riporta solo il codice della scelta, perché il frame generato è costituito dalla sola scelta annotata e non viene combinato con le altre categorie.

Per eseguire un frame isolato servono comunque dati concreti anche per i parametri che il frame non fissa. La pre-condizione della scheda li riporta come «valori di setup»: sono valori validi scelti dal tester per rendere eseguibile e osservabile la scelta annotata, non fanno parte del frame e non costituiscono una combinazione con altre scelte. Per esempio, TC_GC_1.5 ha frame RS2: lo stato «Conclusa» e l'intervallo di febbraio 2027 sono i valori di setup che producono l'elenco vuoto richiesto da RS2, e non le scelte FS3 e PI2.

Le tabelle dei frame riportano anche l'esito atteso rispetto all'obiettivo del requisito: «Errato» per i frame generati da scelte [error], per i quali l'operazione non deve andare a buon fine e il test passa se il sistema la rifiuta correttamente; «Corretto» per tutti gli altri.

Il nome del test case rimanda alla suite e quindi al caso d'uso; il frame rimanda alle scelte della specifica; il campo Test item rimanda al flusso del RAD e ai requisiti. Gli stessi codici saranno usati nel TIR e nel TSR.

## 2.3 Convenzioni sui nomi e scelte di specifica

Dove RAD, ODD e Test Plan usano nomi diversi per lo stesso elemento, o il RAD non specifica un comportamento osservabile, la TCS adotta le scelte seguenti. I selettori Selenium devono usare le etichette effettivamente implementate; se differiscono da quelle qui indicate, la differenza va registrata come incident di gravità bassa.

| Elemento | Nomi nelle fonti | Scelta della TCS |
|---|---|---|
| Stato pendente della proposta | Statechart: InAttesaRisposta; enumerazione StatoProposta dell'ODD: IN_ATTESA_RISPOSTA (usato anche dal Test Plan); interfaccia (RAD): «In attesa delle risposte» | IN_ATTESA_RISPOSTA per l'attributo PropostaAbbinamento.stato (valore dell'ODD); «In attesa delle risposte» per l'etichetta mostrata |
| Comando di ricerca degli Host | UC_GM_1: «Cerca Host idonei»; SC_GM_1 e SC_GM_2: «Cerca Host compatibili» | «Cerca Host idonei», come nel caso d'uso e nel Test Plan |
| Ritorno senza rispondere a una proposta | UC_GM_2, flusso 5.c: «Torna all'elenco»; SC_GM_3 e SC_GM_4: «Torna alle proposte» | «Torna alle proposte», come nei mockup degli scenari |
| Verifica degli impegni del Guest prima della richiesta | Entry condition di UC_GR_1; metodo puoPresentareRichiesta(guest) dell'ODD, non presente nel sequence diagram SD_UC_GR_1 | Eseguita all'avvio della presentazione: alla selezione di «Nuova richiesta» il modulo non viene aperto e compare un messaggio esplicito (TC_GR_1.1, TC_GR_1.2) |
| Esito tecnico del salvataggio | SD_UC_GR_1: salvata = registra(r); firme booleane dell'ODD | Per le scelte ST2 i metodi di salvataggio restituiscono false (registra, registraAlloggio, registraProposta, accetta) |
| Codici generati dal sistema | Scenari del RAD: RA-2027-0001 (SC_GR_1), AL-2027-0001 (SC_GA_1), CV-2027-0005 (SC_GM_3); attributo codice delle entity dell'ODD | Gli oracoli verificano il formato (RA-, AL-, PA-, CV-AAAA-NNNN) e l'univocità del codice rispetto ai record già presenti nel dataset (§2.5), non un valore fisso: i codici degli scenari sono esempi. Hanno codice fisso solo i record precaricati dallo script di popolamento e dagli script di setup. |
| Tabelle del database di test | Entity dell'ODD mappate da JPA | Nomi in snake_case delle entity (richiesta_abitativa, alloggio, proposta_abbinamento, convivenza); utente del database di test ineed_test |

## 2.4 Requisiti d'ambiente comuni

Salvo diversa indicazione nella scheda, ogni test case richiede l'ambiente di test descritto nel §8 del Test Plan:

- stack Docker Compose che replica la configurazione di produzione dell'SDD: container frontend-web (Nginx), backend-api (Spring Boot 3, Java 17+), ai-service (FastAPI, Python 3.11+) e db (PostgreSQL 15) sulla rete dedicata ineed-test-network (definita come ineed-network in compose.test.yml), con un database di test separato da quello di sviluppo;
- browser Google Chrome o Mozilla Firefox, ultima versione stabile (RNF_I_1), pilotati da Selenium WebDriver 4 come driver dei test di sistema;
- JUnit 5 e Mockito 5 per l'esecuzione degli stessi frame a livello di Service, MockMvc per il livello Control;
- utente di test autenticato con il ruolo richiesto dal caso d'uso: il login con JWT valido è una precondizione di ogni scheda, non oggetto di test;
- ripristino del dataset della suite tramite lo script di popolamento, come procedura di setup prima della suite e, quando la scheda lo indica, prima del singolo test case.

## 2.5 Dati di test

Prima di ogni suite il database di test viene reinizializzato con lo script di popolamento, che riprende i dati degli scenari del RAD (Test Plan, §6.5). Quando un test case modifica dati usati da altri test case della stessa suite, la scheda lo indica nella pre-condizione e lo script viene rieseguito prima del test case: in questo modo le relazioni di precedenza tra test case restano limitate al solo prerequisito di autenticazione. Il dataset comune è il seguente.

### Utenti

| Ruolo | Utenti di test (idUtente nella fixture) |
|---|---|
| Guest | Marco Rossi (U-GUEST-01), Luca (U-GUEST-02), Sara (U-GUEST-03), Andrea Neri (U-GUEST-04), Davide Moretti (U-GUEST-05), Elena Conti (U-GUEST-06) |
| Host | Emanuele Russo (U-HOST-01), Giulia Bianchi (U-HOST-02), Marta Verdi (U-HOST-03), Chiara Galli (U-HOST-04), Paolo Ferri (U-HOST-05) |
| Operator | Luigi (U-OP-01), Jean Claude (U-OP-02) |

Gli idUtente (attributo UtenteRegistrato.idUtente dell'ODD) sono usati quando un frame viene eseguito a livello di Service e il metodo riceve un identificativo; nei test di sistema l'utente inserisce invece i nominativi nell'interfaccia. Fanno eccezione i filtri Host e Guest di UC_GC_1 (verificaCriteri, filtraConvivenze): anche a livello di Service ricevono il nominativo, come nell'interfaccia.

La Guest Elena Conti e l'Host Paolo Ferri, presenti nell'elenco del Test Plan (§6.5), servono a ottenere gli stati d'ambiente richiesti dai frame di TC_GM_1 (più Host idonei per la stessa richiesta, scelta HI4; alloggi compatibili con Host tutti impegnati, scelta HI2). Alcuni test case di TC_GM_1 registrano inoltre, con uno script di setup, una proposta pendente aggiuntiva (PA-2027-0009 o PA-2027-0010), indicata nella pre-condizione della scheda.

### Aree geografiche

AreaGeografica (citta, zona): Milano – Navigli, Milano – Isola, Milano – Città Studi.

### Alloggi

| Codice | Host | Area | Indirizzo / tipologia | Disponibilità | Stato |
|---|---|---|---|---|---|
| AL-2026-0001 | Giulia Bianchi | Milano – Città Studi | Via Giovanni Pacini 14 – Stanza singola in appartamento condiviso | 01/03/2026 – 30/06/2027 | DISPONIBILE |
| AL-2027-0003 | Marta Verdi | Milano – Navigli | Via Vigevano 8 – Stanza singola | 01/02/2027 – 31/07/2027 | DISPONIBILE |
| AL-2027-0004 | Chiara Galli | Milano – Città Studi | Via Pascoli 21 – Stanza singola | 01/02/2027 – 31/08/2027 | DISPONIBILE |
| AL-2027-0005 | Paolo Ferri | Milano – Navigli | Alzaia Naviglio Grande 40 – Stanza singola | 15/01/2027 – 31/07/2027 | DISPONIBILE |

L'alloggio di Emanuele Russo (AL-2027-0001 – Milano, Navigli, Via Ripa di Porta Ticinese 25, Stanza singola in appartamento condiviso, 01/02/2027 – 30/06/2027) è assente nel dataset della suite TC_GA_1, perché viene registrato dal test case valido, ed è presente nei dataset di tutte le altre suite (TC_GR_1, TC_GM_1, TC_GM_2 e TC_GC_1).

### Richieste abitative

| Codice | Guest | Area | Periodo di permanenza | Stato |
|---|---|---|---|---|
| RA-2026-0001 | Sara | Milano – Città Studi | 01/03/2026 – 31/08/2026 | ABBINATA (storico, origine di CV-2026-0001) |
| RA-2027-0001 | Marco Rossi | Milano – Navigli | 01/02/2027 – 30/06/2027 | ATTIVA (assente nel dataset di TC_GR_1) |
| RA-2027-0003 | Sara | Milano – Isola | 01/03/2027 – 31/08/2027 | ATTIVA |
| RA-2027-0004 | Luca | Milano – Città Studi | 01/02/2027 – 30/06/2027 | ATTIVA |
| RA-2027-0006 | Elena Conti | Milano – Città Studi | 01/03/2027 – 30/06/2027 | ATTIVA |
| RA-2027-0010 | Andrea Neri | Milano – Navigli | 01/02/2027 – 31/07/2027 | ABBINATA |
| RA-2027-0011 | Davide Moretti | Milano – Città Studi | 01/03/2027 – 31/08/2027 | ABBINATA |

### Proposte di abbinamento

| Codice | Host – Guest | stato | esitoHost | esitoGuest | Suite |
|---|---|---|---|---|---|
| PA-2026-0001 | Giulia Bianchi – Sara | ACCETTATA | ACCETTATA | ACCETTATA | tutte (storico, origine di CV-2026-0001) |
| PA-2027-0001 | Marta Verdi – Andrea Neri | ACCETTATA | ACCETTATA | ACCETTATA | tutte (origine di CV-2027-0001) |
| PA-2027-0002 | Chiara Galli – Luca | RIFIUTATA | RIFIUTATA | IN_ATTESA | tutte (storico) |
| PA-2027-0003 | Chiara Galli – Davide Moretti | ACCETTATA | ACCETTATA | ACCETTATA | tutte (origine di CV-2027-0002) |
| PA-2027-0005 | Giulia Bianchi – Luca | IN_ATTESA_RISPOSTA | ACCETTATA | IN_ATTESA | tutte |
| PA-2027-0006 | Emanuele Russo – Marco Rossi | IN_ATTESA_RISPOSTA | IN_ATTESA | IN_ATTESA | solo TC_GM_2 |

### Convivenze

| Codice | Host – Guest | Alloggio | dataInizio – dataFinePrevista | Stato |
|---|---|---|---|---|
| CV-2027-0001 | Marta Verdi – Andrea Neri | AL-2027-0003 (Milano, Navigli) | 01/02/2027 – 31/07/2027 | ATTIVA |
| CV-2027-0002 | Chiara Galli – Davide Moretti | AL-2027-0004 (Milano, Città Studi) | 01/03/2027 – 31/08/2027 | ATTIVA |
| CV-2026-0001 | Giulia Bianchi – Sara | AL-2026-0001 (Milano, Città Studi) | 01/03/2026 – 31/08/2026 | CONCLUSA |

La convivenza CONCLUSA CV-2026-0001 è quella richiesta dal Test Plan per i frame FS3: inizia fuori dal periodo febbraio 2027, così da non alterare il comportamento atteso dello scenario SC_GC_2. Ogni convivenza deriva dalla proposta accettata da entrambe le parti da cui è stata attivata (associazione «genera» dell'ODD): CV-2027-0001 da PA-2027-0001 (richiesta RA-2027-0010), CV-2027-0002 da PA-2027-0003 (RA-2027-0011) e CV-2026-0001 da PA-2026-0001 (RA-2026-0001). Il periodo di ogni convivenza e di ogni proposta rientra nella disponibilità dell'alloggio dell'Host, come richiesto da RF_GM_1; la proposta storica PA-2027-0002 è stata rifiutata da Chiara Galli prima dell'avvio di CV-2027-0002.

### Questionari delle preferenze

Il questionario delle preferenze è unico e uguale per Host e Guest (QuestionarioPreferenze QP-01 dell’ODD). Contiene tre domande a risposta chiusa, quelle che lo scenario SC_GM_3 mostra nel dettaglio della proposta (RF_GM_9), e due domande a testo libero. Per le domande chiuse il campo opzioni di Domanda contiene le risposte ammesse, nella forma maschile e femminile; per le domande a testo libero il campo opzioni è vuoto e la risposta è il testo scritto dall’utente.

| idDomanda | testo | opzioni |
|---|---|---|
| D-01 | Abitudine al fumo | Non fumatore / Non fumatrice; Fumatore / Fumatrice solo all’esterno; Fumatore / Fumatrice |
| D-02 | Orari di quiete negli ambienti comuni | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00; Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00; Nessuna preferenza sugli orari |
| D-03 | Condivisione degli spazi comuni | Disponibile a condividere gli spazi comuni; Preferisce un uso limitato degli spazi comuni |
| D-04 | Descrivi le tue abitudini quotidiane in casa | nessuna (risposta a testo libero) |
| D-05 | Cosa ti aspetti dalla convivenza? | nessuna (risposta a testo libero) |

Lo script di popolamento registra, per ciascuno degli undici utenti Host e Guest del dataset, una Risposta (attributo valore) a ognuna delle cinque domande. Negli oracoli le risposte chiuse sono verificate nei dettagli che le mostrano (TC_GM_1.10, TC_GM_2.4, TC_GM_2.7 e TC_GM_2.9); le risposte a testo libero non sono mostrate all'utente e sono verificate nel contenuto della richiesta JSON inviata al Modulo AI reale (TC_GM_1.10, fase 6). Le risposte degli altri utenti servono a soddisfare la precondizione «questionario compilato» e a fornire al Modulo AI reale profili distinti. Le risposte chiuse di Giulia Bianchi sono quelle dello scenario SC_GM_3; tutte le altre sono valori sintetici. Il dettaglio di una proposta mostra al Convivente le risposte chiuse della controparte, nell’ordine D-01, D-02, D-03, come nello scenario SC_GM_3. Il MatchingService invia al Modulo AI le risposte di Host e Guest a tutte le domande: quelle chiuse per il punteggio sul questionario strutturato, quelle a testo libero per il punteggio semantico (SDD, §3.3).

Risposte alle domande chiuse (D-01 – D-03)

| Utente | D-01 Abitudine al fumo | D-02 Orari di quiete | D-03 Condivisione spazi |
|---|---|---|---|
| Emanuele Russo (Host, U-HOST-01) | Non fumatore | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00 | Disponibile a condividere gli spazi comuni |
| Giulia Bianchi (Host, U-HOST-02) | Non fumatrice | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00 | Disponibile a condividere gli spazi comuni |
| Marta Verdi (Host, U-HOST-03) | Non fumatrice | Nessuna preferenza sugli orari | Disponibile a condividere gli spazi comuni |
| Chiara Galli (Host, U-HOST-04) | Fumatrice solo all’esterno | Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00 | Preferisce un uso limitato degli spazi comuni |
| Paolo Ferri (Host, U-HOST-05) | Non fumatore | Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00 | Disponibile a condividere gli spazi comuni |
| Marco Rossi (Guest, U-GUEST-01) | Non fumatore | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00 | Disponibile a condividere gli spazi comuni |
| Luca (Guest, U-GUEST-02) | Non fumatore | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00 | Disponibile a condividere gli spazi comuni |
| Sara (Guest, U-GUEST-03) | Fumatrice solo all’esterno | Nessuna preferenza sugli orari | Disponibile a condividere gli spazi comuni |
| Andrea Neri (Guest, U-GUEST-04) | Non fumatore | Nessuna preferenza sugli orari | Disponibile a condividere gli spazi comuni |
| Davide Moretti (Guest, U-GUEST-05) | Fumatore solo all’esterno | Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00 | Preferisce un uso limitato degli spazi comuni |
| Elena Conti (Guest, U-GUEST-06) | Non fumatrice | Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00 | Preferisce un uso limitato degli spazi comuni |

Risposte alle domande a testo libero (D-04 – D-05)

| Utente | D-04 Abitudini quotidiane in casa | D-05 Aspettative sulla convivenza |
|---|---|---|
| Emanuele Russo (Host) | Lavoro da casa nei giorni feriali e cucino spesso la sera; nel weekend faccio lunghe passeggiate. | Una persona tranquilla e ordinata con cui condividere qualche cena e due chiacchiere. |
| Giulia Bianchi (Host) | Esco presto la mattina per lavoro e rientro nel tardo pomeriggio; la sera leggo o guardo un film. | Compagnia e aiuto reciproco nelle piccole faccende, nel rispetto degli spazi di ciascuno. |
| Marta Verdi (Host) | Sono in pensione, curo le piante del balcone e passo molto tempo in casa. | Qualcuno con cui scambiare due parole e che mi dia una mano con la spesa. |
| Chiara Galli (Host) | Lavoro su turni in ospedale, anche di notte, e di giorno spesso riposo. | Una convivenza indipendente, con orari flessibili e poche interferenze. |
| Paolo Ferri (Host) | Lavoro in ufficio tutto il giorno; la sera rientro tardi e mi piace cucinare. | Una persona affidabile che condivida le spese e rispetti la casa. |
| Marco Rossi (Guest) | Studio all’università, seguo le lezioni al mattino e il pomeriggio studio in casa; la sera vado a dormire presto. | Un ambiente tranquillo per studiare e qualcuno con cui condividere qualche cena. |
| Luca (Guest) | Frequento le lezioni tutto il giorno e la sera studio in camera. | Una casa silenziosa e una convivenza rispettosa. |
| Sara (Guest) | Faccio uno stage in centro e la sera esco spesso con amici. | Una convivenza informale e aperta, senza troppe regole. |
| Andrea Neri (Guest) | Lavoro part-time come barista e studio il pomeriggio. | Condividere la quotidianità e aiutare in casa quando serve. |
| Davide Moretti (Guest) | Sono un dottorando, lavoro fino a tardi in laboratorio e rientro la sera. | Indipendenza e rispetto degli orari di ciascuno. |
| Elena Conti (Guest) | Studio infermieristica, ho tirocini al mattino presto e la sera sono a casa. | Un ambiente tranquillo, con spazi personali ben separati. |

## 2.6 Livelli di esecuzione e procedure comuni

Le schede descrivono l'esecuzione a livello di sistema, sull'interfaccia web, perché i frame derivano dai flussi dei casi d'uso. Secondo la strategia bottom-up del Test Plan (§6.3) gli stessi frame vengono eseguiti anche a livello di Service (fasi 2–4) e di Control (fase 5). Il frame e i dati di input restano gli stessi; cambiano il punto di ingresso, ciò che si può osservare e il modo di provocare le scelte d'ambiente. L'oracolo della scheda va quindi verificato per la parte osservabile a ciascun livello, come riassunto nella tabella.

| Livello | Punto di ingresso | Esito osservabile | Guasto tecnico (ST2) |
|---|---|---|---|
| Service (JUnit + Mockito, fasi 2–4) | Metodo pubblico del Service (Façade), con gli idUtente e gli oggetti della fixture | Valore restituito, eccezioni, chiamate ai repository e ai Service collaboratori (verify) | Il mock del repository solleva un'eccezione di accesso ai dati sul metodo di scrittura indicato nella scheda (save), così da esercitare il punto di scrittura |
| Integrazione con database (fasi 1–4) | Metodo del Service con repository reali su PostgreSQL di test | Valore restituito e stato persistito di tutte le entity coinvolte | Guasto iniettato durante una scrittura della transazione (repository spia che fallisce su save) per verificare l'atomicità: nessun record coinvolto deve risultare modificato |
| Control (MockMvc, fase 5) | Endpoint REST con token JWT del ruolo previsto o di un ruolo non autorizzato | Codice HTTP e corpo JSON della risposta | Service sostituito da un mock che solleva l'eccezione: si verifica la risposta d'errore |
| Sistema (Selenium, fase 7) | Interfaccia web, con le azioni del flusso di eventi | Pagine, messaggi, campi evidenziati e, con query di sola lettura, stato finale del database | Salvataggio: revoca all'utente ineed_test del permesso di INSERT o UPDATE sulla tabella scritta (le letture precedenti riescono); recupero dei dati (TC_GC_1.2): container db arrestato |

I servizi leggono dal database prima di salvare (puoPresentareRichiesta, recuperaAlloggio, verificaDisponibilitaParti, verificaPuoRispondere). Per questo, nei frame ST2 di salvataggio, il guasto a livello di sistema non si ottiene arrestando il database, che farebbe fallire già la prima lettura, ma revocando il solo permesso di scrittura sulla tabella interessata, ripristinato dopo la verifica. L'arresto del container resta per TC_GC_1.2, dove l'errore riguarda proprio il recupero dei dati. L'atomicità delle operazioni che aggiornano più entity (TC_GM_2.3) si verifica a livello di integrazione.

Le scelte d'ambiente che richiedono procedure particolari sono le seguenti.

- **Separazione dei permessi (RNF_A_1)**: a livello di sistema è verificata da TC_GM_2.1. Il controllo dei permessi per ruolo su tutti gli endpoint è affidato ai test di integrazione del livello Control (fase 5), progettati durante l'implementazione (Test Plan, §5.2 e §6.2).
- **Modulo AI con risposte controllate**: fino alla fase 5 lo stub di ModuloAIClient restituisce punteggi predefiniti e diversi per ogni coppia Host-Guest (Emanuele Russo – Marco Rossi: 0,87; Paolo Ferri – Marco Rossi: 0,72). In questo ambiente gli oracoli di TC_GM_1 verificano i valori esatti dei punteggi e l'identità dell'Host in ciascuna posizione.
- **Modulo AI reale (fase 6 e test di sistema)**: i valori dei punteggi non sono deterministici e l'ordine tra Emanuele Russo e Paolo Ferri può cambiare. Gli oracoli verificano quindi il contratto JSON (RNF_IN_1), la presenza di un punteggio per ogni Host idoneo, l'esclusione degli Host non idonei e l'ordinamento decrescente. Le scelte PG1 e PG2 sono riferite alla posizione osservata: «primo» e «secondo» sono gli Host che occupano la prima e la seconda posizione nella graduatoria mostrata, qualunque essi siano, e l'oracolo dell'invio si riferisce all'Host così individuato.
- **Errore del Modulo AI (scelta MA2)**: fino alla fase 5 lo stub di ModuloAIClient solleva un'eccezione, come farebbe ModuloAIAdapter. Nella fase 6 e nel test di sistema ModuloAIAdapter resta nel percorso e il backend punta, tramite la configurazione dell'URL del servizio, al server HTTP simulato del Modulo AI, impostato per rispondere con un JSON malformato.
- **Misura di RNF_P_1 (procedura PR_P1)**: si applica ai frame validi di TC_GM_1 (TC_GM_1.9, TC_GM_1.10, TC_GM_1.11) eseguiti con il Modulo AI reale. Il tester misura il tempo tra il clic su «Cerca Host idonei» e la comparsa della graduatoria (Selenium registra i due istanti) e ripete la misura 5 volte; prima di ogni ripetizione che segue la registrazione di una proposta il dataset viene ripristinato. Il requisito è soddisfatto se la graduatoria compare entro 10 secondi in 5 esecuzioni su 5.
- **Verifica dello stato finale**: per ogni test case si controlla il database con query di sola lettura sulle tabelle delle entity coinvolte. Per le scelte [error] l'invarianza del database (Test Plan, §5.1) si verifica subito dopo l'azione errata. Se la scheda prosegue con una correzione, come TC_GR_1.4 e TC_GA_1.3, la seconda verifica riguarda lo stato prodotto dall'azione corretta.
