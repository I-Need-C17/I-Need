# 3.1 TC_GR_1 – Presentazione richiesta abitativa

## 3.1.1 Test item

**UC_GR_1 – Presentazione richiesta abitativa** (attore: Guest). Il Guest indica area geografica e periodo di permanenza; il sistema verifica completezza, validità formale e coerenza temporale dei dati e registra la richiesta abitativa solo se è completa e valida. Sono esercitati il flusso principale, il flusso alternativo 3.a (annullamento) e i flussi di errore 5.b (dati mancanti o non validi) e 6.c (errore tecnico). Requisiti verificati: RF_GR_1, RNF_U_1, RNF_U_2, RNF_A_2. La scelta SG3 (convivenza attiva) non deriva da RF_GR_1, che vieta solo richieste attive e proposte pendenti, ma dalla entry condition di UC_GR_1. RNF_A_1 è affidato ai test di integrazione del livello Control (Test Plan, §5.2).

Componenti coinvolte (sottosistema Gestione richieste abitative): RichiestaAbitativaService, RichiestaAbitativaRepository, AreaGeograficaRepository, entity RichiestaAbitativa e AreaGeografica. La tabella lega i parametri del Category Partition agli elementi del Class Diagram.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Stato del Guest | RichiestaAbitativa.stato, PropostaAbbinamento.stato, Convivenza.stato | puoPresentareRichiesta(guest: UtenteRegistrato): Boolean |
| Modulo della richiesta | AreaGeografica.citta, AreaGeografica.zona, RichiestaAbitativa.dataInizioPermanenza, dataFinePermanenza | elencaAree(): `List<AreaGeografica>`, verificaDati(area, dataInizio, dataFine): `List<String>` |
| Periodo di permanenza | RichiestaAbitativa.dataInizioPermanenza, dataFinePermanenza | verificaDati(area, dataInizio, dataFine): `List<String>` |
| Salvataggio | RichiestaAbitativa.codice, stato (StatoRichiesta.ATTIVA), guest, areaGeografica | registra(r: RichiestaAbitativa): Boolean |
| Azione finale | — | — |

## 3.1.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Stato del Guest (ambiente) | Impegni in corso del Guest | SG1 Nessuna richiesta ATTIVA, proposta pendente o convivenza ATTIVA | |
| | | SG2 Richiesta ATTIVA già presente, con o senza proposta pendente | [error] |
| | | SG3 Convivenza ATTIVA | [error] |
| Modulo della richiesta | Completezza dei campi obbligatori (città, zona, date) | CO1 Tutti i campi compilati in formato corretto | [property completo] |
| | | CO2 Almeno un campo vuoto o in formato non valido | [error] |
| Periodo di permanenza | Relazione tra data di fine e data di inizio | PE1 Data di fine successiva alla data di inizio | [if completo] |
| | | PE2 Data di fine precedente alla data di inizio | [error] |
| | | PE3 Data di fine uguale alla data di inizio | [error] |
| Salvataggio (ambiente) | Esito della persistenza | ST1 Salvataggio completato | |
| | | ST2 Errore tecnico durante il salvataggio | [error] |
| Azione finale | Comando selezionato | AF1 Conferma richiesta | |
| | | AF2 Annulla prima della conferma | [single] |

## 3.1.3 Test frame

Senza vincoli la specifica genererebbe 3 × 2 × 3 × 2 × 2 = 72 frame. Con i vincoli:

- 6 frame da scelte [error]: SG2, SG3, CO2, PE2, PE3, ST2;
- 1 frame da scelta [single]: AF2;
- 1 combinazione valida: SG1 × CO1 × PE1 × ST1 × AF1 (PE1 ammessa perché CO1 assegna la proprietà completo).

Totale: **8 test frame**, da TC_GR_1.1 a TC_GR_1.8, in accordo con il §9.1.1 del Test Plan.

