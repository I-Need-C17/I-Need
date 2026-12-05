# 4 Riepilogo e tracciabilità

## 4.1 Riepilogo dei test case

La tabella riassume il numero di test frame per suite, distinguendo i frame generati da scelte [error], da scelte [single] e dalle combinazioni valide. Il totale coincide con i 44 test case richiesti dal criterio di completamento del Test Plan (§5.4).

| Suite | Caso d'uso | Frame senza vincoli | [error] | [single] | Validi | Test case |
|---|---|---|---|---|---|---|
| TC_GR_1 | UC_GR_1 | 72 | 6 | 1 | 1 | 8 |
| TC_GA_1 | UC_GA_1 | 48 | 5 | 1 | 1 | 7 |
| TC_GM_1 | UC_GM_1 | 384 | 7 | 1 | 3 | 11 |
| TC_GM_2 | UC_GM_2 | 96 | 3 | 3 | 4 | 10 |
| TC_GC_1 | UC_GC_1 | 72 | 2 | 3 | 3 | 8 |
| Totale | | 672 | 23 | 9 | 12 | 44 |

## 4.2 Matrice di tracciabilità

Ogni test case è legato al test frame, al flusso del caso d'uso del RAD che esercita e ai requisiti che verifica. Il requisito RNF_A_1 è verificato a livello di sistema da TC_GM_2.1 e, nei test del livello Control (fase 5), dal controllo dei permessi per ruolo su tutti gli endpoint. RNF_U_2 è verificato sulle notifiche di esito dei test case TC_GR_1.8, TC_GA_1.7, TC_GM_1.10, TC_GM_2.7, TC_GM_2.8 e TC_GM_2.9 (Test Plan, §5.2) e, per i messaggi di errore, dai frame [error]. RNF_P_1 è verificato su tutti i frame validi di TC_GM_1 con la procedura PR_P1.

