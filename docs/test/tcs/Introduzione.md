# 1 Introduzione

## 1.1 Scopo del documento

Il presente documento è la Test Case Specification (TCS) del sistema I-Need. Segue il Test Plan (C17_TestPlan_TP) e realizza il §9 del Test Plan: per ciascuno dei cinque casi d'uso specificati nel RAD riporta la specifica di Category Partition, il conteggio dei test frame e la scheda di dettaglio di ogni test case, con input, stato iniziale, oracolo, ambiente e dipendenze.

I casi d'uso coperti, tutti con priorità Alta, sono:

- **UC_GR_1** – Presentazione richiesta abitativa (Guest), suite TC_GR_1;
- **UC_GA_1** – Registrazione alloggio (Host), suite TC_GA_1;
- **UC_GM_1** – Avvio proposta di abbinamento (Operator), suite TC_GM_1;
- **UC_GM_2** – Risposta alla proposta di abbinamento (Convivente), suite TC_GM_2;
- **UC_GC_1** – Consultazione stato convivenze (Operator), suite TC_GC_1.

Tutti i test case sono progettati esclusivamente con la tecnica black-box del Category Partition: il requisito RNF_I_3 del RAD e il design goal DG_4 dell'SDD lo prescrivono per i test di unità e, come stabilito dal Test Plan (§1.1 e §6.1), lo stesso metodo è adottato anche per i test di sistema specificati in questo documento. Il documento contiene i 44 test case previsti dal Test Plan: nessun test case è stato aggiunto o rimosso e ogni scheda conserva l'identificativo e il test frame assegnati nel Test Plan.

Come stabilito dal Test Plan (§6.2), i test di unità dei metodi dei Service e i test di integrazione del livello Control saranno progettati durante la fase di implementazione: questo documento specifica i test case di sistema.

Gli oracoli sono scritti prima dell'esecuzione dei test. I risultati delle esecuzioni saranno registrati nel Test Incident Report (TIR) e nel Test Summary Report (TSR).

## 1.2 Relazione con gli altri documenti

La TCS è costruita a partire dai documenti delle fasi precedenti. Ogni documento fornisce un elemento diverso delle specifiche:

| Documento | Contributo alla TCS |
|---|---|
| RAD (C17_RAD) | Casi d'uso con flussi principali, alternativi e di errore, da cui derivano categorie e oracoli; scenari, da cui derivano i valori concreti di input; requisiti funzionali e non funzionali verificati da ciascun test case; statechart, da cui derivano gli stati attesi delle entity. |
| SDD (C17_SDD) | Decomposizione in sottosistemi e architettura a tre livelli (Client, Business, Data Layer), che determinano l'ambiente di esecuzione e i punti in cui simulare gli errori tecnici; mapping hardware/software con i quattro container Docker. |
| ODD (C17_ODD) | Class Diagram ristrutturato per sottosistema: gli attributi delle entity sono i campi testati (parametri del Category Partition) e i metodi pubblici dei Service sono i punti di aggancio dei driver; pattern Façade (Service) e Adapter (ModuloAIAdapter). |
| Test Plan (C17_TP) | Suite da specificare, tabelle di Category Partition, elenco e identificativi dei test case, criteri di pass/fail, strategia di integrazione, stub e driver, dati di test e materiali. |

La tabella seguente riassume, per ogni suite, i riferimenti usati nelle schede.

| Suite | Caso d'uso | Scenari | RF | RNF | Sottosistemi (SDD) |
|---|---|---|---|---|---|
| TC_GR_1 | UC_GR_1 | SC_GR_1, SC_GR_2 | RF_GR_1 | RNF_U_1, RNF_U_2, RNF_A_1, RNF_A_2 | Gestione richieste abitative |
| TC_GA_1 | UC_GA_1 | SC_GA_1, SC_GA_2 | RF_GA_1 | RNF_U_2, RNF_A_1, RNF_A_2 | Gestione abitazione |
| TC_GM_1 | UC_GM_1 | SC_GM_1, SC_GM_2 | RF_GM_1, RF_GM_2, RF_GM_3 | RNF_U_2, RNF_A_1, RNF_P_1, RNF_IN_1, RNF_I_2 | Gestione matching, Gestione proposte, Gestione abitazione, Modulo AI |
| TC_GM_2 | UC_GM_2 | SC_GM_3, SC_GM_4 | RF_GM_5, RF_GM_6, RF_GM_7, RF_GM_9 | RNF_U_2, RNF_A_1, RNF_A_3 | Gestione proposte, Gestione richieste abitative, Gestione convivenza |
| TC_GC_1 | UC_GC_1 | SC_GC_1, SC_GC_2 | RF_GC_2 | RNF_U_2, RNF_A_1, RNF_A_2, RNF_A_3 | Gestione convivenza |

