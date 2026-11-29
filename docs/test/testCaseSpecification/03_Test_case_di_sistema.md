# 3 Test case di sistema

Questa sezione riporta, per ciascuno dei cinque casi d'uso, la specifica di Category Partition e le schede dei test case. Le tabelle di Category Partition sono quelle del Test Plan (§9); i parametri sono ricavati dagli attributi delle entity del Class Diagram ristrutturato dell'ODD.

## 3.1 TC_GR_1 – Presentazione richiesta abitativa

### 3.1.1 Test item

**UC_GR_1 – Presentazione richiesta abitativa** (attore: Guest). Il Guest indica area geografica e periodo di permanenza; il sistema verifica completezza, validità formale e coerenza temporale dei dati e registra la richiesta abitativa solo se è completa e valida. Sono esercitati il flusso principale, il flusso alternativo 3.a (annullamento) e i flussi di errore 5.b (dati mancanti o non validi) e 6.c (errore tecnico). Requisiti verificati: RF_GR_1, RNF_U_1, RNF_U_2, RNF_A_2. La scelta SG3 (convivenza attiva) non deriva da RF_GR_1, che vieta solo richieste attive e proposte pendenti, ma dalla entry condition di UC_GR_1. RNF_A_1 è affidato ai test di integrazione del livello Control (Test Plan, §5.2).

Componenti coinvolte (sottosistema Gestione richieste abitative): RichiestaAbitativaService, RichiestaAbitativaRepository, AreaGeograficaRepository, entity RichiestaAbitativa e AreaGeografica. La tabella lega i parametri del Category Partition agli elementi del Class Diagram.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Stato del Guest | RichiestaAbitativa.stato, PropostaAbbinamento.stato, Convivenza.stato | puoPresentareRichiesta(guest: UtenteRegistrato): Boolean |
| Modulo della richiesta | AreaGeografica.citta, AreaGeografica.zona, RichiestaAbitativa.dataInizioPermanenza, dataFinePermanenza | elencaAree(): List<AreaGeografica>, verificaDati(area, dataInizio, dataFine): List<String> |
| Periodo di permanenza | RichiestaAbitativa.dataInizioPermanenza, dataFinePermanenza | verificaDati(area, dataInizio, dataFine): List<String> |
| Salvataggio | RichiestaAbitativa.codice, stato (StatoRichiesta.ATTIVA), guest, areaGeografica | registra(r: RichiestaAbitativa): Boolean |
| Azione finale | — | — |

### 3.1.2 Specifica di Category Partition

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

### 3.1.3 Test frame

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

### 3.1.4 Specifiche dei test case

| Test case ID | TC_GR_1.1 |
|---|---|
| Test frame | SG2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – vincolo di RF_GR_1 (nessuna altra richiesta attiva o proposta pendente) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_1 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_1 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la sua richiesta RA-2027-0004 (Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato ATTIVA ed è oggetto della proposta pendente PA-2027-0005 (IN_ATTESA_RISPOSTA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): modulo completo, periodo valido, database disponibile, azione di conferma.

Comportamento adottato (§2.5): la verifica puoPresentareRichiesta è eseguita all'avvio della presentazione, quando il Guest seleziona «Nuova richiesta».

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.2 |
|---|---|
| Test frame | SG3 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – entry condition di UC_GR_1 (nessuna convivenza attiva) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_2 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_2 (JUnit). |

**Pre-condizione**

Il Guest Andrea Neri è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Andrea partecipa alla convivenza CV-2027-0001 (Host Marta Verdi) con stato ATTIVA; la sua richiesta RA-2027-0010 ha stato ABBINATA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): modulo completo, periodo valido, database disponibile, azione di conferma.

Comportamento adottato (§2.5): la verifica puoPresentareRichiesta è eseguita all'avvio della presentazione.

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.3 |
|---|---|
| Test frame | CO2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (dati mancanti) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_3 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_3 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.4 |
|---|---|
| Test frame | PE2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (date non coerenti), scenario SC_GR_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_4 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_4 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. Crea la richiesta di Marco Rossi: il database va reinizializzato prima dei test case successivi della suite. |

| Test case ID | TC_GR_1.5 |
|---|---|
| Test frame | PE3 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 5.b (valore di confine del periodo) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_5 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_5 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.6 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso di errore 6.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_6 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_6 (JUnit). |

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

registra(r) restituisce false (salvata = false, come nel sequence diagram SD_UC_GR_1) e il sistema mostra un messaggio che informa Marco della mancata registrazione e lo invita a riprovare (flusso 6.c).

Non viene mostrata alcuna conferma di avvenuta registrazione.

Stato finale: nessuna RichiestaAbitativa associata a Marco Rossi, nessun salvataggio parziale.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.7 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso alternativo 3.a (annullamento) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_7 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_7 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GR_1.8 |
|---|---|
| Test frame | SG1-CO1-PE1-ST1-AF1 |
| Test item | UC_GR_1 – Presentazione richiesta abitativa – flusso principale, scenario SC_GR_1; RNF_U_1, RNF_U_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RichiestaAbitativaSystemTest.java, metodo TC_GR_1_8 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Guest» → «Le mie richieste». Service: src/test/java/it/unisa/ineed/service/ – classi di test di RichiestaAbitativaService, metodo TC_GR_1_8 (JUnit). |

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

Il sistema registra la richiesta abitativa associandola a Marco Rossi, con codice nel formato RA-AAAA-NNNN (RA-2027-0001 nello scenario SC_GR_1), area Milano – Navigli, periodo 01/02/2027 – 30/06/2027 e stato ATTIVA.

Il sistema mostra il messaggio «Richiesta abitativa creata con successo» con il riepilogo «RA-2027-0001 – Milano, Navigli – Dal 01/02/2027 al 30/06/2027 – Stato: Attiva» (RNF_U_2) e reindirizza alla pagina «Le mie richieste abitative», dove la richiesta compare con stato «Attiva».

La richiesta è completata in 7 azioni dell'utente (voce di menu, «Nuova richiesta», città, zona, data di inizio, data di fine, «Conferma richiesta»), quindi in al più 7 passaggi (RNF_U_1).

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su RichiestaAbitativaService con mock di RichiestaAbitativaRepository, PropostaAbbinamentoRepository e ConvivenzaRepository. Dataset della suite TC_GR_1. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. Crea la richiesta di Marco Rossi: come previsto dal §2.4, lo script di popolamento viene rieseguito prima del test case successivo. |

## 3.2 TC_GA_1 – Registrazione alloggio

### 3.2.1 Test item

