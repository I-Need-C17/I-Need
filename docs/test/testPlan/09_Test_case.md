# 9 Test case

## 9.1 TC_GR_1 – Presentazione richiesta abitativa

| Parametro | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Stato del Guest (ambiente) | Impegni in corso del Guest | SG1 Nessuna richiesta ATTIVA, proposta pendente o convivenza ATTIVA | |
|  |  | SG2 Richiesta ATTIVA già presente, con o senza proposta pendente | [error] |
|  |  | SG3 Convivenza ATTIVA | [error] |
| Modulo della richiesta | Completezza dei campi obbligatori (città, zona, date) | CO1 Tutti i campi compilati in formato corretto | [property completo] |
|  |  | CO2 Almeno un campo vuoto o in formato non valido | [error] |
| Periodo di permanenza | Relazione tra data di fine e data di inizio | PE1 Data di fine successiva alla data di inizio | [if completo] |
|  |  | PE2 Data di fine precedente alla data di inizio | [error] |
|  |  | PE3 Data di fine uguale alla data di inizio | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
|  |  | ST2 Errore tecnico durante il salvataggio | [error] |
| Azione finale | Comando selezionato | AF1 Conferma richiesta | |
|  |  | AF2 Annulla prima della conferma | [single] |

### 9.1.1 Elenco dei test case

| Test case | Test frame | Descrizione | Oracolo (sintesi) |
|---|---|---|---|
| TC_GR_1.1 | SG2 | Guest con una richiesta già ATTIVA (anche con proposta pendente) | Richiesta non registrata; messaggio che segnala la richiesta attiva esistente |
| TC_GR_1.2 | SG3 | Guest con convivenza ATTIVA | Richiesta non registrata; messaggio esplicito; stato del DB invariato |
| TC_GR_1.3 | CO2 | Zona non selezionata | Flusso 5.b: campo evidenziato, valori conservati, nessuna richiesta salvata |
| TC_GR_1.4 | PE2 | Date invertite: 30/06/2027 – 01/02/2027 (SC_GR_2) | Primo invio: messaggio «Impossibile creare la richiesta…», date in rosso, valori conservati, nessun record creato; dopo la correzione delle date la richiesta viene creata |
| TC_GR_1.5 | PE3 | Data di fine uguale alla data di inizio | Errore: la fine deve essere successiva all'inizio; nessuna richiesta salvata |
| TC_GR_1.6 | ST2 | Database non disponibile al salvataggio | Flusso 6.c: messaggio di mancata registrazione, invito a riprovare |
| TC_GR_1.7 | AF2 | Il Guest compila il modulo e seleziona «Annulla» (flusso 3.a) | Ritorno a «Le mie richieste abitative»; nessuna nuova richiesta registrata |
| TC_GR_1.8 | SG1-CO1-PE1-ST1-AF1 | Milano, Navigli, 01/02/2027 – 30/06/2027 (SC_GR_1) | Richiesta ATTIVA associata al Guest; riepilogo e messaggio di conferma (RNF_U_2); al più 7 passaggi (RNF_U_1) |

## 9.2 TC_GA_1 – Registrazione alloggio

| Parametro | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Alloggio dell'Host (ambiente) | Alloggio già associato (molteplicità 0..1) | AH1 Nessun alloggio registrato | |
|  |  | AH2 Alloggio già registrato | [error] |
| Modulo dell'alloggio | Completezza dei campi obbligatori (città, zona, indirizzo, tipologia, date) | CO1 Tutti i campi compilati in formato corretto | [property completo] |
|  |  | CO2 Almeno un campo vuoto o in formato non valido | [error] |
| Periodo di disponibilità | Relazione tra data di fine e data di inizio | PE1 Data di fine successiva alla data di inizio | [if completo] |
|  |  | PE2 Data di fine precedente alla data di inizio | [error] |
|  |  | PE3 Data di fine uguale alla data di inizio | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
|  |  | ST2 Errore tecnico durante il salvataggio | [error] |
| Azione finale | Comando selezionato | AF1 Conferma inserimento | |
|  |  | AF2 Annulla prima della conferma | [single] |