I requisiti non funzionali della tabella sono quelli che il Test Plan (§2.1) associa a ciascuna suite. RNF_A_1 è verificato a livello di sistema da TC_GM_2.1; per gli altri casi d'uso il controllo dei permessi su tutti gli endpoint è affidato ai test di integrazione del livello Control (Test Plan, §5.2).

## 1.3 Definizioni, acronimi e abbreviazioni

Le definizioni di dominio (Host, Guest, Convivente, Operator, FHS) sono quelle del RAD: acronimi nel §1.4 del RAD e definizioni nel Glossario (RAD, §4); gli acronimi tecnici dell'architettura sono quelli dell'SDD (SDD, §1.3). Di seguito si riportano i termini specifici del testing.

- **TCS**: Test Case Specification.
- **TP**: Test Plan.
- **TIR**: Test Incident Report.
- **TSR**: Test Summary Report.
- **CP**: Category Partition.
- **TC**: Test Case.
- **Parametro**: input esplicito della funzione testata (campo di un modulo, argomento di un metodo).
- **Oggetto d'ambiente**: stato del sistema che influenza l'esito del test (record nel database, stato delle entity, disponibilità del database o del Modulo AI).
- **Categoria**: proprietà rilevante di un parametro o di un oggetto d'ambiente.
- **Scelta**: classe di valori di una categoria, identificata da un codice di due lettere e un numero (es. PE2).
- **Vincolo**: annotazione di una scelta: [property X], [if X], [error], [single].
- **Test frame**: combinazione valida di una scelta per ogni categoria; ogni frame genera un test case.
- **Oracolo**: comportamento e stato finale attesi, scritti prima dell'esecuzione.
- **Stub**: implementazione parziale di una componente chiamata dalla componente testata.
- **Driver**: implementazione parziale di una componente che chiama la componente testata.
- **Failure**: deviazione osservata dal comportamento specificato.
- **Incident**: discrepanza osservata durante i test, non necessariamente dovuta a un fault.

## 1.4 Riferimenti

- Object-Oriented Software Engineering (Using UML, Patterns, and Java), Third Edition – Bernd Bruegge & Allen H. Dutoit, capitolo 11.
- T. J. Ostrand, M. J. Balcer, The Category-Partition Method for Specifying and Generating Functional Tests, Communications of the ACM, 1988.
- IEEE Std 829-1998, Standard for Software Test Documentation.
- Requirements Analysis Document (C17_RAD), versione 1.0.0, Progetto I-Need.
- System Design Document (C17_SDD), versione 1.0.0, Progetto I-Need.
- Object Design Document (C17_ODD), versione 1.0.0, Progetto I-Need.
- Test Plan (C17_TestPlan_TP), versione 0.2.0, Progetto I-Need.

## 1.5 Organizzazione del documento

Convenzione sui rimandi: la forma «§n» indica sempre una sezione di questo documento; i rimandi a un altro documento ne riportano il nome (per esempio «Test Plan, §5.2» o «RAD, §1.4»).

- **Impostazione dei test case**: struttura delle schede secondo IEEE 829, notazione del Category Partition, requisiti d'ambiente comuni, dati di test e procedure comuni.
- **Test case di sistema**: per ogni caso d'uso, test item, specifica di Category Partition, conteggio dei test frame e schede dei test case.
- **Riepilogo e tracciabilità**: conteggi, matrice che lega ogni test case di sistema a frame, flusso del caso d'uso, requisiti e livelli di verifica, e copertura per requisito.