**UC_GA_1 – Registrazione alloggio** (attore: Host). L'Host registra il proprio alloggio con le informazioni richieste e il periodo di disponibilità; il sistema verifica completezza e validità dei dati e associa l'alloggio all'account dell'Host. Sono esercitati il flusso principale, il flusso alternativo 4.a (annullamento) e i flussi di errore 5.b (dati mancanti o non validi) e 5.c (errore tecnico). Requisiti verificati: RF_GA_1, RNF_U_2, RNF_A_2. RNF_A_1 è verificato a livello Control (test di integrazione, Test Plan §5.2).

Componenti coinvolte (sottosistema Gestione abitazione): AlloggioService, AlloggioRepository, AreaGeograficaRepository, UtenteRegistratoRepository, entity Alloggio, AreaGeografica e UtenteRegistrato.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Alloggio dell'Host | UtenteRegistrato.alloggio (associazione «registra», molteplicità 0..1), Alloggio.host | recuperaAlloggio(host: UtenteRegistrato): Alloggio |
| Modulo dell'alloggio | AreaGeografica.citta, zona; Alloggio.indirizzo, tipologia, dataInizioDisponibilita, dataFineDisponibilita | verificaDatiAlloggio(indirizzo, tipologia, area, dataInizio, dataFine): List<String> |
| Periodo di disponibilità | Alloggio.dataInizioDisponibilita, dataFineDisponibilita | verificaDatiAlloggio(…) |
| Salvataggio | Alloggio.codice, stato (StatoAlloggio.DISPONIBILE), host, areaGeografica | registraAlloggio(a: Alloggio): Boolean |
| Azione finale | — | — |

### 3.2.2 Specifica di Category Partition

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

### 3.2.3 Test frame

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

### 3.2.4 Specifiche dei test case

| Test case ID | TC_GA_1.1 |
|---|---|
| Test frame | AH2 |
| Test item | UC_GA_1 – Registrazione alloggio – vincolo di molteplicità 0..1 tra Host e Alloggio |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_1 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_1 (JUnit). |

**Pre-condizione**

L'Host Giulia Bianchi è autenticata con ruolo HOST e si trova nella «Dashboard Host». Nel database è già registrato il suo alloggio AL-2026-0001 (Milano – Città Studi, Via Giovanni Pacini 14, 01/02/2027 – 30/06/2027, DISPONIBILE).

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). Per il passo 3: MockMvc o client HTTP con JWT dell'Host. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.2 |
|---|---|
| Test frame | CO2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (dati mancanti) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_2 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_2 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.3 |
|---|---|
| Test frame | PE2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (periodo non valido), scenario SC_GA_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_3 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_3 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. Crea l'alloggio di Emanuele Russo: il database va reinizializzato prima dei test case successivi della suite. |

| Test case ID | TC_GA_1.4 |
|---|---|
| Test frame | PE3 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.b (valore di confine del periodo) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_4 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_4 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.5 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso di errore 5.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_5 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_5 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.6 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso alternativo 4.a (annullamento) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_6 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_6 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GA_1.7 |
|---|---|
| Test frame | AH1-CO1-PE1-ST1-AF1 |
| Test item | UC_GA_1 – Registrazione alloggio – flusso principale, scenario SC_GA_1; RNF_U_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RegistrazioneAlloggioSystemTest.java, metodo TC_GA_1_7 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Host» → «La mia abitazione». Service: src/test/java/it/unisa/ineed/service/ – classi di test di AlloggioService, metodo TC_GA_1_7 (JUnit). |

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

Il sistema registra l'alloggio associandolo a Emanuele Russo, con codice nel formato AL-AAAA-NNNN (AL-2027-0001 nello scenario SC_GA_1), area Milano – Navigli, indirizzo «Via Ripa di Porta Ticinese 25», tipologia «Stanza singola in appartamento condiviso», periodo 01/02/2027 – 30/06/2027 e stato DISPONIBILE.

Il sistema mostra il messaggio «Abitazione inserita con successo» con il riepilogo «AL-2027-0001 – Milano, Navigli, Via Ripa di Porta Ticinese 25 – Stanza singola in appartamento condiviso – Dal 01/02/2027 al 30/06/2027 – Stato:

Disponibile» (RNF_U_2).

