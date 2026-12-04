# Test Summary Report (TSR)

> **Modello da compilare a collaudo concluso**, a partire dal [TIR](TIR.md) e dalle evidenze. Redazione: LB; revisione indipendente e approvazione: PM (TP §10.1). Non dichiarare superati test saltati o non eseguiti.

## 1. Identificazione

| Voce | Valore |
|---|---|
| Identificativo | C17_TSR |
| Revisione del software collaudata | _commit_ |
| Documenti di riferimento | RAD, SDD, ODD, TP, TCS v1.0.0; TIR |
| Ambiente | `compose.test.yml`; Chrome _versione_, Firefox _versione_ |

## 2. Sommario

_Sintesi dell'esito complessivo del collaudo._

## 3. Varianze

_Differenze rispetto a TP e TCS (procedure, ambiente, test case non eseguiti) e motivazione._

## 4. Valutazione della completezza (TP §5.4)

| Condizione | Esito |
|---|---|
| 44 test case eseguiti almeno una volta (100% dei test frame) | |
| Tutti i test case superati, compresi i frame [error] e [single] | |
| Nessun incident aperto di gravità bloccante, alta o media | |
| Test case rieseguiti dopo l'ultima correzione (TP §7.2) | |

## 5. Esiti dei test case di sistema

Esito: Superato / Fallito (con ID dell'incident) / Non eseguito.

| Test case | Chrome | Firefox | Incident | Note |
|---|---|---|---|---|
| TC_GR_1.1 | | | | |
| TC_GR_1.2 | | | | |
| TC_GR_1.3 | | | | |
| TC_GR_1.4 | | | | |
| TC_GR_1.5 | | | | |
| TC_GR_1.6 | | | | |
| TC_GR_1.7 | | | | |
| TC_GR_1.8 | | | | |
| TC_GA_1.1 | | | | |
| TC_GA_1.2 | | | | |
| TC_GA_1.3 | | | | |
| TC_GA_1.4 | | | | |
| TC_GA_1.5 | | | | |
| TC_GA_1.6 | | | | |
| TC_GA_1.7 | | | | |
| TC_GM_1.1 | | | | |
| TC_GM_1.2 | | | | |
| TC_GM_1.3 | | | | |
| TC_GM_1.4 | | | | |
| TC_GM_1.5 | | | | |
| TC_GM_1.6 | | | | |
| TC_GM_1.7 | | | | |
| TC_GM_1.8 | | | | |
| TC_GM_1.9 | | | | |
| TC_GM_1.10 | | | | |
| TC_GM_1.11 | | | | |
| TC_GM_2.1 | | | | |
| TC_GM_2.2 | | | | |
| TC_GM_2.3 | | | | |
| TC_GM_2.4 | | | | |
| TC_GM_2.5 | | | | |
| TC_GM_2.6 | | | | |
| TC_GM_2.7 | | | | |
| TC_GM_2.8 | | | | |
| TC_GM_2.9 | | | | |
| TC_GM_2.10 | | | | |
| TC_GC_1.1 | | | | |
| TC_GC_1.2 | | | | |
| TC_GC_1.3 | | | | |
| TC_GC_1.4 | | | | |
| TC_GC_1.5 | | | | |
| TC_GC_1.6 | | | | |
| TC_GC_1.7 | | | | |
| TC_GC_1.8 | | | | |

## 6. Requisiti non funzionali (TP §5.2)

| Requisito | Criterio | Esito | Evidenza |
|---|---|---|---|
| RNF_A_1 Separazione dei permessi | TC_GM_2.1 e test del livello Control | | |
| RNF_A_2 Validazione degli input | Frame [error] di TC_GR_1, TC_GA_1, TC_GC_1 | | |
| RNF_U_1 Rapidità di inserimento | TC_GR_1.8 in al più 7 passaggi | | |
| RNF_U_2 Chiarezza dei riscontri | TC_GR_1.8, TC_GA_1.7, TC_GM_1.10, TC_GM_2.7–2.9 | | |
| RNF_A_3 Conservazione dello storico | TC_GM_2.8, TC_GM_2.9, TC_GC_1.8 (copertura parziale per le convivenze) | | |
| RNF_P_1 Tempo di calcolo | PR_P1: graduatoria entro 10 s in 5 esecuzioni su 5 per TC_GM_1.9, 1.10, 1.11 | | `PR_P1.csv` |
| RNF_IN_1 Formato di scambio dati | Frame validi e MA2 di TC_GM_1 (fase 6) | | |
| RNF_I_1 Browser | Esecuzione su Chrome e Firefox | | |
| RNF_S_2 Qualità del codice | CI ordinaria positiva e Quality Gate SonarQube Cloud superato sulla revisione finale | | |

## 7. Integrazione, regressione, CI e qualità

| Voce | Esito | Evidenza |
|---|---|---|
| Fasi 1–6 di integrazione (TP §6.3): test di unità, integrazione con PostgreSQL e livello Control | | Run CI |
| Regressione dopo le correzioni (TP §7.2) | | |
| CI ordinaria sulla revisione collaudata | | Run |
| Coverage effettiva (JaCoCo, LCOV, Coverage XML) | | Artifact della CI |
| Quality Gate SonarQube Cloud | | Analisi |

## 8. Incident di gravità bassa ancora aperti

| ID | Descrizione | Pianificazione |
|---|---|---|
| | | |

## 9. Approvazione

| Ruolo | Nome | Data | Esito |
|---|---|---|---|
| Redazione (TP §10.1) | Luigi Barberio | | |
| Approvazione PM | Choaib Goumri | | |
| Approvazione PM | Salvatore Di Martino | | |
