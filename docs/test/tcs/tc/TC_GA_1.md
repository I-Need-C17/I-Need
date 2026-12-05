# 3.2 TC_GA_1 – Registrazione alloggio

## 3.2.1 Test item

**UC_GA_1 – Registrazione alloggio** (attore: Host). L'Host registra il proprio alloggio con le informazioni richieste e il periodo di disponibilità; il sistema verifica completezza e validità dei dati e associa l'alloggio all'account dell'Host. Sono esercitati il flusso principale, il flusso alternativo 4.a (annullamento) e i flussi di errore 5.b (dati mancanti o non validi) e 5.c (errore tecnico). Requisiti verificati: RF_GA_1, RNF_U_2, RNF_A_2. RNF_A_1 è verificato a livello Control (test di integrazione, Test Plan §5.2).

Componenti coinvolte (sottosistema Gestione abitazione): AlloggioService, AlloggioRepository, AreaGeograficaRepository, UtenteRegistratoRepository, entity Alloggio, AreaGeografica e UtenteRegistrato.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Alloggio dell'Host | UtenteRegistrato.alloggio (associazione «registra», molteplicità 0..1), Alloggio.host | recuperaAlloggio(host: UtenteRegistrato): Alloggio |
| Modulo dell'alloggio | AreaGeografica.citta, zona; Alloggio.indirizzo, tipologia, dataInizioDisponibilita, dataFineDisponibilita | verificaDatiAlloggio(indirizzo, tipologia, area, dataInizio, dataFine): `List<String>` |
| Periodo di disponibilità | Alloggio.dataInizioDisponibilita, dataFineDisponibilita | verificaDatiAlloggio(…) |
| Salvataggio | Alloggio.codice, stato (StatoAlloggio.DISPONIBILE), host, areaGeografica | registraAlloggio(a: Alloggio): Boolean |
| Azione finale | — | — |

## 3.2.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Alloggio dell'Host (ambiente) | Alloggio già associato (molteplicità 0..1) | AH1 Nessun alloggio registrato | |
| | | AH2 Alloggio già registrato | [error] |
| Modulo dell'alloggio | Completezza dei campi obbligatori (città, zona, indirizzo, tipologia, date) | CO1 Tutti i campi compilati in formato corretto | [property completo] |
| | | CO2 Almeno un campo vuoto o in formato non valido | [error] |
| Periodo di disponibilità | Relazione tra data di fine e data di inizio | PE1 Data di fine successiva alla data di inizio | [if completo] |
| | | PE2 Data di fine precedente alla data di inizio | [error] |
| | | PE3 Data di fine uguale alla data di inizio | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
| | | ST2 Errore tecnico durante il salvataggio | [error] |
| Azione finale | Comando selezionato | AF1 Conferma inserimento | |
| | | AF2 Annulla prima della conferma | [single] |

## 3.2.3 Test frame

Senza vincoli: 2 × 2 × 3 × 2 × 2 = 48 frame. Con i vincoli:

- 5 frame da scelte [error]: AH2, CO2, PE2, PE3, ST2;
- 1 frame da scelta [single]: AF2;
- 1 combinazione valida: AH1 × CO1 × PE1 × ST1 × AF1.

Totale: **7 test frame**, da TC_GA_1.1 a TC_GA_1.7, in accordo con il §9.2.1 del Test Plan.

| Test case | Test frame | Descrizione | Esito atteso |
|---|---|---|---|
| TC_GA_1.1 | AH2 | Host con alloggio già registrato | Errato |
| TC_GA_1.2 | CO2 | Indirizzo vuoto | Errato |
| TC_GA_1.3 | PE2 | Date invertite: 30/06/2027 – 01/02/2027 (SC_GA_2) | Errato |
| TC_GA_1.4 | PE3 | Data di fine uguale alla data di inizio | Errato |
| TC_GA_1.5 | ST2 | Database non disponibile al salvataggio | Errato |
| TC_GA_1.6 | AF2 | L'Host compila il modulo e seleziona «Annulla» (flusso 4.a) | Corretto |
| TC_GA_1.7 | AH1-CO1-PE1-ST1-AF1 | Milano, Navigli, Via Ripa di Porta Ticinese 25, 01/02/2027 – 30/06/2027 (SC_GA_1) | Corretto |

## 3.2.4 Specifiche dei test case

| Test case ID | TC_GA_1.1 |
|---|---|
| Test frame | AH2 |
| Test item | UC_GA_1 – Registrazione alloggio – vincolo di molteplicità 0..1 tra Host e Alloggio |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_1 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_1 (JUnit). |

**Pre-condizione**