Il sistema reindirizza alla pagina «La mia abitazione», dove l'alloggio compare con stato «Disponibile».

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su AlloggioService con mock di AlloggioRepository, AreaGeograficaRepository e UtenteRegistratoRepository. Dataset della suite TC_GA_1 (senza l'alloggio di Emanuele Russo). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. Crea l'alloggio di Emanuele Russo: come previsto dal §2.4, lo script di popolamento viene rieseguito prima del test case successivo. |

## 3.3 TC_GM_1 – Avvio proposta di abbinamento

### 3.3.1 Test item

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

### 3.3.2 Specifica di Category Partition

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

### 3.3.3 Test frame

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
| TC_GM_1.8 | AF2 | Graduatoria mostrata; l'Operator seleziona «Torna alle richieste» (flusso 7.b) | Corretto |
| TC_GM_1.9 | SR1-HI3-PG1-IP1-MA1-ST1-AF1 | Unico Host idoneo, invio della proposta | Corretto |
| TC_GM_1.10 | SR1-HI4-PG1-IP1-MA1-ST1-AF1 | Richiesta di Marco, invio al primo Host (Emanuele) (SC_GM_1) | Corretto |
| TC_GM_1.11 | SR1-HI4-PG2-IP1-MA1-ST1-AF1 | Invio a un Host non primo dopo la consultazione di più dettagli (flusso 6.a) | Corretto |

Nel dataset della suite la richiesta RA-2027-0001 di Marco Rossi (Milano – Navigli, 01/02/2027 – 30/06/2027) ha tre alloggi nella stessa area che coprono il periodo: Emanuele Russo e Paolo Ferri, liberi, e Marta Verdi, impegnata nella convivenza CV-2027-0001. Gli Host idonei attesi sono quindi Emanuele Russo e Paolo Ferri (HI4); Marta Verdi deve essere esclusa (RF_GM_1, RF_GM_3).

### 3.3.4 Specifiche dei test case

| Test case ID | TC_GM_1.1 |
|---|---|
| Test frame | SR2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – precondizione «richiesta attiva» (RF_GM_1) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_1 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_1 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Per il passo 3: MockMvc o client HTTP con JWT dell'Operator. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.2 |
|---|---|
| Test frame | HI1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 4.c, scenario SC_GM_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_2 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_2 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.3 |
|---|---|
| Test frame | HI2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 4.c (Host impegnati, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_3 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_3 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.4 |
|---|---|
| Test frame | IP2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – verifica della disponibilità dell'Host all'invio (passo 8, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_4 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_4 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_IP2.sql eseguibile sul database di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite. |

| Test case ID | TC_GM_1.5 |
|---|---|
| Test frame | IP3 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – verifica della disponibilità del Guest all'invio (passo 8, RF_GM_3) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_5 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_5 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_IP3.sql eseguibile sul database di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite. |

| Test case ID | TC_GM_1.6 |
|---|---|
| Test frame | MA2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 8.d (errore del Modulo AI); RNF_IN_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_6 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_6 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Stub in modalità errore fino alla fase 5; server HTTP simulato del Modulo AI nella fase 6 e nel test di sistema. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.7 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso di errore 8.d (mancato salvataggio della proposta) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_7 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_7 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Accesso amministrativo al database di test per REVOKE/GRANT. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.8 |
|---|---|
| Test frame | AF2 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso alternativo 7.b (ritorno senza invio) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_8 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_8 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GM_1.9 |
|---|---|
| Test frame | SR1-HI3-PG1-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso principale con un solo Host idoneo; RF_GM_1, RF_GM_2, RF_GM_3; RNF_P_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_9 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_9 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA e Marco non ha impegni.

Setup: lo script setup_HI3.sql imposta la data di fine disponibilità dell'alloggio di Paolo Ferri (AL-2027-0005) al 31/05/2027, così che non copra il periodo richiesto: l'unico Host idoneo è Emanuele Russo.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.5).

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. Script setup_HI3.sql. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima dei test case successivi della suite e prima di ogni ripetizione di PR_P1. |

| Test case ID | TC_GM_1.10 |
|---|---|
| Test frame | SR1-HI4-PG1-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso principale, scenario SC_GM_1; RNF_P_1, RNF_IN_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_10 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_10 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

La richiesta RA-2027-0001 di Marco Rossi è ATTIVA; Emanuele Russo e Paolo Ferri sono liberi; Marta Verdi è impegnata nella convivenza CV-2027-0001.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.5).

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

Con risposte controllate (stub): l'ordine è Emanuele Russo (0,87), Paolo Ferri (0,72). Con il Modulo AI reale: la richiesta JSON è conforme al contratto, la risposta contiene un punteggio per ciascuno dei due Host idonei e l'ordine mostrato è coerente con i punteggi restituiti (RNF_IN_1); la graduatoria compare entro 10 secondi in 5 esecuzioni su 5 (PR_P1, RNF_P_1).

Il dettaglio mostra profilo, alloggio di Milano e fattori di compatibilità, con il comando «Invia proposta di abbinamento».

Il sistema verifica che né Marco né l'Host selezionato abbiano proposte pendenti o convivenze, registra la proposta (host = Host in prima posizione, richiesta RA-2027-0001, operator Luigi, stato IN_ATTESA_RISPOSTA, esitoHost ed esitoGuest IN_ATTESA) e mostra a Luigi il messaggio di conferma dell'invio (RNF_U_2).

Al passo 5 la proposta compare nell'elenco «Proposte di abbinamento» sia dell'Host sia di Marco Rossi, con stato «In attesa delle risposte» e il comando «Visualizza dettaglio».

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima di TC_GM_1.11 e prima di ogni ripetizione di PR_P1. |

| Test case ID | TC_GM_1.11 |
|---|---|
| Test frame | SR1-HI4-PG2-IP1-MA1-ST1-AF1 |
| Test item | UC_GM_1 – Avvio proposta di abbinamento – flusso alternativo 6.a e invio a un Host non primo; RNF_P_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/AvvioPropostaSystemTest.java, metodo TC_GM_1_11 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Richieste abitative». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, MatchingService, metodo TC_GM_1_11 (JUnit). |

**Pre-condizione**

L'Operator Luigi è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator».

Stesso stato iniziale di TC_GM_1.10 (database reinizializzato): RA-2027-0001 ATTIVA, Emanuele Russo e Paolo Ferri liberi.

Con il Modulo AI reale si applica la procedura PR_P1 per RNF_P_1 (§2.5). La scelta PG2 è riferita alla posizione osservata: l'Host da selezionare è quello in seconda posizione nella graduatoria mostrata (Paolo Ferri con risposte controllate).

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

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. Modulo AI con risposte controllate (stub di ModuloAIClient: Emanuele Russo – Marco Rossi 0,87; Paolo Ferri – Marco Rossi 0,72) fino alla fase 5; Modulo AI reale nella fase 6 e nel test di sistema (§2.5). A livello di Service: driver JUnit su MatchingService e PropostaAbbinamentoService. Dataset della suite TC_GM_1. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator; richiede la reinizializzazione del database prima di ogni ripetizione di PR_P1. |

## 3.4 TC_GM_2 – Risposta alla proposta di abbinamento

### 3.4.1 Test item

**UC_GM_2 – Risposta alla proposta di abbinamento** (attore: Convivente, cioè l'Host o il Guest destinatari della proposta). Il Convivente consulta una proposta ricevuta e la accetta o la rifiuta; il sistema registra la risposta e aggiorna lo stato della proposta, attivando la convivenza quando entrambe le parti hanno accettato. Sono esercitati il flusso principale, i flussi alternativi 7.a (manca la risposta dell'altra parte), 5.b (rifiuto) e 5.c (ritorno all'elenco senza rispondere), l'annullamento del rifiuto nella finestra di conferma e il flusso di errore 6.d (errore tecnico). Requisiti verificati: RF_GM_5, RF_GM_6, RF_GM_7, RF_GM_9, RNF_U_2, RNF_A_1 (TC_GM_2.1), RNF_A_3. Gli stati attesi seguono lo statechart SCD_GM_PROPOSTA_ABBINAMENTO del RAD.

Componenti coinvolte: PropostaAbbinamentoService e PropostaAbbinamentoRepository (Gestione proposte), RichiestaAbitativaService (Gestione richieste abitative), ConvivenzaRepository ed entity Convivenza (Gestione convivenza).

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi (ODD) |
|---|---|---|
| Convivente che risponde | UtenteRegistrato.ruolo, PropostaAbbinamento.host, richiesta.guest | PropostaAbbinamentoService.verificaPuoRispondere(p, c) |
| Stato della proposta | PropostaAbbinamento.stato (StatoProposta) | verificaPuoRispondere(p, c) |
| Esito della controparte | PropostaAbbinamento.esitoHost, esitoGuest (EsitoRisposta) | accettataDaEntrambi(p) |
| Risposta espressa | PropostaAbbinamento.esitoHost / esitoGuest, stato; Convivenza.stato; RichiestaAbitativa.stato | accetta(p, c), rifiuta(p, c), avviaConvivenza(p), RichiestaAbitativaService.segnaAbbinata(r) |
| Salvataggio | PropostaAbbinamento, Convivenza (tramite ConvivenzaRepository) | accetta(p, c), rifiuta(p, c), avviaConvivenza(p) |

Il dettaglio della proposta mostrato al Convivente (RF_GM_9) non è un parametro del Category Partition: è un output osservato negli oracoli, prodotto da PropostaAbbinamentoService.componiDettaglio(p: PropostaAbbinamento) a partire da Alloggio, periodo, dati essenziali di UtenteRegistrato e QuestionarioPreferenze della controparte.

### 3.4.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Convivente che risponde | Ruolo rispetto alla proposta | RC1 Guest destinatario | |
| | | RC2 Host destinatario | [single] |
| | | RC3 Utente non destinatario o con ruolo Operator | [error] |
| Proposta (ambiente) | Stato della proposta | SP1 IN_ATTESA_RISPOSTA | [property pendente] |
| | | SP2 ACCETTATA o RIFIUTATA | [error] |
| | Esito della controparte | EX1 IN_ATTESA | [if pendente] |
| | | EX2 ACCETTATA | [if pendente] |
| Risposta espressa | Azione del Convivente | RE1 Accetta proposta | |
| | | RE2 Rifiuta proposta e conferma | |
| | | RE3 Rifiuta proposta e annulla nella finestra di dialogo | [single] |
| | | RE4 Torna all'elenco senza rispondere | [single] |
| | Esito della persistenza | ST1 Risposta registrata | |
| Salvataggio (ambiente) | | ST2 Errore tecnico durante la registrazione della risposta | [error] |

### 3.4.3 Test frame

Senza vincoli: 3 × 2 × 2 × 4 × 2 = 96 frame. Con i vincoli:

- 3 frame da scelte [error]: RC3, SP2, ST2;
- 3 frame da scelte [single]: RC2, RE3, RE4;
- 4 combinazioni valide: RC1 × SP1 × {EX1, EX2} × {RE1, RE2} × ST1 (EX1 ed EX2 ammesse perché SP1 assegna la proprietà pendente).

Totale: **10 test frame**, da TC_GM_2.1 a TC_GM_2.10, in accordo con il §9.4.1 del Test Plan. I frame RC2, RE3 e RE4 sono costituiti dalla sola scelta [single]; le schede riportano come valori di setup (§2.2) la proposta usata: PA-2027-0006, con il Guest ancora in attesa, per RC2; PA-2027-0005, già accettata dall'Host, per RE3 e RE4.

| Test case | Test frame | Descrizione | Esito atteso |
|---|---|---|---|
| TC_GM_2.1 | RC3 | Utente estraneo alla proposta o Operator che invoca la risposta | Errato |
| TC_GM_2.2 | SP2 | Proposta già ACCETTATA o RIFIUTATA | Errato |
| TC_GM_2.3 | ST2 | Errore del database nella registrazione della risposta | Errato |
| TC_GM_2.4 | RC2 | L'Host accetta per primo | Corretto |
| TC_GM_2.5 | RE3 | Rifiuto annullato nella finestra di conferma | Corretto |
| TC_GM_2.6 | RE4 | Ritorno all'elenco senza rispondere (flusso 5.c) | Corretto |
| TC_GM_2.7 | RC1-SP1-EX1-RE1-ST1 | Il Guest accetta per primo | Corretto |
| TC_GM_2.8 | RC1-SP1-EX1-RE2-ST1 | Il Guest rifiuta per primo | Corretto |
| TC_GM_2.9 | RC1-SP1-EX2-RE1-ST1 | Luca accetta PA-2027-0005 già accettata da Giulia (SC_GM_3) | Corretto |
| TC_GM_2.10 | RC1-SP1-EX2-RE2-ST1 | Luca rifiuta PA-2027-0005 e conferma (SC_GM_4) | Corretto |

### 3.4.4 Specifiche dei test case

| Test case ID | TC_GM_2.1 |
|---|---|
| Test frame | RC3 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – separazione dei permessi (RNF_A_1) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_1 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_1 (JUnit). |

**Pre-condizione**

Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

Il Guest Marco Rossi (U-GUEST-01), estraneo alla proposta, è autenticato e dispone di un token JWT valido.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): proposta pendente con esitoHost ACCETTATA, azione di accettazione, database disponibile.

La variante con ruolo Operator della stessa scelta RC3 rientra nei test di integrazione del livello Control (Test Plan, §5.2).

**Flusso di eventi**

1. Marco Rossi seleziona la voce «Proposte di abbinamento» dal menu di navigazione.

2. Marco apre l'indirizzo del dettaglio della proposta PA-2027-0005 e, tramite l'API REST, invia il comando di accettazione:

| Input | Valore |
|---|---|
| Utente | Marco Rossi (GUEST, non destinatario) |
| Proposta | PA-2027-0005 |
| Azione | Accetta proposta |

**Oracolo**

Al passo 1 PA-2027-0005 non compare nell'elenco delle proposte di Marco.

Al passo 2 verificaPuoRispondere restituisce false e il sistema risponde con accesso negato (HTTP 403); il dettaglio non viene mostrato e non sono disponibili pulsanti di risposta (RNF_A_1).

Stato finale: PA-2027-0005 invariata (IN_ATTESA_RISPOSTA, esitoHost ACCETTATA, esitoGuest IN_ATTESA); nessuna Convivenza creata; RA-2027-0004 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. MockMvc o client HTTP con JWT del Guest estraneo. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'utente. |

| Test case ID | TC_GM_2.2 |
|---|---|
| Test frame | SP2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – proposta non più pendente |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_2 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_2 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST. Nel database la proposta PA-2027-0002 (Host Chiara Galli – Guest Luca) ha stato RIFIUTATA, esitoHost RIFIUTATA ed esitoGuest IN_ATTESA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): RC1, RE1, ST1.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute, in cui PA-2027-0002 compare con stato «Rifiutata».

