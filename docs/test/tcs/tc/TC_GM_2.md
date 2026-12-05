# 3.4 TC_GM_2 – Risposta alla proposta di abbinamento

## 3.4.1 Test item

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

## 3.4.2 Specifica di Category Partition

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

## 3.4.3 Test frame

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

## 3.4.4 Specifiche dei test case

| Test case ID | TC_GM_2.1 |
|---|---|
| Test frame | RC3 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – separazione dei permessi (RNF_A_1) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_1 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_1 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. MockMvc o client HTTP con JWT del Guest estraneo. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'utente. |

| Test case ID | TC_GM_2.2 |
|---|---|
| Test frame | SP2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – proposta non più pendente |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_2 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_2 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. MockMvc o client HTTP con JWT del Guest. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.3 |
|---|---|
| Test frame | ST2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso di errore 6.d (errore tecnico) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_3 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Integrazione: src/test/java/it/unisa/ineed/persistence/DatabaseIntegrationTest.java; Control: src/test/java/it/unisa/ineed/proposte/RispostaPropostaAbbinamentoControlTest.java. |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. Accesso amministrativo al database di test per REVOKE/GRANT (sistema); repository spia di ConvivenzaRepository su PostgreSQL di test (integrazione). |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.4 |
|---|---|
| Test frame | RC2 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 7.a, risposta dell'Host |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_4 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_4 (JUnit). |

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

Al passo 2 il dettaglio mostra (RF_GM_9): l'alloggio (Via Ripa di Porta Ticinese 25, Milano – Navigli, Stanza singola in appartamento condiviso); il periodo 01/02/2027 – 30/06/2027; i dati essenziali del Guest (nominativo «Marco Rossi», ruolo «Guest»); le risposte del suo questionario delle preferenze presenti nel dataset (§2.5): «Non fumatore», «Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00», «Disponibile a condividere gli spazi comuni».

Il sistema registra l'accettazione dell'Host: esitoHost passa da IN_ATTESA ad ACCETTATA.

Poiché il Guest non ha ancora risposto, la proposta resta IN_ATTESA_RISPOSTA e non viene creata alcuna convivenza (flusso 7.a).

Il sistema mostra un messaggio che conferma l'accettazione e informa che è ancora necessaria la risposta dell'altra parte (RNF_U_2).

Stato finale: esitoGuest IN_ATTESA; RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login dell'Host. |

| Test case ID | TC_GM_2.5 |
|---|---|
| Test frame | RE3 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – annullamento del rifiuto nella finestra di conferma |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_5 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Frontend: frontend/src/__tests__/proposteAbbinamento.test.jsx (Vitest, solo interfaccia). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.6 |
|---|---|
| Test frame | RE4 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.c (ritorno senza risposta) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_6 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Frontend: frontend/src/__tests__/proposteAbbinamento.test.jsx (Vitest, solo interfaccia). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.7 |
|---|---|
| Test frame | RC1-SP1-EX1-RE1-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 7.a, risposta del Guest; consultazione del Convivente proposto (RF_GM_9) |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_7 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_7 (JUnit). |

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

Al passo 2 il dettaglio mostra (RF_GM_9): l'alloggio (Via Ripa di Porta Ticinese 25, Milano – Navigli, Stanza singola in appartamento condiviso); il periodo 01/02/2027 – 30/06/2027; i dati essenziali dell'Host (nominativo «Emanuele Russo», ruolo «Host»); le risposte del suo questionario delle preferenze presenti nel dataset (§2.5): «Non fumatore», «Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00», «Disponibile a condividere gli spazi comuni».

Il sistema registra l'accettazione del Guest: esitoGuest passa da IN_ATTESA ad ACCETTATA.

Poiché l'Host non ha ancora risposto, la proposta resta IN_ATTESA_RISPOSTA, nessuna convivenza viene creata e il sistema mostra il messaggio che conferma l'accettazione e segnala che manca la risposta dell'altra parte (flusso 7.a, RNF_U_2).

Stato finale: esitoHost IN_ATTESA; RA-2027-0001 resta ATTIVA.

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.8 |
|---|---|
| Test frame | RC1-SP1-EX1-RE2-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.b (rifiuto) con controparte in attesa; RF_GM_7 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_8 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_8 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.9 |
|---|---|
| Test frame | RC1-SP1-EX2-RE1-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso principale, scenario SC_GM_3; RF_GM_6, RNF_A_3 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_9 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_9 (JUnit). |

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

**Oracolo**

Al passo 2 il dettaglio mostra (RF_GM_9): l'alloggio (Via Giovanni Pacini 14, Milano – Città Studi, Stanza singola in appartamento condiviso); il periodo 01/02/2027 – 30/06/2027; i dati essenziali dell'Host (nominativo «Giulia Bianchi», ruolo «Host»); le risposte del suo questionario delle preferenze presenti nel dataset (§2.5), come nello scenario SC_GM_3: «Non fumatrice», «Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00», «Disponibile a condividere gli spazi comuni».

Il sistema verifica che la proposta sia pendente e che Luca non abbia già risposto, registra l'accettazione (esitoGuest ACCETTATA) e, poiché anche esitoHost è ACCETTATA (accettataDaEntrambi = true), porta la proposta allo stato ACCETTATA.

Il sistema crea la convivenza tra Giulia Bianchi e Luca con alloggio AL-2026-0001 (Via Giovanni Pacini 14, Milano), periodo 01/02/2027 – 30/06/2027 e stato ATTIVA (nuovo codice nel formato CV-AAAA-NNNN, diverso da quelli già presenti nel dataset; CV-2027-0005 nello scenario, §2.3) e segna la richiesta RA-2027-0004 come ABBINATA.

Il sistema mostra il messaggio «Proposta di abbinamento accettata con successo. Entrambi i conviventi hanno accettato la proposta e la convivenza è stata attivata.» con il riepilogo della convivenza (RNF_U_2).

Stato finale: i record di PA-2027-0005 (stato ACCETTATA) e di RA-2027-0004 (stato ABBINATA) restano registrati nel database, senza cancellazioni fisiche (RNF_A_3).

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |

| Test case ID | TC_GM_2.10 |
|---|---|
| Test frame | RC1-SP1-EX2-RE2-ST1 |
| Test item | UC_GM_2 – Risposta alla proposta di abbinamento – flusso alternativo 5.b, scenario SC_GM_4; RF_GM_7 |
| Location | Sistema: src/test/java/it/unisa/ineed/system/RispostaPropostaSystemTest.java, metodo TC_GM_2_10 (Selenium), avviato da https://localhost:8443/ (container frontend-web di compose.test.yml), pagina di partenza «Dashboard» del Convivente → «Proposte di abbinamento». Service: src/test/java/it/unisa/ineed/proposte/ – classi di test di PropostaAbbinamentoService, metodo TC_GM_2_10 (JUnit). |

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

| Ambiente | Ambiente di test comune (§2.4); driver Selenium WebDriver. A livello di Service: driver JUnit su PropostaAbbinamentoService con mock di RichiestaAbitativaService e ConvivenzaRepository. Dataset della suite TC_GM_2 (con la proposta PA-2027-0006), reinizializzato prima di ogni test case perché ogni risposta modifica le proposte condivise. |
|---|---|
| Dipendenze | Nessuna oltre al login del Guest. |
