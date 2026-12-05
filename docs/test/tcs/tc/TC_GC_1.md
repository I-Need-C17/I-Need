# 3.5 TC_GC_1 – Consultazione stato convivenze

## 3.5.1 Test item

**UC_GC_1 – Consultazione stato convivenze** (attore: Operator). L'Operator consulta l'elenco delle convivenze, lo filtra e visualizza stato e dettagli di una convivenza selezionata. Sono esercitati il flusso principale, i flussi alternativi 3.a (filtro dell'elenco) e 3.b (modifica dei criteri dopo una ricerca senza risultati) e il flusso di errore 2.c (errore tecnico). Requisiti verificati: RF_GC_2, RNF_U_2, RNF_A_2 (validazione dei criteri, TC_GC_1.1), RNF_A_3 (solo consultazione dello storico). RNF_A_1 è affidato ai test di integrazione del livello Control (Test Plan, §5.2). Come stabilito dal Test Plan (§4.2), i filtri «Periodo di fine» e «Guest» del flusso 3.a non fanno parte della specifica di sistema: nei test case di questa suite restano vuoti e la loro verifica è affidata ai test di unità di ConvivenzaService, progettati durante l'implementazione.

Componenti coinvolte (sottosistema Gestione convivenza): ConvivenzaService, ConvivenzaRepository, entity Convivenza, UtenteRegistrato e Alloggio.

| Parametro / oggetto d'ambiente | Attributi (ODD) | Metodi del Service (ODD) |
|---|---|---|
| Filtro stato | Convivenza.stato (StatoConvivenza: ATTIVA, CONCLUSA) | verificaCriteri(stato, inizioDa, inizioA, fineDa, fineA, nominativoHost, nominativoGuest): Boolean |
| Periodo di inizio | Convivenza.dataInizio | verificaCriteri(…), filtraConvivenze(…) |
| Filtro nominativo Host o Guest | Convivenza.host, Convivenza.guest | filtraConvivenze(…) |
| Convivenze nel database | Convivenza.codice, dataInizio, dataFinePrevista, stato, host, guest, alloggio | recuperaConvivenze(), recuperaDettaglio(codice) |
| Recupero dati | — | recuperaConvivenze(), filtraConvivenze(…) |

## 3.5.2 Specifica di Category Partition

| Parametro / oggetto d'ambiente | Categoria | Scelte | Vincoli |
|---|---|---|---|
| Filtro stato (Convivenza.stato) | Valore selezionato | FS1 Tutti (nessun filtro) | |
| | | FS2 ATTIVA | |
| | | FS3 CONCLUSA | |
| Periodo di inizio (Convivenza.dataInizio) | Intervallo «dal – al» | PI1 Non impostato | |
| | | PI2 Intervallo valido | [single] |
| | | PI3 «al» precedente a «dal» | [error] |
| Filtro nominativo Host o Guest | Corrispondenza con Host o Guest | FN1 Vuoto | |
| | | FN2 Nominativo con convivenze | [single] |
| Convivenze nel database (ambiente) | Corrispondenza con i criteri | RS1 Almeno una convivenza soddisfa i criteri | |
| | | RS2 Nessuna convivenza soddisfa i criteri, poi modifica dei filtri e nuova ricerca | [single] |
| Recupero dati (ambiente) | Esito dell'accesso al database | ST1 Recupero completato | |
| | | ST2 Errore tecnico nel recupero | [error] |

## 3.5.3 Test frame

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

## 3.5.4 Specifiche dei test case

| Test case ID | TC_GC_1.1 |
|---|---|
| Test frame | PI3 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, validazione dei criteri (RNF_A_2) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_1 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_1 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.2 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso di errore 2.c (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_2 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_2 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). Accesso al comando docker compose sull'host di test. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.3 |
|---|---|
| Test frame | PI2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro sul periodo di inizio |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_3 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_3 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.4 |
|---|---|
| Test frame | FN2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro sul nominativo |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_4 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_4 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). A livello di Service filtraConvivenze riceve nominativoHost = «Marta Verdi» e nominativoGuest nullo, lo stesso valore che l'utente inserisce nel campo «Host» a livello di sistema. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.5 |
|---|---|
| Test frame | RS2 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.b, scenario SC_GC_2 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_5 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_5 (JUnit). |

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

Al passo 5 la pagina «Dettaglio convivenza» mostra codice CV-2027-0001, Host Marta Verdi, Guest Andrea Neri, abitazione Via Vigevano 8, Milano – Navigli, Stanza singola, data di inizio 01/02/2027, data di fine prevista 31/07/2027, stato «Attiva» e il pulsante «Torna all'elenco».

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.6 |
|---|---|
| Test frame | FS1-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso principale, scenario SC_GC_1 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_6 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_6 (JUnit). |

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

Il dettaglio mostra codice CV-2027-0001, Host Marta Verdi, Guest Andrea Neri, abitazione Via Vigevano 8, Milano – Navigli, Stanza singola, data di inizio 01/02/2027, data di fine prevista 31/07/2027 e stato «Attiva».

Al passo 3 il sistema riapre «Elenco convivenze» con la tabella completa.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.7 |
|---|---|
| Test frame | FS2-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro di stato ATTIVA |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_7 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_7 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |

| Test case ID | TC_GC_1.8 |
|---|---|
| Test frame | FS3-PI1-FN1-RS1-ST1 |
| Test item | UC_GC_1 – Consultazione stato convivenze – flusso alternativo 3.a, filtro di stato CONCLUSA; RNF_A_3 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/ConsultazioneConvivenzeSystemTest.java, metodo TC_GC_1_8 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard Operator» → «Convivenze». Service: src/test/java/it/unisa/ineed/convivenza/ – classi di test di ConvivenzaService, metodo TC_GC_1_8 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su ConvivenzaService con mock di ConvivenzaRepository. Dataset della suite TC_GC_1 (convivenze CV-2027-0001, CV-2027-0002 ATTIVA e CV-2026-0001 CONCLUSA). |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Operator. |
