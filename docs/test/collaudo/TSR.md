# Test Summary Report (TSR)

> **Modello da compilare a collaudo concluso**, a partire dal [TIR](TIR.md) e dalle evidenze. Redazione: LB; revisione indipendente e approvazione: PM (TP §10.1). Non dichiarare superati test saltati o non eseguiti.

## 1. Identificazione

| Voce | Valore |
|---|---|
| Identificativo | C17_TSR |
| Revisione del software collaudata | `85c535dd823d96463f7e49bdc9a1d11ec673c114` (branch `49-task-integrazione-verifica-e-validazione-del-sistema`, clone Git; `collaudo-esiti/20261204-190534/ambiente.txt`); il commit che aggiorna questo report modifica solo `docs/test/collaudo/` |
| Documenti di riferimento | RAD, SDD, ODD, TP, TCS v1.0.0; TIR |
| Ambiente | `compose.test.yml` (stack `ineed-test`) su macOS Apple Silicon, Docker 29.10.1, OpenJDK 17.0.21.1, Selenium WebDriver 4.25.0; Chrome 158.0.8127.108 (arm64), Firefox 161.0.1 (aarch64) |

## 2. Sommario

Esecuzione finale del 04/12/2026, 19:05–19:15 ora italiana (CET, UTC+1; 18:05–18:15 UTC), cartella `collaudo-esiti/20261204-190534/`, sulla revisione `85c535d`: **44 test case di sistema su 44 superati sia su Chrome sia su Firefox**, compresi i frame [error] e [single]. Lo script ha dichiarato «ESITO COMPLESSIVO: POSITIVO» dopo la verifica di completezza (report attesi, numero di test per suite, nessun fallimento, unico salto previsto, 44 test case superati per browser). La verifica, estesa in seguito ai tre test PR_P1 per nome e alle 5 misure per frame di `PR_P1.csv`, è stata rieseguita sugli stessi esiti con esito positivo: legge solo i report e non modifica né i test né l'applicazione, quindi la revisione collaudata resta `85c535d`. TC_GM_1.6 è eseguito con il server simulato del Modulo AI (procedura MA2) ed è superato su entrambi i browser; nell'esecuzione con il Modulo AI reale risulta saltato di proposito. Le misure PR_P1 di RNF_P_1 rispettano il limite di 10 s in 15 esecuzioni su 15 per browser (massimo 0,69 s su Chrome, 0,35 s su Firefox). Il JSON scambiato con il Modulo AI reale (RNF_IN_1) è verificato in TC_GM_1.10 e salvato tra le evidenze; l'efficacia delle revoche ST2 è registrata in `ST2-revoche.csv`. Le esecuzioni complete precedenti (`20261204-172832` su `a652a86`, `20261204-183632` su `a41623a`) avevano dato lo stesso esito.

Il collaudo ha individuato 3 incident, tutti chiusi (TIR): INC-01 (TC_GM_1.10, fattori di compatibilità assenti nel dettaglio Host), osservato in esecuzione e corretto in `a652a86`; INC-02 e INC-03 (messaggi di TC_GR_1.4, 1.5 e 1.7), individuati dall'analisi del codice e corretti in `8861f6a` prima dell'esecuzione. Restano da svolgere la verifica manuale delle etichette (§8), il controllo delle evidenze da parte dei responsabili di suite (§3) e l'approvazione (§9).

## 3. Varianze