| Test case | Test frame | Descrizione | Esito atteso |
|---|---|---|---|
| TC_GR_1.1 | SG2 | Guest con una richiesta già ATTIVA (anche con proposta pendente) | Errato |
| TC_GR_1.2 | SG3 | Guest con convivenza ATTIVA | Errato |
| TC_GR_1.3 | CO2 | Zona non selezionata | Errato |
| TC_GR_1.4 | PE2 | Date invertite: 30/06/2027 – 01/02/2027 (SC_GR_2) | Errato |
| TC_GR_1.5 | PE3 | Data di fine uguale alla data di inizio | Errato |
| TC_GR_1.6 | ST2 | Database non disponibile al salvataggio | Errato |
| TC_GR_1.7 | AF2 | Il Guest compila il modulo e seleziona «Annulla» (flusso 3.a) | Corretto |
| TC_GR_1.8 | SG1-CO1-PE1-ST1-AF1 | Milano, Navigli, 01/02/2027 – 30/06/2027 (SC_GR_1) | Corretto |

## 3.1.4 Specifiche dei test case

| Test case ID | TC_GR_1.1 |
|---|---|
| Test frame | SG2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – vincolo di RF_GR_1 (nessuna altra richiesta attiva o proposta pendente) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_1 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_1 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la sua richiesta RA-2027-0004 (Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato ATTIVA ed è oggetto della proposta pendente PA-2027-0005 (IN_ATTESA_RISPOSTA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): modulo completo, periodo valido, database disponibile, azione di conferma.

Comportamento adottato (§2.3): la verifica puoPresentareRichiesta è eseguita all'avvio della presentazione, quando il Guest seleziona «Nuova richiesta».

**Flusso di eventi**

1. Luca seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Luca clicca sul pulsante «Nuova richiesta».

| Input | Valore |
|---|---|
| Guest | Luca (U-GUEST-02) |
| Richiesta esistente | RA-2027-0004, ATTIVA |
| Proposta pendente | PA-2027-0005 |

**Oracolo**

puoPresentareRichiesta(Luca) restituisce false: il sistema non apre la pagina «Crea richiesta abitativa» e mostra un messaggio esplicito che segnala la richiesta abitativa già attiva (RNF_U_2).

Stato finale: per Luca esiste solo RA-2027-0004, invariata con stato ATTIVA; PA-2027-0005 invariata; il numero di record di RichiestaAbitativa è invariato.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.2 |
|---|---|
| Test frame | SG3 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – entry condition di UC_GR_1 (nessuna convivenza attiva) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_2 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_2 (JUnit). |

**Pre-condizione**

Il Guest Andrea Neri è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Andrea partecipa alla convivenza CV-2027-0001 (Host Marta Verdi) con stato ATTIVA; la sua richiesta RA-2027-0010 ha stato ABBINATA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): modulo completo, periodo valido, database disponibile, azione di conferma.

Comportamento adottato (§2.3): la verifica puoPresentareRichiesta è eseguita all'avvio della presentazione.

**Flusso di eventi**

1. Andrea seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Andrea clicca sul pulsante «Nuova richiesta».

| Input | Valore |
|---|---|
| Guest | Andrea Neri (U-GUEST-04) |
| Convivenza in corso | CV-2027-0001, ATTIVA |

**Oracolo**

puoPresentareRichiesta(Andrea Neri) restituisce false: il sistema non apre la pagina «Crea richiesta abitativa» e mostra un messaggio esplicito che segnala la convivenza in corso (RNF_U_2).

Stato finale: nessuna nuova RichiestaAbitativa; CV-2027-0001 e RA-2027-0010 invariate.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.3 |
|---|---|
| Test frame | CO2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (dati mancanti) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_3 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_3 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, ha compilato il questionario delle preferenze, non ha richieste, proposte pendenti o convivenze (SG1) e si trova nella «Dashboard Guest».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): periodo valido (PE1), ST1, AF1.

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | (nessuna selezione) |
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 30/06/2027 |

4. Marco clicca sul pulsante «Conferma richiesta».

**Oracolo**

verificaDati restituisce una lista di errori non vuota e la richiesta non viene registrata (flusso 5.b).

Il sistema resta sulla pagina «Crea richiesta abitativa», mostra un messaggio che indica il campo da valorizzare ed evidenzia il campo «Zona o quartiere».