2. Luca clicca su «Visualizza dettaglio» per PA-2027-0002; il sistema mostra le informazioni sulla proposta con stato «Rifiutata» e il solo comando «Torna alle proposte».

3. Il tester invia all'API REST il comando di accettazione con il token di Luca:

| Input | Valore |
|---|---|
| Proposta | PA-2027-0002 (RIFIUTATA) |
| Azione | Accetta proposta |

**Oracolo**

Al passo 2 il dettaglio mostra la proposta con stato «Rifiutata»; i pulsanti «Accetta proposta» e «Rifiuta proposta» non sono presenti.

Il comando inviato all'API viene rifiutato con un messaggio esplicito, perché la proposta non è pendente.

Stato finale: PA-2027-0002 invariata; nessuna Convivenza creata (RNF_A_3: il record resta nello storico).

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. MockMvc o client HTTP con JWT del Guest. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.3 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso di errore 6.d (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_3 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_3 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): RC1, SP1, EX2, RE1.

Setup a livello di sistema: dopo l'apertura del dettaglio della proposta (passo 2) il tester revoca all'utente del database di test il permesso di UPDATE sulla tabella delle proposte (REVOKE UPDATE ON proposta_abbinamento FROM ineed_test): verificaPuoRispondere legge correttamente la proposta e il guasto avviene nella registrazione della risposta.

