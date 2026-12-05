# Manuale d'Uso — I-Need (Team C17)

## 1. Introduzione e ruoli del sistema

**I-Need** è la piattaforma web per la coabitazione solidale che mette in relazione persone che offrono una stanza o un alloggio e persone che cercano una sistemazione, con il supporto di un servizio di matching semantico e la supervisione di un operatore.

Il perimetro dell'**MVP (versione `1.0.0`)** copre i cinque casi d'uso principali e l'accesso tramite account preconfigurati:

| Ruolo | Descrizione | Casi d'uso abilitati |
|---|---|---|
| **Guest** | Cerca una sistemazione abitativa in coabitazione | `UC_GR_1` (Inserimento richiesta abitativa), `UC_GM_2` (Gestione proposta di abbinamento) |
| **Host** | Mette a disposizione un proprio alloggio | `UC_GA_1` (Inserimento abitazione), `UC_GM_2` (Gestione proposta di abbinamento) |
| **Operator** | Supervisiona abbinamenti e convivenze | `UC_GM_1` (Avvio proposta di abbinamento), `UC_GC_1` (Consultazione convivenze) |

---

## 2. Accesso al sistema e account dimostrativi preconfigurati

### 2.1 Login e gestione della sessione (`RF_GU_3`, `RF_GU_4`)

1. Aprire il browser all'indirizzo `https://localhost/` (accettando l'eventuale avviso sul certificato self-signed in ambiente locale; per la procedura di avvio vedi il [Manuale di Installazione](ManualeInstallazione.md)).
2. Nella schermata **I-Need — Accesso**, inserire **Email** e **Password** e premere **Accedi**.
3. Dopo la verifica delle credenziali, il sistema reindirizza alla home del ruolo autenticato (`Home Guest`, `Home Host` oppure `Home Operator`).
   - Il token JWT di sessione è conservato in `sessionStorage` (dura 8 ore o fino alla chiusura della scheda).
   - Tentare di aprire manualmente l'URL di un altro ruolo mostra la schermata «Accesso non consentito» (`RNF_A_1`).
4. Per uscire, premere il pulsante **Esci** in fondo alla barra laterale: il token viene revocato lato server e la sessione viene riportata alla schermata di login.

### 2.2 Account del dataset dimostrativo

Dopo il caricamento del dataset dimostrativo (`backend/scripts/carica-dataset.sh demo`), sono disponibili **11 account preconfigurati** con questionario già compilato e password unica **`Demo.Ineed2027`** (tutti i dati e gli indirizzi `.example` sono fittizi):

| Ruolo | Nominativo | Email | Situazione iniziale nel dataset | Caso d'uso consigliato |
|---|---|---|---|---|
| **Operator** | Francesca Leone | `francesca.leone@demo.ineed.example` | Supervisiona richieste e convivenze | `UC_GM_1`, `UC_GC_1` |
| **Guest** | Irene Sala | `irene.sala@demo.ineed.example` | Nessuna richiesta, proposta o convivenza | `UC_GR_1` |
| **Guest** | Matteo Colombo | `matteo.colombo@demo.ineed.example` | Richiesta attiva `RA-2027-0101` (Milano – Navigli) | `UC_GM_1` |
| **Guest** | Federica Bruno | `federica.bruno@demo.ineed.example` | Proposta `PA-2027-0101` in attesa di risposta | `UC_GM_2` |
| **Guest** | Simone Gallo | `simone.gallo@demo.ineed.example` | Convivenza attiva `CV-2027-0101` con Franco Greco | `UC_GC_1` |
| **Guest** | Alessia Fontana | `alessia.fontana@demo.ineed.example` | Richiesta attiva `RA-2027-0104` (Isola, nessun Host libero) e `CV-2026-0101` conclusa | `UC_GM_1`, `UC_GC_1` |
| **Host** | Silvia Rinaldi | `silvia.rinaldi@demo.ineed.example` | Nessun alloggio registrato | `UC_GA_1` |
| **Host** | Anna Ferraro | `anna.ferraro@demo.ineed.example` | Alloggio `AL-2027-0101` (Milano – Navigli), libera | `UC_GM_1` |
| **Host** | Giorgio Testa | `giorgio.testa@demo.ineed.example` | Alloggio `AL-2027-0102` (Milano – Navigli), libera | `UC_GM_1` |
| **Host** | Laura Marino | `laura.marino@demo.ineed.example` | Proposta `PA-2027-0101` in attesa con Federica Bruno; `CV-2026-0101` conclusa | `UC_GM_2`, `UC_GC_1` |
| **Host** | Franco Greco | `franco.greco@demo.ineed.example` | Convivenza attiva `CV-2027-0101` con Simone Gallo (`AL-2027-0104`, Isola) | `UC_GC_1` |