I valori già inseriti («Milano», «01/02/2027», «30/06/2027») restano compilati nel modulo.

Stato finale: nessuna RichiestaAbitativa associata a Marco Rossi.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.4 |
|---|---|
| Test frame | PE2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (date non coerenti), scenario SC_GR_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_4 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_4 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, non ha richieste, proposte pendenti o convivenze (SG1) e si trova nella «Dashboard Guest».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): campi compilati (CO1), ST1, AF1.

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Data di inizio permanenza | 30/06/2027 |
| Data di fine permanenza | 01/02/2027 |

4. Marco clicca sul pulsante «Conferma richiesta» (primo invio).

5. Il tester verifica sul database che non sia stato creato alcun record.

6. Marco corregge le date e clicca di nuovo su «Conferma richiesta»:

| Input | Valore |
|---|---|
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 30/06/2027 |

**Oracolo**

Primo invio: il sistema rileva che la data di fine permanenza precede la data di inizio e non registra la richiesta: nessun identificativo viene assegnato e nessun record viene creato.

Il sistema resta sulla pagina «Crea richiesta abitativa» e mostra in cima al modulo il messaggio «Impossibile creare la richiesta: la data di fine permanenza deve essere successiva alla data di inizio permanenza. Correggi le date e riprova.»

I campi «Data di inizio permanenza» e «Data di fine permanenza» sono evidenziati in rosso; restano compilati i valori «Milano», «Navigli», «30/06/2027» e «01/02/2027».

Dopo la correzione (passo 6): il sistema registra la richiesta di Marco Rossi (Milano – Navigli, 01/02/2027 – 30/06/2027, stato ATTIVA) e mostra il messaggio «Richiesta abitativa creata con successo» con il riepilogo.

Checkpoint 1, subito dopo il primo invio (passo 5): nessuna RichiestaAbitativa associata a Marco Rossi e valori del modulo conservati.

Checkpoint 2, dopo il secondo invio: esattamente una RichiestaAbitativa associata a Marco Rossi, con dataInizioPermanenza 01/02/2027, dataFinePermanenza 30/06/2027 e stato ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. Crea la richiesta di Marco Rossi: il database va reinizializzato prima dei test case successivi della suite. |

| Test case ID | TC_GR_1.5 |
|---|---|
| Test frame | PE3 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (valore di confine del periodo) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_5 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_5 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, non ha richieste, proposte pendenti o convivenze (SG1) e si trova nella «Dashboard Guest».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): CO1, ST1, AF1.

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 01/02/2027 |

4. Marco clicca sul pulsante «Conferma richiesta».

**Oracolo**

Il sistema non registra la richiesta, perché la data di fine non è successiva alla data di inizio.

Il sistema mostra il messaggio di errore sulle date («… la data di fine permanenza deve essere successiva alla data di inizio permanenza …»), evidenzia in rosso i due campi data e conserva i valori inseriti.

Stato finale: nessuna RichiestaAbitativa associata a Marco Rossi.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.6 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 6.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_6 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_6 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, non ha richieste, proposte pendenti o convivenze (SG1) e si trova nella «Dashboard Guest».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): CO1, PE1, AF1.

Setup a livello di sistema: dopo l'apertura della pagina «Crea richiesta abitativa» (passo 2) il tester revoca all'utente del database di test il permesso di INSERT sulla tabella delle richieste abitative (REVOKE INSERT ON richiesta_abitativa FROM ineed_test): le letture riescono e il guasto avviene nel salvataggio. A livello di Service il mock di RichiestaAbitativaRepository solleva un'eccezione di accesso ai dati su save.

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 30/06/2027 |

4. Marco clicca sul pulsante «Conferma richiesta».

5. Il tester ripristina il permesso di INSERT (GRANT) e verifica lo stato finale.

**Oracolo**

Il Control delega la creazione e la registrazione a `RichiestaAbitativaService.creaRichiesta(guest, areaId, dataInizio, dataFine)`, come previsto dal contratto REST. Se il salvataggio genera un errore tecnico (ad esempio per un problema di accesso al database), l'eccezione non viene convertita in un esito applicativo di mancata registrazione: risale al gestore comune e il POST restituisce una risposta `5xx Server Error`.