Setup a livello di Service: il mock di PropostaAbbinamentoRepository restituisce PA-2027-0005 su findById e solleva un'eccezione di accesso ai dati su save, così che il guasto avvenga nel punto di scrittura della risposta.

Setup a livello di integrazione (atomicità): repository reali su PostgreSQL di test; un ConvivenzaRepository spia solleva un'eccezione su save, cioè dopo l'aggiornamento della proposta e prima della creazione della convivenza, che con l'accettazione di Luca verrebbe attivata perché l'Host ha già accettato.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Luca individua la proposta PA-2027-0005 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Luca seleziona il comando «Accetta proposta».

| Input | Valore |
|---|---|
| Convivente | Luca (GUEST destinatario) |
| Proposta | PA-2027-0005 |
| Azione | Accetta proposta |

4. Il tester ripristina il permesso di UPDATE (GRANT) e verifica lo stato finale.

**Oracolo**

Il sistema non riesce a registrare la risposta e mostra un messaggio che informa Luca dell'impossibilità di completare l'operazione e lo invita a riprovare (flusso 6.d).

Non viene mostrata alcuna conferma di accettazione.

Stato finale (dopo il ripristino del permesso a livello di sistema; dopo il rollback della transazione a livello di integrazione):

PA-2027-0005 invariata (IN_ATTESA_RISPOSTA, esitoHost ACCETTATA, esitoGuest IN_ATTESA); nessuna Convivenza creata; RA-2027-0004 resta ATTIVA. Nessun aggiornamento parziale su proposta, richiesta o convivenza.

A livello di Service: accetta(p, c) restituisce false e avviaConvivenza e segnaAbbinata non vengono completati.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. Accesso amministrativo al database di test per REVOKE/GRANT (sistema); repository spia di ConvivenzaRepository su PostgreSQL di test (integrazione). |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.4 |
|---|---|
| Test frame | RC2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 7.a, risposta dell'Host |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_4 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_4 (JUnit). |

**Pre-condizione**

L'Host Emanuele Russo è autenticato con ruolo HOST e si trova nella «Dashboard Host». Nel database la proposta PA-2027-0006 (Host Emanuele Russo – Guest Marco Rossi, alloggio AL-2027-0001 in Via Ripa di Porta Ticinese 25, Milano – Navigli, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost IN_ATTESA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0001 di Marco Rossi è ATTIVA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): SP1, EX1 (il Guest non ha risposto), RE1, ST1.

**Flusso di eventi**

1. Emanuele seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Emanuele individua la proposta PA-2027-0006 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Emanuele seleziona il comando «Accetta proposta».

| Input | Valore |
|---|---|
| Convivente | Emanuele Russo (HOST destinatario) |
| Proposta | PA-2027-0006 |
| Azione | Accetta proposta |

**Oracolo**

Il sistema registra l'accettazione dell'Host: esitoHost passa da IN_ATTESA ad ACCETTATA.

Poiché il Guest non ha ancora risposto, la proposta resta IN_ATTESA_RISPOSTA e non viene creata alcuna convivenza (flusso 7.a).

Il sistema mostra un messaggio che conferma l'accettazione e informa che è ancora necessaria la risposta dell'altra parte (RNF_U_2).

Stato finale: esitoGuest IN_ATTESA; RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GM_2.5 |
|---|---|
| Test frame | RE3 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – annullamento del rifiuto nella finestra di conferma |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_5 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_5 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): RC1, SP1, EX2, ST1.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Luca individua la proposta PA-2027-0005 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Luca seleziona il comando «Rifiuta proposta»; il sistema apre la finestra «Conferma rifiuto proposta» con il messaggio «Sei sicuro di voler rifiutare la proposta PA-2027-0005 dell'Host Giulia Bianchi?» e i pulsanti «Conferma» e «Annulla».

4. Luca seleziona «Annulla».

| Input | Valore |
|---|---|
| Proposta | PA-2027-0005 |
| Azione | Rifiuta proposta, poi Annulla |

**Oracolo**

Il sistema chiude la finestra di dialogo e resta sul dettaglio della proposta, con i pulsanti «Accetta proposta» e «Rifiuta proposta» ancora disponibili.

rifiuta non viene invocato. Stato finale: PA-2027-0005 invariata (IN_ATTESA_RISPOSTA, esitoHost ACCETTATA, esitoGuest IN_ATTESA); RA-2027-0004 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.6 |
|---|---|
| Test frame | RE4 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.c (ritorno senza risposta) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_6 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_6 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): RC1, SP1, EX2, ST1.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Luca individua la proposta PA-2027-0005 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Luca decide di non rispondere e seleziona il comando «Torna alle proposte».

| Input | Valore |
|---|---|
| Proposta | PA-2027-0005 |
| Azione | Torna all'elenco senza rispondere |

**Oracolo**

Il sistema interrompe la consultazione senza registrare alcuna risposta e mostra nuovamente l'elenco delle proposte, con PA-2027-0005 nello stato «In attesa delle risposte» (flusso 5.c).

