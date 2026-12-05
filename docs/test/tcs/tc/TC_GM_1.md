# 3.3 TC_GM_1 – Avvio proposta di abbinamento

## 3.3.1 Test item

**UC_GM_1 – Avvio proposta di abbinamento** (attore: Operator). L'Operator seleziona una richiesta abitativa attiva, consulta la graduatoria degli Host idonei ordinata per punteggio di compatibilità e invia una proposta di abbinamento all'Host selezionato e al Guest. Sono esercitati il flusso principale, i flussi alternativi 6.a (consultazione di più Host) e 7.b (ritorno alle richieste) e i flussi di errore 4.c (nessun Host idoneo) e 8.d (errore tecnico). Requisiti verificati: RF_GM_1, RF_GM_2, RF_GM_3, RNF_U_2, RNF_P_1, RNF_IN_1, RNF_I_2. RNF_A_1 è affidato ai test di integrazione del livello Control (Test Plan, §5.2).

Componenti coinvolte: MatchingService, ModuloAIClient e ModuloAIAdapter (Gestione matching), PropostaAbbinamentoService e PropostaAbbinamentoRepository (Gestione proposte), AlloggioService (Gestione abitazione), RichiestaAbitativaService (Gestione richieste abitative) e il Modulo AI, raggiunto solo tramite l'interfaccia ModuloAIClient (pattern Adapter).

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi (ODD) |
|---|---|---|
| Richiesta abitativa selezionata | RichiestaAbitativa.stato | MatchingService.avviaRicercaHost(r) |
| Host idonei | Alloggio.areaGeografica, dataInizioDisponibilita, dataFineDisponibilita | MatchingService.corrispondenzaArea(…), AlloggioService.coprePeriodo(a, inizio, fine) |
| Host selezionato | posizione nella graduatoria | MatchingService.ordinaPerPunteggioDecrescente(…) |
| Parti della proposta | PropostaAbbinamento.stato, Convivenza.stato | MatchingService.verificaAssenzaImpegni(… ), PropostaAbbinamentoService.verificaDisponibilitaParti(…) |
| Modulo AI | Domanda, Risposta, QuestionarioPreferenze | ModuloAIClient.calcolaCompatibilita(…) |
| Salvataggio | PropostaAbbinamento.host, richiesta, operator, stato, esitoHost, esitoGuest | PropostaAbbinamentoService.registraProposta(p) |
| Azione dopo la graduatoria — | | — |

## 3.3.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| | Stato della richiesta | SR1 ATTIVA | [property attiva] |
| Richiesta abitativa selezionata | | SR2 ABBINATA o ANNULLATA | [error] |
| Host idonei (ambiente) | Alloggi compatibili per area e periodo e Host liberi | HI1 Nessun alloggio compatibile per area e periodo | [error] |
| | | HI2 Alloggi compatibili, ma tutti gli Host impegnati | [error] |
| | | HI3 Un solo Host idoneo | [if attiva] [property idonei] |
| | | HI4 Più Host idonei | [if attiva] [property idonei, piuHost] |
| Host selezionato | Posizione in graduatoria | PG1 Primo in graduatoria | [if idonei] |
| | | PG2 Successivo al primo | [if piuHost] |
| Parti della proposta (ambiente) | Impegni al momento dell'invio | IP1 Host e Guest senza impegni | [if idonei] |
| | | IP2 Host con proposta pendente o convivenza attiva | [error] |
| | | IP3 Guest con proposta pendente | [error] |
| Modulo AI (ambiente) | Esito del calcolo di compatibilità | MA1 Risposta valida con punteggio | |
| | | MA2 Servizio non raggiungibile o risposta non valida | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
| | | ST2 Errore tecnico durante il salvataggio della proposta | [error] |
| Azione dopo la graduatoria | Comando selezionato | AF1 Invia proposta di abbinamento | |
| | | AF2 Torna alle richieste senza inviare | [single] |

## 3.3.3 Test frame

Senza vincoli: 2 × 4 × 2 × 3 × 2 × 2 × 2 = 384 frame. Con i vincoli:

- 7 frame da scelte [error]: SR2, HI1, HI2, IP2, IP3, MA2, ST2;
- 1 frame da scelta [single]: AF2;
- 3 combinazioni valide: con HI3 è ammessa solo PG1 (PG2 richiede la proprietà piuHost), con HI4 sono ammesse PG1 e PG2; le restanti categorie valgono IP1, MA1, ST1 e AF1. Si ottengono SR1-HI3-PG1-IP1-MA1-ST1-AF1, SR1-HI4-PG1-IP1-MA1-ST1-AF1 e SR1-HI4-PG2-IP1-MA1-ST1-AF1.

Totale: **11 test frame**, da TC_GM_1.1 a TC_GM_1.11, in accordo con il §9.3.2 del Test Plan.

| Test case | Test frame | Descrizione | Esito atteso |
|---|---|---|---|
| TC_GM_1.1 | SR2 | Richiesta già ABBINATA | Errato |
| TC_GM_1.2 | HI1 | Milano, Isola: nessun alloggio compatibile (SC_GM_2) | Errato |
| TC_GM_1.3 | HI2 | Alloggi compatibili, ma tutti gli Host con proposta pendente o convivenza attiva | Errato |
| TC_GM_1.4 | IP2 | Host impegnato in un'altra proposta tra la graduatoria e l'invio | Errato |
| TC_GM_1.5 | IP3 | Guest già destinatario di un'altra proposta pendente al momento dell'invio | Errato |
| TC_GM_1.6 | MA2 | Modulo AI che restituisce un errore | Errato |
| TC_GM_1.7 | ST2 | Errore del database nel salvataggio della proposta, dopo una graduatoria valida | Errato |
| TC_GM_1.8 | AF2 | Dettaglio Host consultato; l'Operator seleziona «Torna alle richieste» (flusso 7.b) | Corretto |
| TC_GM_1.9 | SR1-HI3-PG1-IP1-MA1-ST1-AF1 | Unico Host idoneo, invio della proposta | Corretto |
| TC_GM_1.10 | SR1-HI4-PG1-IP1-MA1-ST1-AF1 | Richiesta di Marco, invio al primo Host (Emanuele) (SC_GM_1) | Corretto |
| TC_GM_1.11 | SR1-HI4-PG2-IP1-MA1-ST1-AF1 | Invio a un Host non primo dopo la consultazione di più dettagli (flusso 6.a) | Corretto |

Nel dataset della suite la richiesta RA-2027-0001 di Marco Rossi (Milano – Navigli, 01/02/2027 – 30/06/2027) ha tre alloggi nella stessa area che coprono il periodo: Emanuele Russo e Paolo Ferri, liberi, e Marta Verdi, impegnata nella convivenza CV-2027-0001. Gli Host idonei attesi sono quindi Emanuele Russo e Paolo Ferri (HI4); Marta Verdi deve essere esclusa (RF_GM_1, RF_GM_3).

## 3.3.4 Specifiche dei test case

| Test case ID | TC_GM_1.1 |
|---|---|
| Test frame | SR2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – precondizione «richiesta attiva» (RF_GM_1) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_1 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_1 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

Nel database la richiesta RA-2027-0010 del Guest Andrea Neri ha stato ABBINATA (convivenza CV-2027-0001 attiva).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): Host idonei presenti, parti libere, Modulo AI disponibile (stub), azione «Invia proposta».

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi cerca nell'elenco la richiesta RA-2027-0010 di Andrea Neri.

3. Il tester invia direttamente all'API REST la ricerca degli Host idonei per la richiesta, con il token JWT di Luigi:

| Input | Valore |
|---|---|
| Codice richiesta | RA-2027-0010 |
| Stato della richiesta | ABBINATA |

**Oracolo**

La richiesta RA-2027-0010 non compare nell'elenco delle richieste attive, quindi il comando «Cerca Host idonei» non è disponibile per essa.

La chiamata diretta all'API viene rifiutata con un messaggio esplicito: avviaRicercaHost non produce alcuna graduatoria.

Stato finale: nessuna nuova PropostaAbbinamento; RA-2027-0010 resta ABBINATA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Per il passo 3: MockMvc o client HTTP con JWT dell'Operator. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.2 |
|---|---|
| Test frame | HI1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 4.c, scenario SC_GM_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_2 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_2 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0003 della Guest Sara (Milano – Isola, 01/03/2027 – 31/08/2027) è ATTIVA. Nel database non esiste alcun alloggio nella zona Isola.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, parti libere, Modulo AI disponibile.

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi individua la richiesta di Sara e seleziona il comando «Cerca Host idonei».