L'Host Giulia Bianchi è autenticata con ruolo HOST e si trova nella «Dashboard Host». Nel database è già registrato il suo alloggio AL-2026-0001 (Milano – Città Studi, Via Giovanni Pacini 14, 01/03/2026 – 30/06/2027, DISPONIBILE).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): modulo completo, periodo valido, database disponibile, azione di conferma.

Comportamento atteso dall'interfaccia secondo SC_GA_1: il pulsante «Inserisci abitazione» è mostrato solo all'Host che non ha ancora un alloggio. Il passo 3 verifica che anche il Service rifiuti la registrazione richiesta senza passare dall'interfaccia.

**Flusso di eventi**

1. Giulia seleziona la voce «La mia abitazione» dal menu di navigazione.

2. Giulia osserva la pagina «La mia abitazione».

3. Il tester invia all'API REST di registrazione dell'alloggio (MockMvc o client HTTP, con il token JWT di Giulia) i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Città Studi |
| Indirizzo | Via Giovanni Pacini 16 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/03/2027 |
| Data di fine disponibilità | 31/07/2027 |

**Oracolo**

Al passo 2 la pagina mostra l'alloggio AL-2026-0001 con i suoi dati e non contiene il pulsante «Inserisci abitazione».

Al passo 3 recuperaAlloggio(Giulia) restituisce l'alloggio esistente e la registrazione viene rifiutata con una risposta di errore che contiene un messaggio esplicito sull'alloggio già registrato (RNF_U_2).

Stato finale: per Giulia Bianchi esiste solo AL-2026-0001, con dati invariati; il numero di record di Alloggio è invariato.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). Per il passo 3: MockMvc o client HTTP con JWT dell'Host. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.2 |
|---|---|
| Test frame | CO2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (dati mancanti) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_2 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_2 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): PE1, ST1, AF1.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | (vuoto) |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 30/06/2027 |

4. Emanuele clicca sul pulsante «Conferma inserimento».

**Oracolo**

verificaDatiAlloggio restituisce una lista di errori non vuota e l'alloggio non viene registrato (flusso 5.b).

Il sistema resta sulla pagina «Inserisci abitazione», mostra un messaggio che indica il campo da valorizzare ed evidenzia il campo «Indirizzo».

Gli altri valori inseriti restano compilati nel modulo.

Stato finale: nessun Alloggio associato a Emanuele Russo.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.3 |
|---|---|
| Test frame | PE2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (periodo non valido), scenario SC_GA_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_3 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_3 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): CO1, ST1, AF1.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | Via Ripa di Porta Ticinese 25 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 30/06/2027 |
| Data di fine disponibilità | 01/02/2027 |

4. Emanuele clicca sul pulsante «Conferma inserimento» (primo invio).

5. Il tester verifica sul database che non sia stato creato alcun record.

6. Emanuele legge il messaggio, corregge le date e clicca di nuovo su «Conferma inserimento»:

| Input | Valore |
|---|---|
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 30/06/2027 |

**Oracolo**

Primo invio: il sistema rileva che la data di fine disponibilità (01/02/2027) precede la data di inizio (30/06/2027) e non registra l'alloggio; nessun record viene creato.

Il sistema resta sulla pagina «Inserisci abitazione», evidenzia in rosso i campi «Data di inizio disponibilità» e «Data di fine disponibilità» e mostra il messaggio «Il periodo di disponibilità non è valido: la data di fine deve essere successiva alla data di inizio. Correggi le date per proseguire».

Tutti i valori inseriti restano compilati.

Durante la correzione, dopo l'inserimento della nuova data di fine, il sistema rimuove l'evidenziazione in rosso e il messaggio di errore (SC_GA_2).

Dopo la correzione (passo 6): il sistema registra l'alloggio di Emanuele Russo (Milano – Navigli, Via Ripa di Porta Ticinese 25, 01/02/2027 – 30/06/2027, stato DISPONIBILE), mostra il messaggio «Abitazione inserita con successo» con il riepilogo e reindirizza a «La mia abitazione».

Checkpoint 1, subito dopo il primo invio (passo 5): nessun Alloggio associato a Emanuele Russo e valori del modulo conservati.

Checkpoint 2, dopo il secondo invio: esattamente un Alloggio associato a Emanuele Russo, con dataInizioDisponibilita 01/02/2027, dataFineDisponibilita 30/06/2027 e stato DISPONIBILE.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. Crea l'alloggio di Emanuele Russo: il database va reinizializzato prima dei test case successivi della suite. |

| Test case ID | TC_GA_1.4 |
|---|---|
| Test frame | PE3 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (valore di confine del periodo) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_4 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_4 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): CO1, ST1, AF1.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | Via Ripa di Porta Ticinese 25 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 01/02/2027 |

