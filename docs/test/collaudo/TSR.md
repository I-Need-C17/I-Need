# Test Summary Report (TSR)

> Report di collaudo redatto da LB sulla base del [TIR](TIR.md) e delle evidenze. Approvazione dei PM secondo il TP §10.1, registrata al §9.

## 1. Identificazione

| Voce | Valore |
|---|---|
| Identificativo | C17_TSR |
| Revisione del software collaudata | `8282e4634e3e25c004ed80a28d4e198c4774f713` (branch `docs/fase2-audit-coerenza-tsr`, PR `#91`; `collaudo-esiti/20261205-185220/ambiente.txt`); il commit che aggiorna questo report modifica solo `docs/test/collaudo/` |
| Documenti di riferimento | RAD, SDD, ODD, TP, TCS v1.0.0; TIR |
| Ambiente | `compose.test.yml` (stack `ineed-test`) su Windows 11 (`amd64`), Docker `29.5.3`, OpenJDK Temurin `17.0.21.1`, Selenium WebDriver `4.25.0`; Chrome `158.0.8127.89` (`win64`), Firefox `161.0.1` (`win64`, gestito da Selenium Manager) |

## 2. Sommario

Esecuzione finale di regressione del 05/12/2026, 18:52–19:03 ora italiana (CET, UTC+1; 17:52–18:03 UTC), cartella `collaudo-esiti/20261205-185220/`, sulla revisione `8282e46` (a valle delle modifiche di qualità, UI e allineamento delle PR `#81`, `#83`, `#85`, `#86`, `#90`, `#88` e del fix `#91`): **44 test case di sistema su 44 superati sia su Chrome sia su Firefox**, compresi i frame [error] e [single]. Lo script `test-env/collaudo.sh` ha dichiarato «ESITO COMPLESSIVO: POSITIVO» dopo la verifica automatica `verifica_esiti.py` (report attesi, numero di test per suite, nessun fallimento, unico salto previsto, 44 test case superati per browser, 3 test `PR_P1` e 5 misure per frame in `PR_P1.csv`). `TC_GM_1.6` è eseguito con il server simulato del Modulo AI (procedura MA2) ed è superato su entrambi i browser; nell'esecuzione con il Modulo AI reale risulta saltato di proposito. Le misure `PR_P1` di `RNF_P_1` rispettano il limite di 10 s in 15 esecuzioni su 15 per browser (0,18–0,39 s su Chrome; 0,13–0,34 s su Firefox). Il JSON scambiato con il Modulo AI reale (`RNF_IN_1`) è verificato in `TC_GM_1.10` e salvato tra le evidenze; l'efficacia delle revoche `ST2` è registrata in `ST2-revoche.csv`. Le esecuzioni complete precedenti su `85c535d` (`20261204-190534`) avevano dato il medesimo esito positivo.

Il collaudo ha individuato complessivamente 5 incident (`INC-01`–`INC-05`, TIR): 4 di gravità bloccante/alta/media/bassa risolti e chiusi (`INC-01`–`INC-03` nel collaudo iniziale del 04/12; `INC-04` su `TC_GR_1.1`/`TC_GR_1.2` rilevato il 05/12 su `099f718`, corretto in `aaaa0dc` `#91` e verificato superato in `20261205-185220`) e 1 solo incident residuo di gravità bassa accettato (`INC-05`, titolo `Convivenze` vs `Elenco convivenze`, ammesso da TP §5.4). La verifica manuale §8 ha inoltre confermato che «Home Guest/Host/Operator», «Torna all’elenco» e l'assenza del contatore in Home Guest non costituiscono incident perché conformi ai mockup RAD (`UI_GUEST`/`UI_HOST`/`UI_OPERATOR`). L’approvazione dei due PM è registrata al §9. Il controllo delle evidenze da parte dei PM/TM resta da completare.

## 3. Varianze