### 9.2.1 Elenco dei test case

| Test case | Test frame | Descrizione | Oracolo (sintesi) |
|---|---|---|---|
| TC_GA_1.1 | AH2 | Host con alloggio già registrato | Registrazione rifiutata; messaggio esplicito; alloggio esistente invariato |
| TC_GA_1.2 | CO2 | Indirizzo vuoto | Flusso 5.b: campo evidenziato, valori conservati, nessun alloggio salvato |
| TC_GA_1.3 | PE2 | Date invertite: 30/06/2027 – 01/02/2027 (SC_GA_2) | Primo invio: messaggio «Il periodo di disponibilità non è valido…», date in rosso, nessun record creato; dopo la correzione delle date l'alloggio viene creato (SC_GA_2) |
| TC_GA_1.4 | PE3 | Data di fine uguale alla data di inizio | Errore: la fine deve essere successiva all'inizio; nessun alloggio salvato |
| TC_GA_1.5 | ST2 | Database non disponibile al salvataggio | Flusso 5.c: messaggio di mancata registrazione, invito a riprovare |
| TC_GA_1.6 | AF2 | L'Host compila il modulo e seleziona «Annulla» (flusso 4.a) | Ritorno a «La mia abitazione»; nessun alloggio registrato |
| TC_GA_1.7 | AH1-CO1-PE1-ST1-AF1 | Milano, Navigli, Via Ripa di Porta Ticinese 25, 01/02/2027 – 30/06/2027 (SC_GA_1) | Alloggio DISPONIBILE associato all'Host; riepilogo mostrato; ritorno a «La mia abitazione» |

## 9.3 TC_GM_1 – Avvio proposta di abbinamento

### 9.3.1 Specifica di Category Partition

| Parametro | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Richiesta abitativa selezionata | Stato della richiesta | SR1 ATTIVA | [property attiva] |
|  |  | SR2 ABBINATA o ANNULLATA | [error] |
| Host idonei (ambiente) | Alloggi compatibili per area e periodo e Host liberi | HI1 Nessun alloggio compatibile per area e periodo | [error] |
|  |  | HI2 Alloggi compatibili, ma tutti gli Host impegnati | [error] |
|  |  | HI3 Un solo Host idoneo | [if attiva] [property idonei] |
|  |  | HI4 Più Host idonei | [if attiva] [property idonei, piuHost] |
| Host selezionato | Posizione in graduatoria | PG1 Primo in graduatoria | [if idonei] |
|  |  | PG2 Successivo al primo | [if piuHost] |
| Parti della proposta (ambiente) | Impegni al momento dell'invio | IP1 Host e Guest senza impegni | [if idonei] |
|  |  | IP2 Host con proposta pendente o convivenza attiva | [error] |
|  |  | IP3 Guest con proposta pendente | [error] |
| Modulo AI (ambiente) | Esito del calcolo di compatibilità | MA1 Risposta valida con punteggio | |
|  |  | MA2 Servizio non raggiungibile o risposta non valida | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
|  |  | ST2 Errore tecnico durante il salvataggio della proposta | [error] |
| Azione dopo la graduatoria | Comando selezionato | AF1 Invia proposta di abbinamento | |
|  |  | AF2 Torna alle richieste senza inviare | [single] |

### 9.3.2 Elenco dei test case