| Input | Valore |
|---|---|
| Richiesta selezionata | RA-2027-0003 – Sara – Milano, Isola – 01/03/2027 – 31/08/2027 |

3. Luigi prende atto del messaggio e seleziona il comando «Torna alle richieste».

**Oracolo**

Il sistema rileva che nessun Host soddisfa le condizioni geografiche, temporali e di disponibilità, non genera la graduatoria, non invoca il Modulo AI e mostra un messaggio che segnala l'assenza di Host idonei (flusso 4.c).

Il comando «Invia proposta di abbinamento» non è disponibile.

Al passo 3 il sistema mostra nuovamente l'elenco delle richieste attive.

Stato finale: nessuna PropostaAbbinamento creata; RA-2027-0003 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.3 |
|---|---|
| Test frame | HI2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 4.c (Host impegnati, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_3 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_3 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0006 della Guest Elena Conti (Milano – Città Studi, 01/03/2027 – 30/06/2027) è ATTIVA e Elena non ha impegni. Gli alloggi di Città Studi che coprono il periodo appartengono a Giulia Bianchi, impegnata nella proposta PA-2027-0005 (IN_ATTESA_RISPOSTA), e a Chiara Galli, impegnata nella convivenza CV-2027-0002 (ATTIVA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, Modulo AI disponibile.

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi individua la richiesta di Elena Conti e seleziona il comando «Cerca Host idonei».

| Input | Valore |
|---|---|
| Richiesta selezionata | RA-2027-0006 – Elena Conti – Milano, Città Studi – 01/03/2027 – 30/06/2027 |

**Oracolo**

Il sistema esclude Giulia Bianchi e Chiara Galli perché impegnate, rileva che non ci sono Host idonei, non genera la graduatoria e mostra il messaggio di assenza di Host idonei (flusso 4.c).

Stato finale: nessuna PropostaAbbinamento creata; RA-2027-0006 resta ATTIVA; PA-2027-0005 e CV-2027-0002 invariate.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.4 |
|---|---|
| Test frame | IP2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – verifica della disponibilità dell'Host all'invio (passo 8, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_4 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_4 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; Emanuele Russo e Paolo Ferri sono Host idonei.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, HI4, PG1, MA1, ST1, AF1.

Setup: dopo la visualizzazione della graduatoria (passo 2) il tester esegue lo script setup_IP2.sql, che porta la richiesta RA-2027-0006 della Guest Elena Conti a Milano – Navigli (01/03/2027 – 30/06/2027), area e periodo compatibili con l'alloggio di Emanuele Russo, e registra la proposta PA-2027-0009 IN_ATTESA_RISPOSTA tra Emanuele Russo ed Elena Conti, cioè uno stato che il sistema stesso potrebbe produrre. A livello di Service il mock di PropostaAbbinamentoRepository segnala una proposta pendente per Emanuele.

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001; il sistema mostra la graduatoria (Emanuele Russo, Paolo Ferri).

3. Il tester esegue lo script di setup.

4. Luigi seleziona «Visualizza dettaglio» per Emanuele Russo e poi «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi |
| Host selezionato | Emanuele Russo (scelto per nome, qualunque sia la posizione) |

**Oracolo**

verificaDisponibilitaParti rileva che Emanuele Russo ha una proposta pendente; il sistema non registra la proposta e mostra un messaggio esplicito che segnala l'indisponibilità dell'Host (RF_GM_3, RNF_U_2).

Stato finale: per RA-2027-0001 non esiste alcuna PropostaAbbinamento; la richiesta resta ATTIVA; l'unica proposta di Emanuele è PA-2027-0009 creata dal setup.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_IP2.sql eseguibile sul database di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite. |

| Test case ID | TC_GM_1.5 |
|---|---|
| Test frame | IP3 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – verifica della disponibilità del Guest all'invio (passo 8, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_5 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_5 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; Emanuele Russo e Paolo Ferri sono Host idonei.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, HI4, PG1, MA1, ST1, AF1.

Setup: dopo la visualizzazione della graduatoria (passo 2) il tester esegue lo script setup_IP3.sql, che registra una proposta PA-2027-0010 IN_ATTESA_RISPOSTA tra l'Host Paolo Ferri e il Guest Marco Rossi; Emanuele Russo resta libero. A livello di Service il mock di PropostaAbbinamentoRepository segnala una proposta pendente per il Guest.

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001; il sistema mostra la graduatoria (Emanuele Russo, Paolo Ferri).

3. Il tester esegue lo script di setup.

4. Luigi seleziona «Visualizza dettaglio» per Emanuele Russo e poi «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi (destinatario di PA-2027-0010) |
| Host selezionato | Emanuele Russo (scelto per nome, senza impegni) |

**Oracolo**

verificaDisponibilitaParti rileva che il Guest Marco Rossi è già destinatario di una proposta pendente; il sistema non registra la proposta e mostra un messaggio esplicito che segnala l'indisponibilità del Guest (RF_GM_3, RNF_U_2).

Stato finale: non esiste alcuna PropostaAbbinamento tra Emanuele Russo e Marco Rossi; RA-2027-0001 resta ATTIVA; l'unica proposta di Marco è PA-2027-0010 creata dal setup.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_IP3.sql eseguibile sul database di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite. |

| Test case ID | TC_GM_1.6 |
|---|---|
| Test frame | MA2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 8.d (errore del Modulo AI); RNF_IN_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_6 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_6 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; gli Host idonei sono Emanuele Russo e Paolo Ferri.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, HI4, IP1, ST1, AF1.

Setup a livello di Service e Control (fino alla fase 5): lo stub di ModuloAIClient solleva un'eccezione, come farebbe ModuloAIAdapter.

Setup nella fase 6 e nel test di sistema: ModuloAIAdapter resta nel percorso; la configurazione del backend punta l'URL del Modulo AI al server HTTP simulato, impostato per rispondere alla POST con un JSON malformato (campo del punteggio mancante e struttura non conforme al contratto).

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi individua la richiesta di Marco e seleziona il comando «Cerca Host idonei».

| Input | Valore |
|---|---|
| Richiesta selezionata | RA-2027-0001 – Marco Rossi – Milano, Navigli – 01/02/2027 – 30/06/2027 |
| Risposta del Modulo AI | eccezione dello stub / JSON malformato |

**Oracolo**

Il sistema non riesce a elaborare la graduatoria e mostra un messaggio di errore che informa Luigi dell'impossibilità di completare l'operazione e lo invita a riprovare (flusso 8.d).

La risposta malformata viene rifiutata da ModuloAIAdapter senza produrre punteggi (RNF_IN_1).

Stato finale: nessuna PropostaAbbinamento registrata; RA-2027-0001 resta ATTIVA; gli Host non risultano impegnati.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Stub in modalità errore fino alla fase 5; server HTTP simulato del Modulo AI nella fase 6 e nel test di sistema. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.7 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 8.d (mancato salvataggio della proposta) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_7 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_7 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; Emanuele Russo e Paolo Ferri sono Host idonei e liberi.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, HI4, PG1, IP1, MA1, AF1.

Setup a livello di sistema: dopo la visualizzazione del dettaglio di Emanuele Russo (passo 3) e prima dell'invio il tester revoca all'utente del database di test il permesso di INSERT sulla tabella delle proposte (REVOKE INSERT ON proposta_abbinamento FROM ineed_test): le verifiche di disponibilità leggono correttamente e il guasto avviene nel salvataggio. A livello di Service il mock di PropostaAbbinamentoRepository solleva un'eccezione di accesso ai dati su save.

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001; il sistema mostra una graduatoria valida con Emanuele Russo e Paolo Ferri (0,87 e 0,72 con risposte controllate).

3. Luigi seleziona «Visualizza dettaglio» per Emanuele Russo; il tester revoca il permesso di INSERT.

4. Luigi seleziona «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi |
| Host selezionato | Emanuele Russo |

5. Il tester ripristina il permesso di INSERT (GRANT) e verifica lo stato finale.

**Oracolo**

registraProposta(p) restituisce false: il sistema mostra un messaggio di errore che informa Luigi dell'impossibilità di completare l'operazione e lo invita a riprovare (flusso 8.d).

Non viene mostrata alcuna conferma di invio.

Stato finale: nessuna PropostaAbbinamento registrata, nessun salvataggio parziale; RA-2027-0001 resta ATTIVA ed Emanuele Russo non risulta impegnato.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.8 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso alternativo 7.b (ritorno senza invio) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_8 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Frontend: frontend/src/__tests__/matching.test.jsx (Vitest, solo interfaccia). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SR1, HI4, PG1, IP1, MA1, ST1 (richiesta RA-2027-0001 di Marco Rossi).

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001; il sistema mostra la graduatoria.

3. Luigi seleziona «Visualizza dettaglio» per Emanuele Russo.

4. Luigi decide di non procedere e seleziona il comando «Torna alle richieste».

**Oracolo**

Il sistema interrompe la selezione senza registrare alcuna proposta, mantiene la richiesta nello stato «Attiva» e mostra nuovamente l'elenco delle richieste attive (flusso 7.b).

Stato finale: nessuna PropostaAbbinamento creata; RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.9 |
|---|---|
| Test frame | SR1-HI3-PG1-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso principale con un solo Host idoneo; RF_GM_1, RF_GM_2, RF_GM_3; RNF_P_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_9 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_9 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA e Marco non ha impegni.

Setup: lo script setup_HI3.sql imposta la data di fine disponibilità dell'alloggio di Paolo Ferri (AL-2027-0005) al 31/05/2027, così che non copra il periodo richiesto: l'unico Host idoneo è Emanuele Russo.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.6).

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001.

3. Luigi seleziona «Visualizza dettaglio» per Emanuele Russo.

4. Luigi seleziona «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi |
| Host selezionato | Emanuele Russo |

**Oracolo**

In ogni ambiente: la graduatoria contiene un solo Host, Emanuele Russo, con il punteggio di compatibilità visibile (RF_GM_2); Paolo Ferri (periodo non coperto, coprePeriodo = false) e Marta Verdi (convivenza attiva) non compaiono (RF_GM_1).

Con risposte controllate (stub): il punteggio mostrato è 0,87. Con il Modulo AI reale: la richiesta JSON è conforme al contratto e la risposta contiene un punteggio per Emanuele Russo (RNF_IN_1); la graduatoria compare entro 10 secondi in 5 esecuzioni su 5 (PR_P1, RNF_P_1).

Il sistema registra la proposta con host Emanuele Russo, richiesta RA-2027-0001, operator Luigi, stato IN_ATTESA_RISPOSTA, esitoHost IN_ATTESA ed esitoGuest IN_ATTESA e mostra il messaggio di conferma dell'invio (RNF_U_2). RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_HI3.sql. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite e prima di ogni ripetizione di PR_P1, seguita ogni volta dall'esecuzione di setup_HI3.sql, così che l'unico Host idoneo resti Emanuele Russo. |

| Test case ID | TC_GM_1.10 |
|---|---|
| Test frame | SR1-HI4-PG1-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso principale, scenario SC_GM_1; RNF_P_1, RNF_IN_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_10 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/proposte/ e src/test/java/it/unisa/ineed/matching/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_10 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; Emanuele Russo e Paolo Ferri sono liberi; Marta Verdi è impegnata nella convivenza CV-2027-0001.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.6).

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi individua la richiesta di Marco e seleziona il comando «Cerca Host idonei».

3. Luigi seleziona «Visualizza dettaglio» per l'Host in prima posizione e consulta profilo, alloggio e questionario delle preferenze.

4. Luigi valuta positivamente l'abbinamento e seleziona «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi – Milano, Navigli – 01/02/2027 – 30/06/2027 |
| Host selezionato | Host in prima posizione (Emanuele Russo con risposte controllate) |

5. Il tester accede come l'Host selezionato e poi come Marco Rossi e apre in entrambi i casi la sezione «Proposte di abbinamento».

**Oracolo**

In ogni ambiente: la graduatoria contiene esattamente Emanuele Russo e Paolo Ferri, ciascuno con il punteggio visibile (RF_GM_2), in ordine di punteggio decrescente; Marta Verdi non compare (RF_GM_1).

Con risposte controllate (stub): l'ordine è Emanuele Russo (0,87), Paolo Ferri (0,72). Con il Modulo AI reale: la richiesta JSON è conforme al contratto e contiene, per Marco Rossi e per ciascuno dei due Host idonei, le risposte alle cinque domande D-01 – D-05 con i valori del dataset (§2.5), comprese quelle a testo libero usate per il punteggio semantico; la risposta contiene un punteggio per ciascuno dei due Host idonei e l'ordine mostrato è coerente con i punteggi restituiti (RNF_IN_1); la graduatoria compare entro 10 secondi in 5 esecuzioni su 5 (PR_P1, RNF_P_1).

Il dettaglio mostra profilo, alloggio di Milano, fattori di compatibilità e le risposte chiuse del questionario delle preferenze dell'Host presenti nel dataset (§2.5), con il comando «Invia proposta di abbinamento». Con risposte controllate (stub) l'Host è Emanuele Russo e le risposte sono «Non fumatore», «Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00», «Disponibile a condividere gli spazi comuni».

Il sistema verifica che né Marco né l'Host selezionato abbiano proposte pendenti o convivenze, registra la proposta (host = Host in prima posizione, richiesta RA-2027-0001, operator Luigi, stato IN_ATTESA_RISPOSTA, esitoHost ed esitoGuest IN_ATTESA) e mostra a Luigi il messaggio di conferma dell'invio (RNF_U_2).

Al passo 5 la proposta compare nell'elenco «Proposte di abbinamento» sia dell'Host sia di Marco Rossi, con stato «In attesa delle risposte» e il comando «Visualizza dettaglio».

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima di TC_GM_1.11 e prima di ogni ripetizione di PR_P1. |

| Test case ID | TC_GM_1.11 |
|---|---|
| Test frame | SR1-HI4-PG2-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso alternativo 6.a e invio a un Host non primo; RNF_P_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_11 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Richieste abitative». Control: src/test/java/it/unisa/ineed/matching/AvvioPropostaAbbinamentoControlTest.java; Frontend: frontend/src/__tests__/matching.test.jsx. |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

Stesso stato iniziale di TC_GM_1.10 (database reinizializzato): RA-2027-0001 ATTIVA, Emanuele Russo e Paolo Ferri liberi.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.6). La scelta PG2 è riferita alla posizione osservata: l'Host da selezionare è quello in seconda posizione nella graduatoria mostrata (Paolo Ferri con risposte controllate).