| Test case | Test frame | Flusso (RAD) | Requisiti verificati | Livelli di verifica |
|---|---|---|---|---|
| TC_GR_1.1 | SG2 | Entry condition | RF_GR_1, RNF_U_2 | S, C, Sis |
| TC_GR_1.2 | SG3 | Entry condition | RNF_U_2 | S, C, Sis |
| TC_GR_1.3 | CO2 | 5.b | RNF_A_2 | S, C, Sis |
| TC_GR_1.4 | PE2 | 5.b (SC_GR_2) | RNF_A_2 | S, C, Sis |
| TC_GR_1.5 | PE3 | 5.b | RNF_A_2 | S, C, Sis |
| TC_GR_1.6 | ST2 | 6.c | RNF_U_2 | S, I, C, F (guasto in scrittura), Sis (revoca privilegi DB ST2) |
| TC_GR_1.7 | AF2 | 3.a | RF_GR_1 | F, Sis |
| TC_GR_1.8 | SG1-CO1-PE1-ST1-AF1 | Principale (SC_GR_1) | RF_GR_1, RNF_U_1, RNF_U_2 | S, C, Sis |
| TC_GA_1.1 | AH2 | Vincolo 0..1 (ODD) | RF_GA_1, RNF_U_2 | S, C, Sis |
| TC_GA_1.2 | CO2 | 5.b | RNF_A_2 | S, C, Sis |
| TC_GA_1.3 | PE2 | 5.b (SC_GA_2) | RNF_A_2 | S, C, Sis |
| TC_GA_1.4 | PE3 | 5.b | RNF_A_2 | S, C, Sis |
| TC_GA_1.5 | ST2 | 5.c | RNF_U_2 | S, C, F (guasto in scrittura), Sis (revoca privilegi DB ST2) |
| TC_GA_1.6 | AF2 | 4.a | RF_GA_1 | F, Sis |
| TC_GA_1.7 | AH1-CO1-PE1-ST1-AF1 | Principale (SC_GA_1) | RF_GA_1, RNF_U_2 | S, C, Sis |
| TC_GM_1.1 | SR2 | Entry condition | RF_GM_1 | S, C, Sis |
| TC_GM_1.2 | HI1 | 4.c (SC_GM_2) | RF_GM_1, RNF_U_2 | S, C, Sis |
| TC_GM_1.3 | HI2 | 4.c | RF_GM_1, RF_GM_3 | S, C, Sis |
| TC_GM_1.4 | IP2 | Passo 8 | RF_GM_3, RNF_U_2 | S, C, Sis |
| TC_GM_1.5 | IP3 | Passo 8 | RF_GM_3, RNF_U_2 | S, C, Sis |
| TC_GM_1.6 | MA2 | 8.d | RNF_IN_1, RNF_I_2 | S/C (stub in errore), I fase 6 e Sis (server HTTP simulato) |
| TC_GM_1.7 | ST2 | 8.d | RNF_U_2 | S, I, C, F (guasto in scrittura), Sis (revoca privilegi DB ST2) |
| TC_GM_1.8 | AF2 | 7.b | RF_GM_3 | F, Sis |
| TC_GM_1.9 | SR1-HI3-PG1-IP1-MA1-ST1-AF1 | Principale | RF_GM_1, RF_GM_2, RF_GM_3, RNF_P_1, RNF_IN_1, RNF_U_2 | S e C (stub), I fase 6 e Sis (Modulo AI reale, PR_P1) |
| TC_GM_1.10 | SR1-HI4-PG1-IP1-MA1-ST1-AF1 | Principale (SC_GM_1) | RF_GM_1, RF_GM_2, RF_GM_3, RNF_P_1, RNF_IN_1, RNF_U_2 | S e C (stub), I fase 6 e Sis (Modulo AI reale, PR_P1) |
| TC_GM_1.11 | SR1-HI4-PG2-IP1-MA1-ST1-AF1 | 6.a | RF_GM_2, RF_GM_3, RNF_P_1, RNF_IN_1 | C (stub), F, I fase 6 e Sis (Modulo AI reale, PR_P1) |
| TC_GM_2.1 | RC3 | Permessi | RNF_A_1 | S, C (tutti gli endpoint), Sis |
| TC_GM_2.2 | SP2 | Statechart proposta | RF_GM_6, RF_GM_7 | S, C, Sis |
| TC_GM_2.3 | ST2 | 6.d | RNF_U_2 | I (atomicità), C (guasto in scrittura), Sis (revoca privilegi DB ST2) |
| TC_GM_2.4 | RC2 | 7.a | RF_GM_6 | S, C, Sis |
| TC_GM_2.5 | RE3 | 5.b (annullamento) | RF_GM_7 | F, Sis |
| TC_GM_2.6 | RE4 | 5.c | RF_GM_5 | F, Sis |
| TC_GM_2.7 | RC1-SP1-EX1-RE1-ST1 | 7.a | RF_GM_5, RF_GM_6, RF_GM_9, RNF_U_2 | S, C, Sis |
| TC_GM_2.8 | RC1-SP1-EX1-RE2-ST1 | 5.b | RF_GM_7, RNF_U_2, RNF_A_3 | S, C, Sis |
| TC_GM_2.9 | RC1-SP1-EX2-RE1-ST1 | Principale (SC_GM_3) | RF_GM_5, RF_GM_6, RNF_U_2, RNF_A_3 | S, C, Sis |
| TC_GM_2.10 | RC1-SP1-EX2-RE2-ST1 | 5.b (SC_GM_4) | RF_GM_5, RF_GM_7, RNF_U_2 | S, C, Sis |
| TC_GC_1.1 | PI3 | 3.a | RF_GC_2, RNF_A_2 | S, C, Sis |
| TC_GC_1.2 | ST2 | 2.c | RNF_U_2 | S (guasto in scrittura), Sis (database arrestato) |
| TC_GC_1.3 | PI2 | 3.a | RF_GC_2 | S, C, Sis |
| TC_GC_1.4 | FN2 | 3.a | RF_GC_2 | S, C, Sis |
| TC_GC_1.5 | RS2 | 3.b (SC_GC_2) | RF_GC_2, RNF_U_2 | S, C, Sis |
| TC_GC_1.6 | FS1-PI1-FN1-RS1-ST1 | Principale (SC_GC_1) | RF_GC_2 | S, C, Sis |
| TC_GC_1.7 | FS2-PI1-FN1-RS1-ST1 | 3.a | RF_GC_2 | S, C, Sis |
| TC_GC_1.8 | FS3-PI1-FN1-RS1-ST1 | 3.a | RF_GC_2, RNF_A_3 (parziale) | S, C, Sis |

Le abbreviazioni dei livelli seguono il §2.6: S = Service (JUnit, mock), I = integrazione con database o con il Modulo AI reale, C = Control (MockMvc), F = frontend (Vitest), Sis = sistema (Selenium).

## 4.3 Copertura per requisito

La tabella legge la tracciabilità a partire dai requisiti: per ogni requisito riporta il caso d'uso del RAD che lo include, i test case che lo verificano e le eventuali coperture parziali.

