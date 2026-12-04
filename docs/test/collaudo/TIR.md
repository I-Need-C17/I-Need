# Test Incident Report (TIR)

> **Modello da compilare con gli esiti effettivamente osservati.** Non riportare esiti non osservati: un test saltato o non eseguito non è superato. Procedure ed evidenze: [README.md](README.md).

## 1. Identificazione

| Voce | Valore |
|---|---|
| Identificativo | C17_TIR |
| Revisione del software collaudata | `a652a86` (branch `49-task-integrazione-verifica-e-validazione-del-sistema`); copia locale scaricata come ZIP, quindi `ambiente.txt` riporta «commit: n/d» |
| Ambiente | `compose.test.yml` (stack `ineed-test`), Modulo AI reale; server simulato solo per TC_GM_1.6 |
| Browser e versioni | Google Chrome _versione da completare_; Mozilla Firefox _versione da completare_ (Selenium WebDriver 4.25.0, esecuzione headless); macOS su Apple Silicon, Docker 29.10.1, OpenJDK 17.0.21.1 |
| Periodo di esecuzione | 04/12/2026, 16:41–17:38 (esecuzione finale 17:28–17:38, cartella `collaudo-esiti/20261204-172832/`) |
| Tester per suite (TP §10.1) | Previsti: TC_GR_1: EP; TC_GA_1: MM; TC_GM_1: LN; TC_GM_2: JCC; TC_GC_1: LB. Effettivo: tutte le suite eseguite da MM con lo script `test-env/collaudo.sh` (vedi TSR §3) |

## 2. Incident

Un incident per ogni discrepanza tra comportamento osservato e oracolo della TCS (TP §5.1). Gravità secondo TP §5.3: Bloccante, Alta, Media, Bassa.

| ID | Data | Test case | Browser | Esito atteso (oracolo) | Esito osservato | Gravità | Evidenza | Issue/PR di correzione | Stato | Regressione (TP §7.2) |
|---|---|---|---|---|---|---|---|---|---|---|
| INC-01 | 04/12/2026 | TC_GM_1.10 | Chrome, Firefox | Il dettaglio dell'Host mostra profilo, alloggio di Milano, **fattori di compatibilità** e risposte chiuse del questionario | Profilo, alloggio e risposte chiuse presenti; nessun fattore di compatibilità (resto dell'oracolo verificato) | Media (proposta, da confermare dal team) | `20261204-165135/evidenze/firefox/AvvioPropostaSystemTest.TC_GM_1_10_…-FALLITO.png` | Commit `a652a86` (#49): riquadro «Compatibilità con la richiesta» con punteggio e posizione in graduatoria, decisione del team | Chiuso | Superato su Chrome e Firefox nell'esecuzione `20261204-172832` |
| INC-02 | 04/12/2026 | TC_GR_1.4, TC_GR_1.5 | — (analisi del codice prima dell'esecuzione) | «Impossibile creare la richiesta: la data di fine permanenza deve essere successiva alla data di inizio permanenza. Correggi le date e riprova.» | Il codice mostrava «Selezionare città e zona e inserire entrambe le date.» e «La data di fine deve essere successiva alla data di inizio.» | Bassa (proposta) | README §8 | Commit `8861f6a` (#49) | Chiuso | Superati su Chrome e Firefox nell'esecuzione `20261204-172832` |
| INC-03 | 04/12/2026 | TC_GR_1.7 | — (analisi del codice prima dell'esecuzione) | «Non hai ancora inserito richieste abitative» | «Non hai ancora presentato richieste abitative.» | Bassa (proposta) | README §8 | Commit `8861f6a` (#49) | Chiuso | Superato su Chrome e Firefox nell'esecuzione `20261204-172832` |

Fallimenti non dovuti al sistema, quindi non registrati come incident (difetti dei test o dell'ambiente, corretti prima dell'esecuzione finale):

| Esecuzione | Test coinvolti | Causa | Correzione |
|---|---|---|---|
| `20261204-165135`, Chrome | TC_GM_1.5, TC_GM_1.9, PR_P1 | Modulo AI con il modello non ancora caricato al primo avvio: le prime richieste superano il timeout di 8 s del backend | `71f76c9`: lo script prepara il Modulo AI prima dei test (varianza in TSR §3) |
| `20261204-165135`, Chrome | TC_GR_1.3–1.8 | Il test cliccava «Nuova richiesta» prima che la pagina lo abilitasse | `631ef71` (solo test) |
| `20261204-165135`, Chrome | TC_GM_1.8, TC_GM_1.11, TC_GM_2.5, TC_GM_2.8, TC_GM_2.10 | Pulsanti fuori dall'area visibile, clic intercettato | `631ef71` (solo test) |

## 3. Sospensioni e riprese

Applicare i criteri di TP §7.1: failure bloccante sull'autenticazione, ambiente non disponibile, Modulo AI non funzionante nella fase 6, oltre il 30% di failure in una suite.

| Data | Suite | Motivo | Ripresa (data e correzione) |
|---|---|---|---|
| 04/12/2026 16:41 (`20261204-164150`) | Tutte | Ambiente non disponibile: immagine `eclipse-temurin:17-jre-alpine` non disponibile per arm64 | 04/12/2026: backend di test in emulazione `linux/amd64` (`8791960`) |
| 04/12/2026 16:44 (`20261204-164409`) | Tutte | Ambiente non disponibile: disco virtuale di Docker in sola lettura per spazio esaurito sul Mac | 04/12/2026 16:51: spazio liberato, Docker riavviato, nessuna modifica al software |

## 4. Verifiche non automatizzate

| Verifica | Test case | Esito | Evidenza |
|---|---|---|---|
| Richiesta JSON al Modulo AI reale con le risposte D-01–D-05 di Marco Rossi e dei due Host (RNF_IN_1) | TC_GM_1.10 | Non eseguita | Formato verificato da `ModuloAIAdapterTest` sul server simulato; da verificare a mano dal log del servizio AI |
| Etichette e testi dei passi diversi dalla TCS (TCS §2.3) | vedi README §8 | Non eseguita | Discrepanze individuate dall'analisi del codice (README §8), non ancora verificate a mano: vedi TSR §8 |