- **Esecuzione automatizzata.** Le suite iniziali del 04/12 sono state eseguite da MM su macOS; la regressione finale `20261205-185220` su `8282e46` è stata eseguita da LB su Windows 11 con `test-env/collaudo.sh` (Selenium Manager `4.25.0` per Chrome `158.0.8127.89` e Firefox `161.0.1`). Gli esiti e le evidenze del collaudo restano disponibili ai membri del team e ai PM.
- **Preparazione del Modulo AI.** Prima dei test lo script invia una richiesta di prova e attende il caricamento del modello NLP. Le misure `PR_P1` sono quindi fatte con il modello già caricato. La prima richiesta dopo un avvio a freddo può superare il timeout di 8 s del backend (osservato nell'esecuzione `20261204-165135`): non è un fallimento di `RNF_P_1` come misurato dalla TCS, ma è un rischio di esercizio documentato anche nel Manuale di Installazione.
- **Browser in modalità headless**, come previsto dalla guida al collaudo.
- **Intermediario del Modulo AI.** Nelle esecuzioni con il Modulo AI reale il backend lo raggiunge tramite `ai-intermediario`, che inoltra le richieste senza modificarle e le registra per verificare `RNF_IN_1`. Aggiunge un inoltro sulla rete interna, compreso nei tempi `PR_P1`.
- **Verifica delle etichette §8.** Svolta il 05/12/2026: le discrepanze risolubili senza divergere dal RAD sono state chiuse nelle PR `#83` e `#88`; «Home», «Torna all’elenco» e l'assenza contatore risultano conformi ai mockup RAD, mentre la sola micro-differenza residua `Convivenze` / `Elenco convivenze` è registrata come `INC-05` di gravità bassa accettata (§8).
- **INC-01**: la TCS non specifica quali siano i «fattori di compatibilità»; il team ha deciso di mostrare il punteggio della graduatoria e la posizione dell'Host. L'interpretazione è stata approvata dal TM Matteo Marotta (MM) il 04/12/2026.

## 4. Valutazione della completezza (TP §5.4)

| Condizione | Esito |
|---|---|
| 44 test case eseguiti almeno una volta (100% dei test frame) | Sì: 44/44 su Chrome e su Firefox (TC_GM_1.6 con procedura MA2) |
| Tutti i test case superati, compresi i frame [error] e [single] | Sì |
| Nessun incident aperto di gravità bloccante, alta o media | Sì: `INC-01`–`INC-04` chiusi; unico incident aperto di gravità bassa: `INC-05` (accettato, §8) |
| Test case rieseguiti dopo l'ultima correzione (TP §7.2) | Sì: esecuzione completa `20261205-185220` sulla revisione `8282e46`, successiva all'ultima correzione applicativa (`aaaa0dc`) e di test (`8282e46`) |

## 5. Esiti dei test case di sistema

Esito: Superato / Fallito (con ID dell'incident) / Non eseguito.

| Test case | Chrome | Firefox | Incident | Note |
|---|---|---|---|---|
| TC_GR_1.1 | Superato | Superato | INC-04 | Chiuso (`aaaa0dc`); superato dopo la correzione |
| TC_GR_1.2 | Superato | Superato | INC-04 | Chiuso (`aaaa0dc`); superato dopo la correzione |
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
| RNF_A_2 Validazione degli input | Frame [error] di TC_GR_1, TC_GA_1, TC_GC_1 | Superato | Report `20261205-185220` |
| RNF_U_1 Rapidità di inserimento | TC_GR_1.8 in al più 7 passaggi | Superato | TC_GR_1.8 |
| RNF_U_2 Chiarezza dei riscontri | TC_GR_1.8, TC_GA_1.7, TC_GM_1.10, TC_GM_2.7–2.9 | Superato | Report e screenshot `20261205-185220` |
| RNF_A_3 Conservazione dello storico | TC_GM_2.8, TC_GM_2.9, TC_GC_1.8 (copertura parziale per le convivenze) | Superato (copertura parziale come da TP) | Verifica dello stato finale del database nei test |
| RNF_P_1 Tempo di calcolo | PR_P1: graduatoria entro 10 s in 5 esecuzioni su 5 per TC_GM_1.9, 1.10, 1.11 | Superato: 30/30 entro 10 s (Chrome 0,18–0,39 s; Firefox 0,13–0,34 s), con modello già caricato (§3) | `PR_P1.csv` in `evidenze/chrome` e `evidenze/firefox` |
| RNF_IN_1 Formato di scambio dati | Frame validi e MA2 di TC_GM_1 (fase 6) | Superato: JSON di richiesta e risposta verificato in TC_GM_1.10; risposta non conforme rifiutata in TC_GM_1.6 (MA2) | `TC_GM_1.10-scambi-modulo-ai-<browser>.json`, `report-*-ma2` |
| RNF_I_1 Browser | Esecuzione su Chrome e Firefox | Superato | `report-chrome-*`, `report-firefox-*` |
| RNF_S_2 Qualità del codice | CI ordinaria positiva e Quality Gate SonarQube Cloud superato sulla revisione finale | Superato su `099f718` (`main`: CI `47539824381`, SonarQube Cloud `47540001258`, Quality Gate passed, rating `A/A/A`, 88,0% copertura complessiva, 0,4% duplicazione, 0 bug, 0 vulnerabilità, 0 hotspot, 1 code smell preesistente) e CI superata su PR `#92` (`47561532063`); verifica SonarQube di PR `#92` innescata sul commit corrente | CI `47539824381`, `47561532063`; SonarQube Cloud `47540001258`; `vitest --coverage` locale 71/71 su `aaaa0dc` |

## 7. Integrazione, regressione, CI e qualità

| Voce | Esito | Evidenza |
|---|---|---|
| Fasi 1–6 di integrazione (TP §6.3): test di unità, integrazione con PostgreSQL e livello Control | Superate: backend 344, frontend 71, AI service 15 test, nessun fallimento (sia su `099f718` sia su PR `#92`) | Run CI `47539824381`, `47561532063` |
| Regressione dopo le correzioni (TP §7.2) | Superata su `8282e46`: riesecuzione completa di tutte le suite su entrambi i browser (dopo `20261204-190534` su `85c535d` e il rilevamento di `INC-04` in `20261205-175458` su `099f718`) | `collaudo-esiti/20261205-185220/` |
| CI ordinaria | Superata su baseline `main` `099f718` (`47539824381`) e sul branch PR `#92` (`47561532063`) | Run `47539824381`, `47561532063` |
| Coverage effettiva (JaCoCo, LCOV, Coverage XML) | Report prodotti dalla CI: 88,0% di copertura complessiva su `099f718` (90,58% locale su `frontend/` dopo `aaaa0dc`) | Artifact `reports-backend`, `reports-frontend`, `reports-ai-service` delle run `47539824381` e `47561532063` |
| Quality Gate SonarQube Cloud | Passed su `099f718` (rating `A/A/A`); verifica su PR `#92` eseguita al push corrente | Run `47540001258` |

## 8. Incident di gravità bassa ancora aperti

| ID | Descrizione | Pianificazione |
|---|---|---|
| INC-05 | Titolo della pagina «Convivenze» (coerente con la voce di menu RAD `UI_OPERATOR.md`, `<section aria-label="Elenco convivenze">`) invece di «Elenco convivenze» (`TCS §2.3` / `UC_GC_1` / `SC_GC_1` / `TC_GC_1`) | Accettato formalmente dai PM senza modifica al codice (Salvatore Di Martino e Choaib Goumri, 06/12/2026). Vedi [TIR §2](TIR.md#2-incident) e `README.md §8`. |

Nota sulla verifica manuale §8 (completata il 05/12/2026): le etichette di permanenza/disponibilità e il testo di conferma rifiuto (`TC_GM_2.5`/`TC_GM_2.10`) risultano risolti nelle PR `#83` e `#88`; «Home Guest/Host/Operator», «Torna all’elenco» e l'assenza del contatore nella Home Guest risultano conformi ai mockup RAD (`UI_GUEST`/`UI_HOST`/`UI_OPERATOR`) e non costituiscono incident.

## 9. Approvazione

| Ruolo | Nome | Data | Esito |
|---|---|---|---|
| Redazione (TP §10.1) | Luigi Barberio | 05/12/2026 | Redatto |
| Approvazione PM | Choaib Goumri | 06/12/2026 | Approvato |
| Approvazione PM | Salvatore Di Martino | 06/12/2026 | Approvato |