| Test case | Test frame | Descrizione | Oracolo (sintesi) |
|---|---|---|---|
| TC_GM_1.1 | SR2 | Richiesta già ABBINATA | Comando «Cerca Host idonei» non disponibile o rifiutato; nessuna proposta |
| TC_GM_1.2 | HI1 | Milano, Isola: nessun alloggio compatibile (SC_GM_2) | Flusso 4.c: messaggio di assenza di Host idonei; richiesta resta ATTIVA |
| TC_GM_1.3 | HI2 | Alloggi compatibili, ma tutti gli Host con proposta pendente o convivenza attiva | Flusso 4.c: nessuna graduatoria; richiesta resta ATTIVA |
| TC_GM_1.4 | IP2 | Host impegnato in un'altra proposta tra la graduatoria e l'invio | Proposta non registrata; messaggio esplicito (RF_GM_3) |
| TC_GM_1.5 | IP3 | Guest già destinatario di un'altra proposta pendente al momento dell'invio | Proposta non registrata; messaggio esplicito (RF_GM_3) |
| TC_GM_1.6 | MA2 | Modulo AI che restituisce un errore | Flusso 8.d: messaggio di errore, nessuna proposta, stati invariati |
| TC_GM_1.7 | ST2 | Errore del database nel salvataggio della proposta, dopo una graduatoria valida | Flusso 8.d: nessuna proposta registrata; stati invariati; invito a riprovare |
| TC_GM_1.8 | AF2 | Graduatoria mostrata; l'Operator seleziona «Torna alle richieste» (flusso 7.b) | Nessuna proposta registrata; richiesta resta ATTIVA |
| TC_GM_1.9 | SR1-HI3-PG1-IP1-MA1-ST1-AF1 | Unico Host idoneo, invio della proposta | Graduatoria di un Host; proposta IN_ATTESA_RISPOSTE, esitoHost ed esitoGuest IN_ATTESA |
| TC_GM_1.10 | SR1-HI4-PG1-IP1-MA1-ST1-AF1 | Richiesta di Marco, invio al primo Host (Emanuele) (SC_GM_1) | Graduatoria decrescente con punteggio visibile, entro 10 s (RNF_P_1); proposta registrata; messaggio di conferma all'Operator; proposta consultabile da Host e Guest |
| TC_GM_1.11 | SR1-HI4-PG2-IP1-MA1-ST1-AF1 | Invio a un Host non primo dopo la consultazione di più dettagli (flusso 6.a) | Proposta registrata con l'Host scelto, non con il primo |

## 9.4 TC_GM_2 – Risposta alla proposta di abbinamento

| Parametro | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Convivente che risponde | Ruolo rispetto alla proposta | RC1 Guest destinatario | |
|  |  | RC2 Host destinatario | [single] |
|  |  | RC3 Utente non destinatario o con ruolo Operator | [error] |
| Proposta (ambiente) | Stato della proposta | SP1 IN_ATTESA_RISPOSTE | [property pendente] |
|  |  | SP2 ACCETTATA o RIFIUTATA | [error] |
| Proposta (ambiente) | Esito della controparte | EX1 IN_ATTESA | [if pendente] |
|  |  | EX2 ACCETTATA | [if pendente] |
| Risposta espressa | Azione del Convivente | RE1 Accetta proposta | |
|  |  | RE2 Rifiuta proposta e conferma | |
|  |  | RE3 Rifiuta proposta e annulla nella finestra di dialogo | [single] |
|  |  | RE4 Torna all'elenco senza rispondere | [single] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Risposta registrata | |
|  |  | ST2 Errore tecnico durante la registrazione della risposta | [error] |

### 9.4.1 Elenco dei test case

