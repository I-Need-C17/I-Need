# Test Incident Report (TIR)

> **Modello da compilare con gli esiti effettivamente osservati.** Non riportare esiti non osservati: un test saltato o non eseguito non è superato. Procedure ed evidenze: [README.md](README.md).

## 1. Identificazione

| Voce | Valore |
|---|---|
| Identificativo | C17_TIR |
| Revisione del software collaudata | _commit_ |
| Ambiente | `compose.test.yml` (stack `ineed-test`), Modulo AI reale; server simulato solo per TC_GM_1.6 |
| Browser e versioni | Google Chrome _versione_; Mozilla Firefox _versione_ |
| Periodo di esecuzione | _date_ |
| Tester per suite (TP §10.1) | TC_GR_1: EP; TC_GA_1: MM; TC_GM_1: LN; TC_GM_2: JCC; TC_GC_1: LB |

## 2. Incident

Un incident per ogni discrepanza tra comportamento osservato e oracolo della TCS (TP §5.1). Gravità secondo TP §5.3: Bloccante, Alta, Media, Bassa.

| ID | Data | Test case | Browser | Esito atteso (oracolo) | Esito osservato | Gravità | Evidenza | Issue/PR di correzione | Stato | Regressione (TP §7.2) |
|---|---|---|---|---|---|---|---|---|---|---|
| INC-01 | | | | | | | | | Aperto | |

## 3. Sospensioni e riprese

Applicare i criteri di TP §7.1: failure bloccante sull'autenticazione, ambiente non disponibile, Modulo AI non funzionante nella fase 6, oltre il 30% di failure in una suite.

| Data | Suite | Motivo | Ripresa (data e correzione) |
|---|---|---|---|
| | | | |

## 4. Verifiche non automatizzate

| Verifica | Test case | Esito | Evidenza |
|---|---|---|---|
| Richiesta JSON al Modulo AI reale con le risposte D-01–D-05 di Marco Rossi e dei due Host (RNF_IN_1) | TC_GM_1.10 | | |
| Etichette e testi dei passi diversi dalla TCS (TCS §2.3) | vedi README §8 | | |