accetta e rifiuta non vengono invocati. Stato finale: PA-2027-0005 invariata (esitoHost ACCETTATA, esitoGuest IN_ATTESA); RA-2027-0004 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.7 |
|---|---|
| Test frame | RC1-SP1-EX1-RE1-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 7.a, risposta del Guest; consultazione del Convivente proposto (RF_GM_9) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_7 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_7 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0006 (Host Emanuele Russo – Guest Marco Rossi, alloggio AL-2027-0001 in Via Ripa di Porta Ticinese 25, Milano – Navigli, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost IN_ATTESA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0001 di Marco Rossi è ATTIVA.

**Flusso di eventi**

1. Marco seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Marco individua la proposta PA-2027-0006 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Marco seleziona il comando «Accetta proposta».

| Input | Valore |
|---|---|
| Convivente | Marco Rossi (GUEST destinatario) |
| Proposta | PA-2027-0006 |
| Azione | Accetta proposta |

**Oracolo**

Al passo 2 il dettaglio mostra (RF_GM_9): l'alloggio (Via Ripa di Porta Ticinese 25, Milano – Navigli, Stanza singola in appartamento condiviso); il periodo 01/02/2027 – 30/06/2027; i dati essenziali dell'Host (nominativo «Emanuele Russo», ruolo «Host»); le risposte del suo questionario delle preferenze presenti nel dataset: «Non fumatore», «Lavora da casa nei giorni feriali», «Disponibile a condividere la cucina».

Il sistema registra l'accettazione del Guest: esitoGuest passa da IN_ATTESA ad ACCETTATA.

Poiché l'Host non ha ancora risposto, la proposta resta IN_ATTESA_RISPOSTA, nessuna convivenza viene creata e il sistema mostra il messaggio che conferma l'accettazione e segnala che manca la risposta dell'altra parte (flusso 7.a, RNF_U_2).

Stato finale: esitoHost IN_ATTESA; RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.8 |
|---|---|
| Test frame | RC1-SP1-EX1-RE2-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.b (rifiuto) con controparte in attesa; RF_GM_7 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_8 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_8 (JUnit). |

**Pre-condizione**

Il Guest Marco Rossi è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0006 (Host Emanuele Russo – Guest Marco Rossi, alloggio AL-2027-0001 in Via Ripa di Porta Ticinese 25, Milano – Navigli, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost IN_ATTESA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0001 di Marco Rossi è ATTIVA.

**Flusso di eventi**

1. Marco seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Marco individua la proposta PA-2027-0006 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Marco seleziona il comando «Rifiuta proposta»; il sistema apre la finestra «Conferma rifiuto proposta».

4. Marco seleziona «Conferma».

| Input | Valore |
|---|---|
| Convivente | Marco Rossi (GUEST destinatario) |
| Proposta | PA-2027-0006 |
| Azione | Rifiuta proposta e Conferma |

**Oracolo**

Il sistema registra il rifiuto: esitoGuest passa a RIFIUTATA e lo stato della proposta passa da IN_ATTESA_RISPOSTA a RIFIUTATA (flusso 5.b).

La richiesta RA-2027-0001 di Marco resta ATTIVA ed è di nuovo disponibile per futuri abbinamenti; nessuna convivenza viene creata.

Il sistema mostra il messaggio che conferma il rifiuto (RNF_U_2); nella lista la proposta compare con stato «Rifiutata» e senza pulsanti di risposta.

Stato finale: i record di PA-2027-0006 (stato RIFIUTATA) e di RA-2027-0001 (stato ATTIVA) restano registrati nel database, senza cancellazioni fisiche (RNF_A_3).

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.9 |
|---|---|
| Test frame | RC1-SP1-EX2-RE1-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso principale, scenario SC_GM_3; RF_GM_6, RNF_A_3 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_9 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_9 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest», dove compare l'indicazione «1 proposta in attesa di risposta». Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Luca individua la proposta PA-2027-0005 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Luca esamina le informazioni sull'Host e sull'alloggio e seleziona «Accetta proposta».

| Input | Valore |
|---|---|
| Convivente | Luca (GUEST destinatario) |
| Proposta | PA-2027-0005 |
| Azione | Accetta proposta |

4. Luca seleziona la voce «Le mie convivenze» dal menu di navigazione.

**Oracolo**

Il sistema verifica che la proposta sia pendente e che Luca non abbia già risposto, registra l'accettazione (esitoGuest ACCETTATA) e, poiché anche esitoHost è ACCETTATA (accettataDaEntrambi = true), porta la proposta allo stato ACCETTATA.

Il sistema crea la convivenza tra Giulia Bianchi e Luca con alloggio AL-2026-0001 (Via Giovanni Pacini 14, Milano), periodo 01/02/2027 – 30/06/2027 e stato ATTIVA (codice nel formato CV-AAAA-NNNN, CV-2027-0005 nello scenario) e segna la richiesta RA-2027-0004 come ABBINATA.

Il sistema mostra il messaggio «Proposta di abbinamento accettata con successo. Entrambi i conviventi hanno accettato la proposta e la convivenza è stata attivata.» con il riepilogo della convivenza (RNF_U_2); al passo 4 la convivenza compare in «Le mie convivenze» con stato «Attiva».

Stato finale: i record di PA-2027-0005 (stato ACCETTATA) e di RA-2027-0004 (stato ABBINATA) restano registrati nel database, senza cancellazioni fisiche (RNF_A_3).

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.10 |
|---|---|
| Test frame | RC1-SP1-EX2-RE2-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.b, scenario SC_GM_4; RF_GM_7 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_10 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/service/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_10 (JUnit). |

**Pre-condizione**

Il Guest Luca è autenticato con ruolo GUEST e si trova nella «Dashboard Guest». Nel database la proposta PA-2027-0005 (Host Giulia Bianchi – Guest Luca, alloggio AL-2026-0001 in Via Giovanni Pacini 14, Milano – Città Studi, 01/02/2027 – 30/06/2027) ha stato IN_ATTESA_RISPOSTA, esitoHost ACCETTATA ed esitoGuest IN_ATTESA; la richiesta RA-2027-0004 di Luca è ATTIVA.

**Flusso di eventi**

1. Luca seleziona la voce «Proposte di abbinamento» dal menu di navigazione; il sistema mostra l'elenco delle proposte ricevute con stato e comando «Visualizza dettaglio».

2. Luca individua la proposta PA-2027-0005 e clicca su «Visualizza dettaglio»; il sistema mostra informazioni sulla proposta, sulla controparte, sull'alloggio, le risposte già espresse e i pulsanti «Accetta proposta», «Rifiuta proposta» e «Torna alle proposte».

3. Luca seleziona «Rifiuta proposta»; il sistema apre la finestra «Conferma rifiuto proposta» con il messaggio «Sei sicuro di voler rifiutare la proposta PA-2027-0005 dell'Host Giulia Bianchi?».

4. Luca seleziona «Conferma».

| Input | Valore |
|---|---|
| Convivente | Luca (GUEST destinatario) |
| Proposta | PA-2027-0005 |
| Azione | Rifiuta proposta e Conferma |

5. Luca seleziona la voce «Le mie richieste» dal menu di navigazione.

**Oracolo**

Il sistema registra il rifiuto: esitoGuest passa da IN_ATTESA a RIFIUTATA e lo stato della proposta da IN_ATTESA_RISPOSTA a RIFIUTATA, anche se l'Host aveva accettato; nessuna convivenza viene creata.

Il sistema chiude la finestra e mostra il messaggio «Proposta di abbinamento rifiutata con successo. La tua richiesta abitativa è nuovamente disponibile per futuri abbinamenti.», poi reindirizza a «Proposte di abbinamento», dove PA-2027-0005 compare con stato «Rifiutata» e senza i pulsanti «Accetta proposta» e «Rifiuta proposta».

Al passo 5 la richiesta RA-2027-0004 (Milano – Città Studi, 01/02/2027 – 30/06/2027) compare con stato «Attiva».

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

## 3.5 TC_GC_1 – Consultazione stato convivenze

### 3.5.1 Test item

**UC_GC_1 – Consultazione stato convivenze** (attore: Operator). L'Operator consulta l'elenco delle convivenze, lo filtra e visualizza stato e dettagli di una convivenza selezionata. Sono esercitati il flusso principale, i flussi alternativi 3.a (filtro dell'elenco) e 3.b (modifica dei criteri dopo una ricerca senza risultati) e il flusso di errore 2.c (errore tecnico). Requisiti verificati: RF_GC_2, RNF_U_2, RNF_A_2 (validazione dei criteri, TC_GC_1.1), RNF_A_3 (solo consultazione dello storico). RNF_A_1 è affidato ai test di integrazione del livello Control (Test Plan, §5.2). Come stabilito dal Test Plan (§4.2), i filtri «Periodo di fine» e «Guest» del flusso 3.a non fanno parte della specifica di sistema: nei test case di questa suite restano vuoti e la loro verifica è affidata ai test di unità di ConvivenzaService, progettati durante l'implementazione.

Componenti coinvolte (sottosistema Gestione convivenza): ConvivenzaService, ConvivenzaRepository, entity Convivenza, UtenteRegistrato e Alloggio.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Filtro stato | Convivenza.stato (StatoConvivenza: ATTIVA, CONCLUSA) | verificaCriteri(stato, inizioDa, inizioA, fineDa, fineA, idHost, idGuest): Boolean |
| Periodo di inizio | Convivenza.dataInizio | verificaCriteri(…), filtraConvivenze(…) |
| Filtro nominativo Host o Guest | Convivenza.host, Convivenza.guest | filtraConvivenze(…) |
| Convivenze nel database | Convivenza.codice, dataInizio, dataFinePrevista, stato, host, guest, alloggio | recuperaConvivenze(), recuperaDettaglio(codice) |
| Recupero dati | — | recuperaConvivenze(), filtraConvivenze(…) |

### 3.5.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Filtro stato (Convivenza.stato) | Valore selezionato | FS1 Tutti (nessun filtro) | |
| | | FS2 ATTIVA | |
| | | FS3 CONCLUSA | |
| Periodo di inizio (Convivenza.dataInizi o) | Intervallo «dal – al» | PI1 Non impostato | |
| | | PI2 Intervallo valido | [single] |
| | | PI3 «al» precedente a «dal» | [error] |
| Filtro nominativo Host o Guest | Corrispondenza con Host o Guest | FN1 Vuoto | |
| | | FN2 Nominativo con convivenze | [single] |
| Convivenze nel database (ambiente) | Corrispondenza con i criteri | RS1 Almeno una convivenza soddisfa i criteri | |
| | | RS2 Nessuna convivenza soddisfa i criteri, poi modifica dei filtri e nuova ricerca | [single] |
| Recupero dati (ambiente) | Esito dell'accesso al database | ST1 Recupero completato | |
| | | ST2 Errore tecnico nel recupero | [error] |

### 3.5.3 Test frame

Senza vincoli: 3 × 3 × 2 × 2 × 2 = 72 frame. Con i vincoli:

- 2 frame da scelte [error]: PI3, ST2;
- 3 frame da scelte [single]: PI2, FN2, RS2;
- 3 combinazioni valide: {FS1, FS2, FS3} × PI1 × FN1 × RS1 × ST1.

Totale: **8 test frame**, da TC_GC_1.1 a TC_GC_1.8, in accordo con il §9.5.1 del Test Plan. I frame PI2, FN2 e RS2 sono costituiti dalla sola scelta [single]; i valori degli altri filtri indicati nelle schede sono valori di setup (§2.2). In particolare, per RS2 lo stato «Conclusa» e il periodo di febbraio 2027 dello scenario SC_GC_2 servono solo a ottenere l'elenco vuoto.

| Test case | Test frame | Descrizione | Esito atteso |
|---|---|---|---|
| TC_GC_1.1 | PI3 | Periodo di inizio con «al» precedente a «dal» | Errato |
| TC_GC_1.2 | ST2 | Database non disponibile | Errato |
| TC_GC_1.3 | PI2 | Inizio 01/02/2027 – 28/02/2027 | Corretto |
| TC_GC_1.4 | FN2 | Filtro Host «Marta Verdi» | Corretto |
| TC_GC_1.5 | RS2 | Stato CONCLUSA e inizio a febbraio 2027, poi stato ATTIVA e nuova ricerca (SC_GC_2, flusso 3.b) | Corretto |
| TC_GC_1.6 | FS1-PI1-FN1-RS1-ST1 | Elenco completo e dettaglio di CV-2027-0001 (SC_GC_1) | Corretto |
| TC_GC_1.7 | FS2-PI1-FN1-RS1-ST1 | Solo stato ATTIVA | Corretto |
| TC_GC_1.8 | FS3-PI1-FN1-RS1-ST1 | Solo stato CONCLUSA | Corretto |

### 3.5.4 Specifiche dei test case

| Test case ID | TC_GC_1.1 |
|---|---|
| Test frame | PI3 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, validazione dei criteri (RNF_A_2) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_1 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_1 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): FS1, FN1, ST1.

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Tutti |
| Periodo di inizio – dal | 28/02/2027 |
| Periodo di inizio – al | 01/02/2027 |
| Periodo di fine – dal / al | (vuoto) |
| Host | (vuoto) |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

**Oracolo**

verificaCriteri restituisce false: il sistema non esegue la ricerca e mostra un messaggio di errore che segnala che la data «al» del periodo di inizio non può precedere la data «dal».

La tabella continua a mostrare l'elenco non filtrato (tre convivenze) e i valori dei filtri inseriti restano compilati.

Nessuna modifica ai dati.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.2 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso di errore 2.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_2 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_2 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): FS1, PI1, FN1.

Setup: prima del passo 1 il tester arresta il container del database («docker compose stop db»). A livello di Service il mock di ConvivenzaRepository solleva un'eccezione di accesso ai dati su findAll.

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione.

| Input | Valore |
|---|---|
| Filtri | nessuno (elenco completo) |

2. Il tester riavvia il container del database.

**Oracolo**

Il sistema non riesce a recuperare l'elenco e mostra un messaggio che informa Jean Claude dell'impossibilità di consultare i dati e lo invita a riprovare (flusso 2.c).

Non viene mostrata una tabella parziale o vuota presentata come risultato valido.

Dopo il riavvio del database le convivenze sono invariate.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). Accesso al comando docker compose sull'host di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.3 |
|---|---|
| Test frame | PI2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro sul periodo di inizio |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_3 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_3 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): FS1, FN1, RS1, ST1.

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Tutti |
| Periodo di inizio – dal | 01/02/2027 |
| Periodo di inizio – al | 28/02/2027 |
| Periodo di fine – dal / al | (vuoto) |
| Host | (vuoto) |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