Il client non deve mostrare una conferma di avvenuta registrazione; presenta invece un messaggio di errore tecnico che informa l'utente che la richiesta non è stata completata e che può riprovare. Il testo preciso e il formato della risposta HTTP seguono il gestore comune dell'applicazione.

Stato finale: nessuna `RichiestaAbitativa` associata a Marco Rossi, nessun salvataggio parziale.

**Distinzione rispetto all'operazione `registra(r)`.** Il metodo di Service `registra(RichiestaAbitativa)`, mantenuto per compatibilità con le operazioni condivise, conserva il proprio contratto Boolean e restituisce `false` quando intercetta una `DataAccessException`. Tale comportamento non descrive il flusso REST di questo test: il Control invoca `creaRichiesta(...)`, il cui errore tecnico viene propagato e mappato in HTTP 5xx.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.7 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso alternativo 3.a (annullamento) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_7 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Frontend: frontend/src/__tests__/accesso.test.jsx (Vitest, solo interfaccia). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, non ha richieste, proposte pendenti o convivenze e si trova nella «Dashboard Guest».

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SG1, CO1, PE1, ST1.

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 30/06/2027 |

4. Marco decide di non procedere e clicca sul pulsante «Annulla».

**Oracolo**

Il sistema interrompe la compilazione senza registrare la richiesta e mostra nuovamente la pagina «Le mie richieste abitative», con il messaggio «Non hai ancora inserito richieste abitative» (flusso 3.a).

Stato finale: nessuna RichiestaAbitativa associata a Marco Rossi; registra non viene invocato.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.8 |
|---|---|
| Test frame | SG1-CO1-PE1-ST1-AF1 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso principale, scenario SC_GR_1; RNF_U_1, RNF_U_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_8 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/richieste/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_8 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST, ha compilato il questionario delle preferenze, non ha richieste, proposte pendenti o convivenze e si trova nella «Dashboard Guest». Il database è disponibile.

Il tester conta le azioni dell'utente a partire dalla «Dashboard Guest» (RNF_U_1).

**Flusso di eventi**

1. Marco seleziona la voce «Le mie richieste» dal menu di navigazione della «Dashboard Guest».

2. Marco clicca sul pulsante «Nuova richiesta»; il sistema mostra la pagina «Crea richiesta abitativa» con i campi «Città», «Zona o quartiere», «Data di inizio permanenza», «Data di fine permanenza» e i pulsanti «Conferma richiesta» e «Annulla».

3. Marco compila il modulo con i seguenti input:

| Input | Valore |
|---|---|
| Città | Milano |
| Zona o quartiere | Navigli |
| Data di inizio permanenza | 01/02/2027 |
| Data di fine permanenza | 30/06/2027 |

4. Marco verifica i valori del modulo e clicca sul pulsante «Conferma richiesta».

**Oracolo**

Il sistema registra la richiesta abitativa associandola a Marco Rossi, con un nuovo codice nel formato RA-AAAA-NNNN, diverso da quelli già presenti nel dataset (RA-2027-0001 nello scenario SC_GR_1; §2.3), area Milano – Navigli, periodo 01/02/2027 – 30/06/2027 e stato ATTIVA.

Il sistema mostra il messaggio «Richiesta abitativa creata con successo» con il riepilogo «<codice assegnato> – Milano, Navigli – Dal 01/02/2027 al 30/06/2027 – Stato: Attiva» (RNF_U_2) e reindirizza alla pagina «Le mie richieste abitative», dove la richiesta compare con stato «Attiva».

La richiesta è completata in 7 azioni dell'utente (voce di menu, «Nuova richiesta», città, zona, data di inizio, data di fine, «Conferma richiesta»), quindi in al più 7 passaggi (RNF_U_1).

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. Crea la richiesta di Marco Rossi: come previsto dal §2.4, lo script di popolamento viene rieseguito prima del test case successivo. |