> **Nota:** gli account `@test.ineed.example` (password `Test.Ineed2027`, documentati in [backend/DATASET.md](../../backend/DATASET.md)) appartengono al database separato di collaudo `ineed_test` e non vanno usati nell'ambiente dimostrativo.

---

## 3. Navigazione e struttura dell'interfaccia

Ogni area utente presenta una barra laterale (o menu mobile compatto) con l'indicazione di ruolo, nominativo, **Esci** e le sezioni operative previste dai mockup ([frontend/INTERFACCIA.md](../../frontend/INTERFACCIA.md)):

| Ruolo | Schermata iniziale | Voci di menu e card | Percorsi |
|---|---|---|---|
| **Guest** | `Home Guest` (`/guest`) | `Home`, `Le mie richieste`, `Proposte di abbinamento` | `/guest`, `/guest/richieste`, `/guest/proposte` |
| **Host** | `Home Host` (`/host`) | `Home`, `La mia abitazione`, `Proposte di abbinamento` | `/host`, `/host/abitazione`, `/host/proposte` |
| **Operator** | `Home Operator` (`/operator`) | `Home`, `Richieste abitative`, `Convivenze` | `/operator`, `/operator/richieste`, `/operator/convivenze` |

---

## 4. Guida operativa ai cinque casi d'uso

### 4.1 `UC_GR_1` — Inserimento richiesta abitativa (Guest)

**Obiettivo:** consentire al Guest di inserire una nuova richiesta abitativa specificando area geografica e periodo di permanenza.

**Percorso dimostrativo (`irene.sala@demo.ineed.example`):**

1. Accedere come **Irene Sala** (Guest).
2. Aprire **Le mie richieste** dal menu o dalla card della `Home Guest`: viene mostrata la pagina **Le mie richieste abitative** (inizialmente con il messaggio *«Non hai ancora inserito richieste abitative.»*) e il pulsante **Nuova richiesta** abilitato.
3. Premere **Nuova richiesta** per aprire **Crea richiesta abitativa**.
4. Compilare il modulo:
   - **Città** (es. `Milano`) e **Zona o quartiere** (es. `Navigli`, abilitata dopo la scelta della città);
   - **Data di inizio permanenza** (es. `01/03/2027`) e **Data di fine permanenza** (es. `31/07/2027`).