**Flusso di eventi**

1. Luigi accede alla propria area operativa e seleziona la sezione «Richieste abitative»; il sistema mostra l'elenco delle richieste abitative attive con il comando «Cerca Host idonei» per ciascuna.

2. Luigi seleziona «Cerca Host idonei» per la richiesta RA-2027-0001; il tester annota gli Host in prima e seconda posizione.

3. Luigi seleziona «Visualizza dettaglio» per l'Host in prima posizione.

4. Luigi seleziona il comando per tornare alla graduatoria (flusso 6.a).

5. Luigi seleziona «Visualizza dettaglio» per l'Host in seconda posizione.

6. Luigi seleziona «Invia proposta di abbinamento».

| Input | Valore |
|---|---|
| Richiesta | RA-2027-0001 – Marco Rossi |
| Host selezionato | Host in seconda posizione (Paolo Ferri con risposte controllate) |

**Oracolo**

Al passo 4 il sistema mostra di nuovo la graduatoria con lo stesso ordinamento del passo 2; al passo 5 mostra il dettaglio dell'Host in seconda posizione.

Con risposte controllate (stub): l'ordine è Emanuele Russo (0,87), Paolo Ferri (0,72) e l'Host selezionato è Paolo Ferri.

Con il Modulo AI reale: contratto JSON rispettato, un punteggio per ciascun Host idoneo, ordine decrescente; graduatoria entro 10 secondi in 5 esecuzioni su 5 (PR_P1, RNF_P_1).

Il sistema registra la proposta con host = Host in seconda posizione (l'Host scelto, non il primo), richiesta RA-2027-0001, operator Luigi, stato IN_ATTESA_RISPOSTA, esitoHost ed esitoGuest IN_ATTESA, e mostra il messaggio di conferma dell'invio.

Stato finale: nessuna proposta registrata con l'Host in prima posizione.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.6). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima di ogni ripetizione di PR_P1. |