- **Esecuzione automatizzata.** Tutte le suite sono state eseguite da MM con lo script `test-env/collaudo.sh`, come ammesso da TP §10.1; esiti ed evidenze di ogni suite vanno controllati dal membro assegnato prima dell'approvazione del TSR.
- **Preparazione del Modulo AI.** Prima dei test lo script invia una richiesta di prova e attende il caricamento del modello NLP. Le misure PR_P1 sono quindi fatte con il modello già caricato. La prima richiesta dopo un avvio a freddo può superare il timeout di 8 s del backend (osservato nell'esecuzione `20261204-165135`): non è un fallimento di RNF_P_1 come misurato dalla TCS, ma è un rischio di esercizio da valutare.
- **Ambiente.** Esecuzione su Mac con chip Apple: il backend di test gira in emulazione `linux/amd64` (Rosetta), perché l'immagine `eclipse-temurin:17-jre-alpine` del Dockerfile non esiste per arm64. I tempi misurati comprendono il costo dell'emulazione.
- **Browser in modalità headless**, come previsto dalla guida al collaudo.
- **Intermediario del Modulo AI.** Nelle esecuzioni con il Modulo AI reale il backend lo raggiunge tramite `ai-intermediario`, che inoltra le richieste senza modificarle e le registra per verificare RNF_IN_1. Aggiunge un inoltro sulla rete interna, compreso nei tempi PR_P1.
- **Verifica non automatizzata non ancora svolta:** etichette e testi diversi dalla TCS (README §8). Vedi TIR §4 e §8 di questo report.
- **INC-01**: la TCS non specifica quali siano i «fattori di compatibilità»; il team ha deciso di mostrare il punteggio della graduatoria e la posizione dell'Host. L'interpretazione è stata approvata dal TM Matteo Marotta (MM) il 04/12/2026.

## 4. Valutazione della completezza (TP §5.4)

| Condizione | Esito |
|---|---|
| 44 test case eseguiti almeno una volta (100% dei test frame) | Sì: 44/44 su Chrome e su Firefox (TC_GM_1.6 con procedura MA2) |
| Tutti i test case superati, compresi i frame [error] e [single] | Sì |
| Nessun incident aperto di gravità bloccante, alta o media | Sì: INC-01–INC-03 chiusi |
| Test case rieseguiti dopo l'ultima correzione (TP §7.2) | Sì: esecuzione completa `20261204-190534` sulla revisione `85c535d`, successiva all'ultima correzione e alle ultime modifiche di test e script |

## 5. Esiti dei test case di sistema

Esito: Superato / Fallito (con ID dell'incident) / Non eseguito.

| Test case | Chrome | Firefox | Incident | Note |
|---|---|---|---|---|
| TC_GR_1.1 | Superato | Superato |  |  |
| TC_GR_1.2 | Superato | Superato |  |  |
| TC_GR_1.3 | Superato | Superato |  |  |
| TC_GR_1.4 | Superato | Superato | INC-02 | Chiuso; superato dopo la correzione |
| TC_GR_1.5 | Superato | Superato | INC-02 | Chiuso; superato dopo la correzione |
| TC_GR_1.6 | Superato | Superato |  |  |
| TC_GR_1.7 | Superato | Superato | INC-03 | Chiuso; superato dopo la correzione |
| TC_GR_1.8 | Superato | Superato |  |  |
| TC_GA_1.1 | Superato | Superato |  |  |
| TC_GA_1.2 | Superato | Superato |  |  |
| TC_GA_1.3 | Superato | Superato |  |  |
| TC_GA_1.4 | Superato | Superato |  |  |
| TC_GA_1.5 | Superato | Superato |  |  |
| TC_GA_1.6 | Superato | Superato |  |  |
| TC_GA_1.7 | Superato | Superato |  |  |
| TC_GM_1.1 | Superato | Superato |  |  |
| TC_GM_1.2 | Superato | Superato |  |  |
| TC_GM_1.3 | Superato | Superato |  |  |
| TC_GM_1.4 | Superato | Superato |  |  |
| TC_GM_1.5 | Superato | Superato |  |  |
| TC_GM_1.6 | Superato | Superato |  | Eseguito con il server simulato (MA2); saltato di proposito con il Modulo AI reale |
| TC_GM_1.7 | Superato | Superato |  |  |
| TC_GM_1.8 | Superato | Superato |  |  |
| TC_GM_1.9 | Superato | Superato |  |  |
| TC_GM_1.10 | Superato | Superato | INC-01 | Chiuso; superato dopo la correzione |
| TC_GM_1.11 | Superato | Superato |  |  |
| TC_GM_2.1 | Superato | Superato |  |  |
| TC_GM_2.2 | Superato | Superato |  |  |
| TC_GM_2.3 | Superato | Superato |  |  |
| TC_GM_2.4 | Superato | Superato |  |  |
| TC_GM_2.5 | Superato | Superato |  |  |
| TC_GM_2.6 | Superato | Superato |  |  |
| TC_GM_2.7 | Superato | Superato |  |  |
| TC_GM_2.8 | Superato | Superato |  |  |
| TC_GM_2.9 | Superato | Superato |  |  |
| TC_GM_2.10 | Superato | Superato |  |  |
| TC_GC_1.1 | Superato | Superato |  |  |
| TC_GC_1.2 | Superato | Superato |  | Database arrestato: «Impossibile caricare le convivenze. Riprova più tardi.» senza tabella |
| TC_GC_1.3 | Superato | Superato |  |  |
| TC_GC_1.4 | Superato | Superato |  |  |
| TC_GC_1.5 | Superato | Superato |  |  |
| TC_GC_1.6 | Superato | Superato |  |  |
| TC_GC_1.7 | Superato | Superato |  |  |
| TC_GC_1.8 | Superato | Superato |  |  |

## 6. Requisiti non funzionali (TP §5.2)

| Requisito | Criterio | Esito | Evidenza |
|---|---|---|---|
| RNF_A_1 Separazione dei permessi | TC_GM_2.1 e test del livello Control | Superato | TC_GM_2.1 su Chrome e Firefox; test del livello Control nella CI |
| RNF_A_2 Validazione degli input | Frame [error] di TC_GR_1, TC_GA_1, TC_GC_1 | Superato | Report `20261204-190534` |
| RNF_U_1 Rapidità di inserimento | TC_GR_1.8 in al più 7 passaggi | Superato | TC_GR_1.8 |
| RNF_U_2 Chiarezza dei riscontri | TC_GR_1.8, TC_GA_1.7, TC_GM_1.10, TC_GM_2.7–2.9 | Superato | Report e screenshot `20261204-190534` |
| RNF_A_3 Conservazione dello storico | TC_GM_2.8, TC_GM_2.9, TC_GC_1.8 (copertura parziale per le convivenze) | Superato (copertura parziale come da TP) | Verifica dello stato finale del database nei test |
| RNF_P_1 Tempo di calcolo | PR_P1: graduatoria entro 10 s in 5 esecuzioni su 5 per TC_GM_1.9, 1.10, 1.11 | Superato: 30/30 entro 10 s (Chrome 0,20–0,69 s; Firefox 0,12–0,35 s), con modello già caricato (§3) | `PR_P1.csv` in `evidenze/chrome` e `evidenze/firefox` |
| RNF_IN_1 Formato di scambio dati | Frame validi e MA2 di TC_GM_1 (fase 6) | Superato: JSON di richiesta e risposta verificato in TC_GM_1.10; risposta non conforme rifiutata in TC_GM_1.6 (MA2) | `TC_GM_1.10-scambi-modulo-ai-<browser>.json`, `report-*-ma2` |
| RNF_I_1 Browser | Esecuzione su Chrome e Firefox | Superato | `report-chrome-*`, `report-firefox-*` |
| RNF_S_2 Qualità del codice | CI ordinaria positiva e Quality Gate SonarQube Cloud superato sulla revisione finale | Superato su `85c535d`: CI positiva; Quality Gate passed (97,2% di copertura e 0,0% di duplicazione sul codice nuovo, 1 nuova segnalazione, 0 security hotspot) | CI 47393400820; SonarQube Cloud 47393690754 (PR #78) |

## 7. Integrazione, regressione, CI e qualità

| Voce | Esito | Evidenza |
|---|---|---|
| Fasi 1–6 di integrazione (TP §6.3): test di unità, integrazione con PostgreSQL e livello Control | Superate: backend 322, frontend 71, AI service 15 test, nessun fallimento | Run CI 47393400820 |
| Regressione dopo le correzioni (TP §7.2) | Superata: riesecuzione completa di tutte le suite su entrambi i browser | `collaudo-esiti/20261204-172832/`, `collaudo-esiti/20261204-183632/`, `collaudo-esiti/20261204-190534/` |
| CI ordinaria sulla revisione collaudata | Superata su `85c535d` | Run 47393400820 |
| Coverage effettiva (JaCoCo, LCOV, Coverage XML) | Report prodotti dalla CI; 97,2% sul codice nuovo secondo SonarQube Cloud | Artifact `reports-backend`, `reports-frontend`, `reports-ai-service` della run 47393400820 |
| Quality Gate SonarQube Cloud | Passed su `85c535d` | Run 47393690754, analisi della PR #78 |

## 8. Incident di gravità bassa ancora aperti

| ID | Descrizione | Pianificazione |
|---|---|---|
| — | Nessun incident aperto. Da verificare a mano (README §8) ed eventualmente registrare come incident di gravità bassa: etichette diverse dalla TCS §2.3 (date di permanenza e disponibilità, «Torna alle proposte», «Elenco convivenze», «Dashboard …»), testo di conferma del rifiuto in TC_GM_2.5/2.10, contatore delle proposte nella home del Guest (TC_GM_2.9) | Verifica manuale prima dell'approvazione del TSR |

## 9. Approvazione

| Ruolo | Nome | Data | Esito |
|---|---|---|---|
| Redazione (TP §10.1) | Luigi Barberio | | |
| Approvazione PM | Choaib Goumri | | |
| Approvazione PM | Salvatore Di Martino | | |