5. Premere **Conferma richiesta** (oppure **Annulla** per tornare all'elenco senza salvare).
6. Il sistema torna a **Le mie richieste abitative**, mostra il messaggio di conferma con codice assegnato (es. `RA-…`) e stato `Attiva`, e disabilita il pulsante **Nuova richiesta**.

**Regole e vincoli applicati:**
- La **Data di fine permanenza** deve essere strettamente successiva alla **Data di inizio permanenza**.
- Un Guest può avere al più una richiesta abitativa attiva alla volta e non può inserire una nuova richiesta se ha già una proposta `In attesa delle risposte` o una convivenza `Attiva`: in questi casi **Nuova richiesta** è disabilitato e la pagina mostra la motivazione nell'area messaggi.

---

### 4.2 `UC_GA_1` — Inserimento abitazione (Host)

**Obiettivo:** consentire all'Host di registrare il proprio alloggio e il periodo di disponibilità.

**Percorso dimostrativo (`silvia.rinaldi@demo.ineed.example`):**

1. Accedere come **Silvia Rinaldi** (Host).
2. Aprire **La mia abitazione**: in assenza di un alloggio compare il messaggio *«Non hai ancora inserito un’abitazione»* con il pulsante **Inserisci abitazione**.
3. Premere **Inserisci abitazione** per aprire il modulo.
4. Compilare tutti i campi obbligatori:
   - **Città** (es. `Milano`) e **Zona o quartiere** (es. `Isola` o `Città Studi`);
   - **Indirizzo** (es. `Via Borsieri 20`);
   - **Tipologia di alloggio** (`Stanza singola in appartamento condiviso`, `Stanza doppia in appartamento condiviso` oppure `Appartamento intero`);
   - **Data di inizio disponibilità** e **Data di fine disponibilità**.
5. Premere **Conferma inserimento** (oppure **Annulla**).
6. Il sistema torna a **La mia abitazione**, mostra la conferma di inserimento e visualizza la scheda dell'alloggio con stato `Stato: Disponibile`.

**Regole e vincoli applicati:**
- Nell'MVP ciascun Host può registrare **un solo alloggio**; se ne esiste già uno, l'area **La mia abitazione** mostra direttamente la scheda riepilogativa.
- La **Data di fine disponibilità** deve essere strettamente successiva alla **Data di inizio disponibilità**.

---

### 4.3 `UC_GM_1` — Avvio proposta di abbinamento (Operator)

**Obiettivo:** consentire all'Operator di calcolare la graduatoria di compatibilità degli Host idonei per una richiesta attiva e di inviare una proposta di abbinamento.

**Percorso dimostrativo (`francesca.leone@demo.ineed.example`):**

1. Accedere come **Francesca Leone** (Operator) e aprire **Richieste abitative** (**Richieste abitative attive**).
2. Individuare la richiesta `RA-2027-0101` (Guest: **Matteo Colombo**, `Milano, Navigli`) e premere **Cerca Host idonei**.
3. Il backend applica i filtri di idoneità (stessa area geografica, periodo di disponibilità dell'alloggio che copre il periodo di permanenza della richiesta, assenza di proposte in attesa o convivenze attive per l'Host) ed invia al **Modulo AI** le risposte chiuse e libere dei questionari per il calcolo del punteggio.
4. Nella pagina **Graduatoria Host idonei**, gli Host candidati compaiono ordinati per punteggio decrescente (in `[0.00, 1.00]` con barra di compatibilità; es. **Anna Ferraro** `AL-2027-0101` e **Giorgio Testa** `AL-2027-0102`):
   - Per esaminare un candidato prima dell'invio, premere **Visualizza dettaglio**: la schermata **Dettaglio Host** mostra profilo, dati dell'alloggio, riquadro **Compatibilità con la richiesta** (punteggio e posizione in graduatoria) e **Preferenze dell’Host** (risposte chiuse del questionario), oltre ai pulsanti **Torna alla graduatoria**, **Torna alle richieste** e **Invia proposta di abbinamento**.
   - È possibile inviare la proposta sia dalla graduatoria sia da **Dettaglio Host** premendo **Invia proposta di abbinamento**.
5. Alla conferma appare il messaggio *«Proposta PA-… inviata con successo. È in attesa delle risposte.»* e la nuova proposta è visibile agli interessati.

> **Caso senza Host idonei:** selezionando `RA-2027-0104` (**Alessia Fontana**, `Milano, Isola`), l'unico alloggio della zona (`AL-2027-0104`) è già impegnato dalla convivenza attiva `CV-2027-0101`; la graduatoria mostra correttamente l'avviso informativo *«Non sono stati trovati Host idonei per questa richiesta.»*.

---

### 4.4 `UC_GM_2` — Gestione proposta di abbinamento (Host e Guest)

**Obiettivo:** consentire all'Host e al Guest destinatari di consultare il dettaglio di una proposta ricevuta e rispondere con accettazione o rifiuto.

**Percorso dimostrativo (`laura.marino@demo.ineed.example` e `federica.bruno@demo.ineed.example` sulla proposta `PA-2027-0101`):**

1. Accedere come **Laura Marino** (Host) oppure **Federica Bruno** (Guest) e aprire **Proposte di abbinamento**.
2. Nella riga della proposta `PA-2027-0101` (stato `In attesa delle risposte`), premere **Visualizza dettaglio**.
3. La schermata **Dettaglio proposta di abbinamento** mostra:
   - **Informazioni sulla proposta** (`Codice proposta`, `Richiesta abitativa`, `Stato`, `Risposta Host`, `Risposta Guest`, `Periodo di permanenza`);
   - **Informazioni sull’Host / sul Guest** con le preferenze a risposta chiusa della controparte;
   - **Dettagli dell’alloggio**;
   - i pulsanti **Torna all’elenco**, **Rifiuta proposta** e **Accetta proposta** (visibili solo finché la proposta è in attesa e l'utente non ha ancora risposto).
4. **Accettazione (doppia conferma):**
   - Quando risponde positivamente la **prima** parte (es. Laura Marino), il sistema registra la sua risposta (`Accettata`) e informa che è ancora necessaria la risposta dell'altra parte.
   - Quando accetta anche la **seconda** parte (es. Federica Bruno), la proposta passa a `Accettata`, la richiesta passa a `ABBINATA` e il sistema genera e mostra automaticamente la nuova **Convivenza attivata** con stato `ATTIVA` (visibile anche nell'elenco Operator in `UC_GC_1`).
5. **Rifiuto (unilaterale, con conferma):**
   - Premendo **Rifiuta proposta** si apre la finestra di dialogo **Conferma rifiuto proposta** con richiesta di conferma esplicita (**Conferma** / **Annulla**, chiudibile anche con `Esc`).
   - Confermando, l'intera proposta passa immediatamente allo stato `Rifiutata`, la richiesta torna disponibile per futuri abbinamenti e l'utente viene riportato all'elenco delle proposte con il messaggio di conferma.

---

### 4.5 `UC_GC_1` — Consultazione convivenze (Operator)

**Obiettivo:** consentire all'Operator di monitorare le convivenze attive o concluse e di consultarne i dettagli.

**Percorso dimostrativo (`francesca.leone@demo.ineed.example`):**

1. Accedere come **Francesca Leone** (Operator) e aprire **Convivenze**.
2. La pagina mostra il pannello **Filtra convivenze** e la tabella con le convivenze presenti (`CV-2027-0101` `Attiva` tra Franco Greco e Simone Gallo; `CV-2026-0101` `Conclusa` tra Laura Marino e Alessia Fontana).
3. È possibile combinare uno o più filtri:
   - **Stato** (`Tutti`, `Attiva`, `Conclusa`);
   - **Host** (ricerca per nome o cognome);
   - **Guest** (ricerca per nome o cognome);
   - **Periodo di inizio – dal / al**;
   - **Periodo di fine – dal / al**.
4. Premere **Applica filtri** per aggiornare la tabella (se nessuna convivenza soddisfa i criteri appare un messaggio informativo), oppure **Reimposta filtri** per azzerare i campi e ricaricare l'elenco completo.
5. Premere **Visualizza dettaglio** su una riga per aprire **Dettaglio convivenza** con i dati della convivenza (Host, Guest, date, stato) e la scheda **Abitazione** associata; premere **Torna all’elenco** per rientrare.

---

## 5. Messaggi di sistema e gestione degli errori

In tutte le viste l'esito delle operazioni e gli errori di validazione o tecnici sono mostrati nell'area messaggi dedicata (`RNF_U_2`):
- **Validazione input:** campi obbligatori mancanti o intervalli di date non coerenti (`dataFine <= dataInizio`) sono bloccati prima del salvataggio, lasciando invariato il database e preservando i valori inseriti nel modulo.
- **Errori autorizzativi:** richieste con token mancante/scaduto/revocato ricevono `401` con ritorno al login; accessi a risorse non consentite ricevono `403`.
- **Errori di integrazione (`ai-service` / `db`):** eventuali indisponibilità temporanee del Modulo AI (es. prima richiesta a freddo oltre `8 s` prima del warm-up) o del database mostrano un messaggio di errore esplicito senza alterare i dati esistenti.

---

## 6. Limitazioni note dell'MVP

Coerentemente con il perimetro autorizzato dell'MVP (i cinque casi d'uso `UC_GR_1`, `UC_GA_1`, `UC_GM_1`, `UC_GM_2`, `UC_GC_1` e l'accesso tramite account preconfigurati):

- **Funzionalità escluse dall'MVP (previste per evoluzioni future):** registrazione autonoma di nuovi utenti, recupero credenziali, modifica profilo, compilazione/modifica interattiva del questionario delle preferenze (i questionari sono precaricati nei dataset), modifica o cancellazione di richieste abitative e alloggi già inseriti, annullamento di una proposta da parte dell'Operator, chiusura manuale delle convivenze, inserimento feedback, notifiche asincrone e pannello di amministrazione.
- **Avvio a freddo del Modulo AI:** al primissimo avvio dello stack con cache vuota conviene eseguire il comando di warm-up documentato nel [Manuale di Installazione §5.2](ManualeInstallazione.md#52-primo-download-warm-up-e-verifica-cache-del-modulo-ai-hf_model_cache) prima di utilizzare *Cerca Host idonei*.
- **Scostamento estetico minore accettato (`INC-05`):** il titolo `<h1>` della pagina di consultazione convivenze è `Convivenze` (coerente con la voce di menu del RAD `UI_OPERATOR.md`) invece di `Elenco convivenze` (mantenuto in `aria-label="Elenco convivenze"`).

---

## 7. Evidenze di verifica e validazione

Il sistema consegnato è stato sottoposto a verifica automatica in CI (backend JUnit/Integration, frontend Vitest e modulo AI pytest) e a collaudo di sistema end-to-end su stack completo `compose.test.yml` con Modulo AI reale (`44/44` test case della TCS superati sia su Google Chrome sia su Mozilla Firefox, `15/15` misure `PR_P1` entro il vincolo `≤ 10 s`, verifica scambio JSON `RNF_IN_1` e revoche DB `ST2`).

Per i dettagli completi delle evidenze e dei criteri di accettazione:
- [Criteri di Pass/Fail (TP §5)](../test/tp/CriteriPassFail.md)
- [Procedura ed esiti del collaudo](../test/collaudo/README.md)
- [Test Incident Report (TIR)](../test/collaudo/TIR.md)
- [Test Summary Report (TSR)](../test/collaudo/TSR.md)
- [Manuale di Installazione](ManualeInstallazione.md)