| Requisito | Caso d'uso | Test case | Note di copertura |
|---|---|---|---|
| RF_GR_1 | UC_GR_1 | TC_GR_1.1, TC_GR_1.7, TC_GR_1.8 | Completa rispetto ai frame del Test Plan. |
| RF_GA_1 | UC_GA_1 | TC_GA_1.1, TC_GA_1.6, TC_GA_1.7 | Completa rispetto ai frame del Test Plan. |
| RF_GM_1 | UC_GM_1 | TC_GM_1.1, TC_GM_1.2, TC_GM_1.3, TC_GM_1.9, TC_GM_1.10 | Completa rispetto ai frame del Test Plan. |
| RF_GM_2 | UC_GM_1 | TC_GM_1.9, TC_GM_1.10, TC_GM_1.11 | Completa rispetto ai frame del Test Plan. |
| RF_GM_3 | UC_GM_1 | TC_GM_1.3, TC_GM_1.4, TC_GM_1.5, TC_GM_1.8, TC_GM_1.9, TC_GM_1.10, TC_GM_1.11 | A livello di sistema, al momento dell'invio è verificata la proposta pendente (IP2 lato Host, IP3 lato Guest) e la convivenza attiva dell'Host durante la ricerca (HI2). La convivenza attiva al momento dell'invio non ha un frame dedicato: copertura parziale. |
| RF_GM_5 | UC_GM_2 | TC_GM_2.6, TC_GM_2.7, TC_GM_2.9, TC_GM_2.10 | Completa rispetto ai frame del Test Plan. |
| RF_GM_6 | UC_GM_2 | TC_GM_2.2, TC_GM_2.4, TC_GM_2.7, TC_GM_2.9 | Completa rispetto ai frame del Test Plan. |
| RF_GM_7 | UC_GM_2 | TC_GM_2.2, TC_GM_2.5, TC_GM_2.8, TC_GM_2.10 | Completa rispetto ai frame del Test Plan. |
| RF_GM_9 | UC_GM_2 | TC_GM_2.7 | Completa rispetto ai frame del Test Plan. |
| RF_GC_2 | UC_GC_1 | TC_GC_1.1, TC_GC_1.3, TC_GC_1.4, TC_GC_1.5, TC_GC_1.6, TC_GC_1.7, TC_GC_1.8 | I filtri «Guest» e «Periodo di fine» del flusso 3.a sono esclusi dal test di sistema (Test Plan, §4.2): restano vuoti e la loro verifica è affidata ai test di unità di ConvivenzaService. |
| RNF_U_1 | UC_GR_1 | TC_GR_1.8 | Completa rispetto ai frame del Test Plan. |
| RNF_U_2 | Tutti | TC_GR_1.1, TC_GR_1.2, TC_GR_1.6, TC_GR_1.8, TC_GA_1.1, TC_GA_1.5, TC_GA_1.7, TC_GM_1.2, TC_GM_1.4, TC_GM_1.5, TC_GM_1.7, TC_GM_1.9, TC_GM_1.10, TC_GM_2.3, TC_GM_2.7, TC_GM_2.8, TC_GM_2.9, TC_GM_2.10, TC_GC_1.2, TC_GC_1.5 | Completa rispetto ai frame del Test Plan. |
| RNF_A_1 | Tutti | TC_GM_2.1 | A livello di sistema solo TC_GM_2.1; il controllo su tutti gli endpoint è affidato ai test di integrazione del livello Control (Test Plan, §5.2). |
| RNF_A_2 | UC_GR_1, UC_GA_1, UC_GC_1 | TC_GR_1.3, TC_GR_1.4, TC_GR_1.5, TC_GA_1.2, TC_GA_1.3, TC_GA_1.4, TC_GC_1.1 | Completa rispetto ai frame del Test Plan. |
| RNF_A_3 | UC_GM_2, UC_GC_1 | TC_GM_2.8, TC_GM_2.9, TC_GC_1.8 | Richieste e proposte coperte; per le convivenze solo la consultazione dello storico (TC_GC_1.8): la chiusura non rientra nei casi d'uso testati. |
| RNF_P_1 | UC_GM_1 | TC_GM_1.9, TC_GM_1.10, TC_GM_1.11 | Misurato con la procedura PR_P1 sul Modulo AI reale (5 esecuzioni su 5). |
| RNF_IN_1 | UC_GM_1 | TC_GM_1.6, TC_GM_1.9, TC_GM_1.10, TC_GM_1.11 | Verificato nella fase 6 e nel test di sistema; con lo stub il contratto JSON non è esercitato. |
| RNF_I_2 | UC_GM_1 | TC_GM_1.6 | Completa rispetto ai frame del Test Plan. |