4. Emanuele clicca sul pulsante «Conferma inserimento».

**Oracolo**

Il sistema non registra l'alloggio, perché la data di fine non è successiva alla data di inizio.

Il sistema mostra il messaggio di errore sul periodo di disponibilità («… la data di fine deve essere successiva alla data di inizio …»), evidenzia in rosso i due campi data e conserva i valori inseriti.

Stato finale: nessun Alloggio associato a Emanuele Russo.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.5 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_5 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_5 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): CO1, PE1, AF1.

Setup a livello di sistema: dopo l'apertura della pagina «Inserisci abitazione» (passo 2) il tester revoca all'utente del database di test il permesso di INSERT sulla tabella degli alloggi (REVOKE INSERT ON alloggio FROM ineed_test): le letture riescono e il guasto avviene nel salvataggio. A livello di Service il mock di AlloggioRepository solleva un'eccezione di accesso ai dati su save.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | Via Ripa di Porta Ticinese 25 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 30/06/2027 |

4. Emanuele clicca sul pulsante «Conferma inserimento».

5. Il tester ripristina il permesso di INSERT (GRANT) e verifica lo stato finale.

**Oracolo**

registraAlloggio(a) restituisce false e il sistema mostra un messaggio che informa Emanuele della mancata registrazione dell'abitazione e lo invita a riprovare (flusso 5.c).

Non viene mostrata alcuna conferma.

Stato finale: nessun Alloggio associato a Emanuele Russo, nessun salvataggio parziale.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.6 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso alternativo 4.a (annullamento) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_6 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Frontend: frontend/src/__tests__/abitazione.test.jsx (Vitest, solo interfaccia). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): AH1, CO1, PE1, ST1.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | Via Ripa di Porta Ticinese 25 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 30/06/2027 |

4. Emanuele decide di non procedere e clicca sul pulsante «Annulla».

**Oracolo**

Il sistema interrompe l'inserimento senza registrare l'alloggio e ritorna alla pagina «La mia abitazione», che mostra ancora il messaggio «Non hai ancora inserito un'abitazione» (flusso 4.a).

Stato finale: nessun Alloggio associato a Emanuele Russo; registraAlloggio non viene invocato.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.7 |
|---|---|
| Test frame | AH1-CO1-PE1-ST1-AF1 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso principale, scenario SC_GA_1; RNF_U_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_7 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/abitazione/ – classi di test di AlloggioService, metodo TC_GA_1_7 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST, non ha alcun alloggio registrato (UtenteRegistrato.alloggio assente, scelta AH1) e si trova nella «Dashboard Host». Il database è disponibile.

**Flusso di eventi**

1. Emanuele seleziona la voce «La mia abitazione» dal menu di navigazione della «Dashboard Host».

2. Emanuele clicca sul pulsante «Inserisci abitazione»; il sistema mostra la pagina «Inserisci abitazione» con i campi «Città», «Zona o quartiere», «Indirizzo», «Tipologia di alloggio», «Data di inizio disponibilità», «Data di fine disponibilità» e i pulsanti «Conferma inserimento» e «Annulla».

3. Emanuele compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Indirizzo | Via Ripa di Porta Ticinese 25 |
| Tipologia di alloggio | Stanza singola in appartamento condiviso |
| Data di inizio disponibilità | 01/02/2027 |
| Data di fine disponibilità | 30/06/2027 |

4. Emanuele verifica i valori del modulo e clicca sul pulsante «Conferma inserimento».

**Oracolo**

Il sistema registra l'alloggio associandolo a Emanuele Russo, con un nuovo codice nel formato AL-AAAA-NNNN, diverso da quelli già presenti nel dataset (AL-2027-0001 nello scenario SC_GA_1; §2.3), area Milano – Navigli, indirizzo «Via Ripa di Porta Ticinese 25», tipologia «Stanza singola in appartamento condiviso», periodo 01/02/2027 – 30/06/2027 e stato DISPONIBILE.

Il sistema mostra il messaggio «Abitazione inserita con successo» con il riepilogo «<codice assegnato> – Milano, Navigli, Via Ripa di Porta Ticinese 25 – Stanza singola in appartamento condiviso – Dal 01/02/2027 al 30/06/2027 – Stato:

Disponibile» (RNF_U_2).

Il sistema reindirizza alla pagina «La mia abitazione», dove l'alloggio compare con stato «Disponibile».

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. Crea l'alloggio di Emanuele Russo: come previsto dal §2.4, lo script di popolamento viene rieseguito prima del test case successivo. |