**Oracolo**

Il sistema mostra l'elenco filtrato con la sola convivenza CV-2027-0001 – Marta Verdi (Host) – Andrea Neri (Guest) – 01/02/2027 – 31/07/2027 – Attiva.

CV-2027-0002 (inizio 01/03/2027) e CV-2026-0001 (inizio 01/03/2026) non compaiono, perché esterne all'intervallo; i filtri restano compilati.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.4 |
|---|---|
| Test frame | FN2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro sul nominativo |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_4 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_4 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

Valori di setup per i parametri non fissati dal frame (non fanno parte del frame): FS1, PI1, RS1, ST1.

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Tutti |
| Periodo di inizio – dal | (vuoto) |
| Periodo di inizio – al | (vuoto) |
| Periodo di fine – dal / al | (vuoto) |
| Host | Marta Verdi |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

**Oracolo**

Il sistema mostra l'elenco con la sola convivenza CV-2027-0001 (Host Marta Verdi, Guest Andrea Neri, 01/02/2027 – 31/07/2027, Attiva).

Le convivenze con altri Host non compaiono; i filtri restano compilati.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). A livello di Service filtraConvivenze riceve idHost = U-HOST-03 (Marta Verdi) e idGuest nullo; a livello di sistema l'utente inserisce il nominativo «Marta Verdi». |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.5 |
|---|---|
| Test frame | RS2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.b, scenario SC_GC_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_5 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_5 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