| Test case | Test frame | Descrizione | Oracolo (sintesi) |
|---|---|---|---|
| TC_GM_2.1 | RC3 | Utente estraneo alla proposta o Operator che invoca la risposta | Accesso negato (RNF_A_1); proposta invariata |
| TC_GM_2.2 | SP2 | Proposta già ACCETTATA o RIFIUTATA | Comandi di risposta non disponibili o rifiutati; stato invariato |
| TC_GM_2.3 | ST2 | Errore del database nella registrazione della risposta | Flusso 6.d: risposta non registrata, stato invariato, invito a riprovare |
| TC_GM_2.4 | RC2 | L'Host accetta per primo | esitoHost ACCETTATA; proposta resta IN_ATTESA_RISPOSTE; messaggio di attesa dell'altra parte (7.a) |
| TC_GM_2.5 | RE3 | Rifiuto annullato nella finestra di conferma | Finestra chiusa; proposta ed esiti invariati |
| TC_GM_2.6 | RE4 | Ritorno all'elenco senza rispondere (flusso 5.c) | Elenco delle proposte mostrato; proposta ed esiti invariati |
| TC_GM_2.7 | RC1-SP1-EX1-RE1-ST1 | Il Guest accetta per primo | esitoGuest ACCETTATA; proposta IN_ATTESA_RISPOSTE; dettaglio con alloggio, periodo, dati essenziali e informazioni del questionario delle preferenze della controparte (RF_GM_9) |
| TC_GM_2.8 | RC1-SP1-EX1-RE2-ST1 | Il Guest rifiuta per primo | Proposta RIFIUTATA; richiesta del Guest resta ATTIVA; richiesta e proposta restano registrate (RNF_A_3) |
| TC_GM_2.9 | RC1-SP1-EX2-RE1-ST1 | Luca accetta PA-2027-0005 già accettata da Giulia (SC_GM_3) | Convivenza ATTIVA creata; proposta ACCETTATA; richiesta ABBINATA; richiesta e proposta restano registrate (RNF_A_3) |
| TC_GM_2.10 | RC1-SP1-EX2-RE2-ST1 | Luca rifiuta PA-2027-0005 e conferma (SC_GM_4) | Proposta RIFIUTATA; richiesta resta ATTIVA; pulsanti di risposta non più disponibili |

## 9.5 TC_GC_1 – Consultazione stato convivenze

| Parametro | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Filtro stato (Convivenza.stato) | Valore selezionato | FS1 Tutti (nessun filtro) | |
|  |  | FS2 ATTIVA | |
|  |  | FS3 CONCLUSA | |
| Periodo di inizio (Convivenza.dataInizio) | Intervallo «dal – al» | PI1 Non impostato | |
|  |  | PI2 Intervallo valido | [single] |
|  |  | PI3 «al» precedente a «dal» | [error] |
| Filtro nominativo Host o Guest | Corrispondenza con Host o Guest | FN1 Vuoto | |
|  |  | FN2 Nominativo con convivenze | [single] |
| Convivenze nel database (ambiente) | Corrispondenza con i criteri | RS1 Almeno una convivenza soddisfa i criteri | |
|  |  | RS2 Nessuna convivenza soddisfa i criteri, poi modifica dei filtri e nuova ricerca | [single] |
| Recupero dati (ambiente) | Esito dell'accesso al database | ST1 Recupero completato | |
|  |  | ST2 Errore tecnico nel recupero | [error] |

### 9.5.1 Elenco dei test case

| Test case | Test frame | Descrizione | Oracolo (sintesi) |
|---|---|---|---|
| TC_GC_1.1 | PI3 | Periodo di inizio con «al» precedente a «dal» | Errore di validazione dei criteri; elenco non filtrato; filtri conservati |
| TC_GC_1.2 | ST2 | Database non disponibile | Flusso 2.c: messaggio di impossibilità di consultare i dati, invito a riprovare |
| TC_GC_1.3 | PI2 | Inizio 01/02/2027 – 28/02/2027 | Solo le convivenze iniziate nell'intervallo |
| TC_GC_1.4 | FN2 | Filtro Host «Marta Verdi» | Elenco con la sola CV-2027-0001 |
| TC_GC_1.5 | RS2 | Stato CONCLUSA e inizio a febbraio 2027, poi stato ATTIVA e nuova ricerca (SC_GC_2, flusso 3.b) | Prima ricerca: lista vuota e filtri conservati; seconda: solo CV-2027-0001; dettaglio corretto |
| TC_GC_1.6 | FS1-PI1-FN1-RS1-ST1 | Elenco completo e dettaglio di CV-2027-0001 (SC_GC_1) | Tutte le convivenze; dettaglio con Host, Guest, alloggio, date e stato |
| TC_GC_1.7 | FS2-PI1-FN1-RS1-ST1 | Solo stato ATTIVA | Solo convivenze ATTIVA |
| TC_GC_1.8 | FS3-PI1-FN1-RS1-ST1 | Solo stato CONCLUSA | Solo convivenze CONCLUSA, storico conservato (RNF_A_3) |
