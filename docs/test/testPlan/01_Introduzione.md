# 1 Introduzione

## 1.1 Scopo del documento

Il presente documento descrive gli aspetti manageriali dell'attività di testing del sistema I-Need: che cosa viene testato, con quale approccio, con quali risorse e in quali tempi. È il primo documento della fase di testing e precede la Test Case Specification (TCS), che conterrà le schede di dettaglio di ogni test case, e i documenti di esecuzione (Test Incident Report e Test Summary Report).

Il documento copre i cinque casi d'uso specificati nel RAD:

- **UC_GR_1** – Presentazione richiesta abitativa (Guest);
- **UC_GA_1** – Registrazione alloggio (Host);
- **UC_GM_1** – Avvio proposta di abbinamento (Operator);
- **UC_GM_2** – Risposta alla proposta di abbinamento (Convivente);
- **UC_GC_1** – Consultazione stato convivenze (Operator).

Come tecnica di progettazione dei test viene adottato il Category Partition: il requisito RNF_I_3 del RAD e il design goal DG_4 dell'SDD lo prescrivono per i test di unità, e lo stesso metodo è adottato anche per i test di sistema della sezione 9.

## 1.2 Obiettivi del testing

Il testing cerca differenze tra comportamento atteso e comportamento osservato: un test ha successo quando provoca una failure. Gli obiettivi specifici sono:

- verificare che i cinque casi d'uso rispettino flusso principale, flussi alternativi e flussi di errore descritti nel RAD;
- verificare che ogni input non valido venga rifiutato prima del salvataggio, senza alterare lo stato del sistema (RNF_A_2, DG_3);
- verificare i vincoli di dominio dei requisiti funzionali: una sola richiesta attiva per Guest (RF_GR_1), assenza di impegni di Host e Guest all'invio di una proposta (RF_GM_3), attivazione della convivenza solo dopo la doppia accettazione (UC_GM_2);
- verificare i requisiti non funzionali collegati ai casi d'uso: separazione dei permessi (RNF_A_1), notifiche esplicite di esito (RNF_U_2), conservazione dello storico (RNF_A_3), tempo di calcolo della graduatoria (RNF_P_1) e numero di passaggi per la richiesta abitativa (RNF_U_1);

- verificare l'integrazione tra i sottosistemi individuati nell'SDD, compreso lo scambio JSON con il Modulo AI (RNF_IN_1);
- produrre una specifica dei test tracciabile.

## 1.3 Definizioni, acronimi e abbreviazioni

- **TP**: Test Plan.
- **TCS**: Test Case Specification.
- **TIR**: Test Incident Report.
- **TSR**: Test Summary Report.
- **CP**: Category Partition.
- **TC**: Test Case.
- **Test frame**: combinazione valida di una scelta per ogni categoria; ogni frame genera un test case.
- **Categoria**: proprietà rilevante di un parametro o di un oggetto d'ambiente (lunghezza, formato, presenza nel database, stato).
- **Scelta**: classe di valori di una categoria; ha un codice univoco (es. PE2).
- **Oracolo**: comportamento atteso di un test case, scritto prima dell'esecuzione.
- **Stub**: implementazione parziale di una componente chiamata dalla componente testata.
- **Driver**: implementazione parziale di una componente che chiama la componente testata.
- **Failure**: deviazione osservata dal comportamento specificato.
- **Fault**: causa della failure.
- **Incident**: discrepanza osservata durante i test, non necessariamente dovuta a un fault.
- **Regression testing**: riesecuzione dei test dopo una modifica, per verificare che non siano stati introdotti nuovi fault.

## 1.4 Riferimenti

- Object-Oriented Software Engineering (Using UML, Patterns, and Java), Third Edition – Bernd Bruegge & Allen H. Dutoit.
- Requirements Analysis Document (C17_RAD), versione 1.0.0, Progetto I-Need.
- System Design Document (C17_SDD), versione 1.0.0, Progetto I-Need.
- Object Design Document (C17_ODD), versione 1.0.0, Progetto I-Need.

## 1.5 Organizzazione del documento

- **Relazione con altri documenti**: legame del testing con RAD, SDD e ODD e convenzioni di tracciabilità.
- **Panoramica del sistema**: architettura e sottosistemi oggetto di test.
- **Funzionalità da testare e da non testare**: perimetro del testing e motivazione delle esclusioni.
- **Criteri di Pass/Fail**: quando un test case è superato e quando il testing è completato.
- **Approccio**: tecnica Category Partition, livelli di test, strategia di integrazione, stub e driver, dati di test.
- **Sospensione e ripresa**: condizioni di sospensione e attività di regressione alla ripresa.
- **Materiali di testing**: hardware, software e ambienti.
- **Test case**: specifiche di Category Partition e test case derivati per ciascun caso d'uso.
- **Pianificazione del testing**: ruoli, attività, tempi e dipendenze.