Il frame è costituito dalla sola scelta RS2. Valori di setup usati per ottenere un elenco vuoto (non fanno parte del frame): stato «Conclusa», periodo di inizio 01/02/2027 – 28/02/2027, nominativi vuoti; database disponibile. Per la nuova ricerca lo stato viene cambiato in «Attiva».

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Conclusa |
| Periodo di inizio – dal | 01/02/2027 |
| Periodo di inizio – al | 28/02/2027 |
| Periodo di fine – dal / al | (vuoto) |
| Host | (vuoto) |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

4. Jean Claude seleziona «Attiva» nel menu «Stato», lasciando invariato il periodo di inizio, e clicca di nuovo su «Applica filtri».

| Input | Valore |
|---|---|
| Stato | Attiva |
| Periodo di inizio – dal / al | 01/02/2027 – 28/02/2027 (invariato) |

5. Jean Claude clicca su «Visualizza dettaglio» per CV-2027-0001.

**Oracolo**

Al passo 3 nessuna convivenza soddisfa i criteri: il sistema mostra la tabella vuota con il messaggio «Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.», mantenendo compilati i filtri e disponibili «Applica filtri» e «Reimposta filtri».

Al passo 4 il sistema mostra l'elenco filtrato con la sola CV-2027-0001; CV-2027-0002 non compare perché iniziata il 01/03/2027.

Al passo 5 la pagina «Dettaglio convivenza» mostra codice CV-2027-0001, Host Marta Verdi, Guest Andrea Neri, abitazione Milano, Navigli, data di inizio 01/02/2027, data di fine prevista 31/07/2027, stato «Attiva» e il pulsante «Torna all'elenco».

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.6 |
|---|---|
| Test frame | FS1-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso principale, scenario SC_GC_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_6 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_6 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

| Input | Valore |
|---|---|
| Filtri | nessuno (Stato «Tutti») |

2. Jean Claude individua la riga CV-2027-0001 e clicca su «Visualizza dettaglio».

3. Jean Claude consulta le informazioni e clicca su «Torna all'elenco».

**Oracolo**

L'elenco mostra tutte e tre le convivenze (CV-2027-0001, CV-2027-0002, CV-2026-0001) con Host, Guest, periodo e stato.

Il dettaglio mostra codice CV-2027-0001, Host Marta Verdi, Guest Andrea Neri, abitazione Milano, Navigli, data di inizio 01/02/2027, data di fine prevista 31/07/2027 e stato «Attiva».

Al passo 3 il sistema riapre «Elenco convivenze» con la tabella completa.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.7 |
|---|---|
| Test frame | FS2-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro di stato ATTIVA |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_7 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_7 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Attiva |
| Periodo di inizio – dal | (vuoto) |
| Periodo di inizio – al | (vuoto) |
| Periodo di fine – dal / al | (vuoto) |
| Host | (vuoto) |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

**Oracolo**

Il sistema mostra solo le convivenze con stato ATTIVA: CV-2027-0001 e CV-2027-0002.

CV-2026-0001 (CONCLUSA) non compare; i filtri restano compilati.

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.8 |
|---|---|
| Test frame | FS3-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro di stato CONCLUSA; RNF_A_3 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_8 (Selenium), avviato da https://localhost/ (container frontend-web), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/service/ – classi di test di ConvivenzaService, metodo TC_GC_1_8 (JUnit). |

**Pre-condizione**

L'Operator Jean Claude è autenticato con ruolo OPERATOR e si trova nella «Dashboard Operator». Il database contiene CV-2027-0001 (Marta Verdi – Andrea Neri, 01/02/2027 – 31/07/2027, ATTIVA), CV-2027-0002 (Chiara Galli – Davide Moretti, 01/03/2027 – 31/08/2027, ATTIVA) e CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026, CONCLUSA).

**Flusso di eventi**

1. Jean Claude seleziona la voce «Convivenze» dal menu di navigazione; il sistema apre la pagina «Elenco convivenze» con la tabella (Codice, Host, Guest, Periodo, Stato), il pulsante «Visualizza dettaglio» per ogni riga e il modulo dei filtri («Stato», «Periodo di inizio» dal/al, «Periodo di fine» dal/al, «Host», «Guest», pulsanti «Applica filtri» e «Reimposta filtri»).

2. Jean Claude imposta i filtri con i seguenti input:

| Input | Valore |
|---|---|
| Stato | Conclusa |
| Periodo di inizio – dal | (vuoto) |
| Periodo di inizio – al | (vuoto) |
| Periodo di fine – dal / al | (vuoto) |
| Host | (vuoto) |
| Guest | (vuoto) |

3. Jean Claude clicca sul pulsante «Applica filtri».

4. Jean Claude clicca su «Visualizza dettaglio» per CV-2026-0001.

**Oracolo**

Il sistema mostra solo la convivenza CONCLUSA CV-2026-0001 (Giulia Bianchi – Sara, 01/03/2026 – 31/08/2026).

Il dettaglio è consultabile con stato «Conclusa»: la convivenza terminata resta consultabile nello storico (RNF_A_3).

Nota: per le convivenze la copertura di RNF_A_3 è parziale, perché il test verifica solo la consultazione dello storico; la chiusura di una convivenza non rientra nei casi d'uso testati (Test Plan, §5.2).

| Ambiente | Ambiente di test comune (§2.3); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |
