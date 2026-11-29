# 4 Funzionalità da testare e da non testare

## 4.1 Funzionalità da testare

Sono oggetto di test i cinque casi d'uso specificati nel RAD, tutti con priorità Alta, con i requisiti funzionali e non funzionali che includono.

| Caso d'uso | Descrizione | RF coperti | RNF verificati | Priorità |
|---|---|---|---|---|
| UC_GR_1 | Il Guest presenta una richiesta abitativa indicando area geografica e periodo di permanenza | RF_GR_1 | RNF_U_1, RNF_U_2, RNF_A_1, RNF_A_2 | Alta |
| UC_GA_1 | L'Host registra il proprio alloggio con il periodo di disponibilità | RF_GA_1 | RNF_U_2, RNF_A_1, RNF_A_2 | Alta |
| UC_GM_1 | L'Operator consulta la graduatoria degli Host idonei e invia una proposta di abbinamento | RF_GM_1, RF_GM_2, RF_GM_3 | RNF_U_2, RNF_A_1, RNF_P_1, RNF_IN_1, RNF_I_2 | Alta |
| UC_GM_2 | Il Convivente accetta o rifiuta una proposta; con doppia accettazione si attiva la convivenza | RF_GM_9, RF_GM_5, RF_GM_6, RF_GM_7 | RNF_U_2, RNF_A_1, RNF_A_3 | Alta |
| UC_GC_1 | L'Operator consulta e filtra l'elenco delle convivenze e ne visualizza il dettaglio | RF_GC_2 | RNF_U_2, RNF_A_1, RNF_A_2, RNF_A_3 | Alta |

## 4.2 Funzionalità da non testare

Il testing si concentra sui cinque casi d'uso specificati nel RAD, perché solo per questi sono disponibili flussi di eventi dettagliati da cui ricavare categorie, scelte e oracoli. Tutte le altre funzionalità previste dal RAD restano quindi fuori dal perimetro di questo Test Plan: i flussi funzionali di registrazione, login/logout, gestione profilo, la visualizzazione e la modifica dell'abitazione, lo storico e l'annullamento delle richieste abitative, l'annullamento e il monitoraggio delle proposte, le convivenze consultate dal Convivente, l'interruzione anticipata e i questionari di gradimento. Alcune di queste funzioni vengono comunque attraversate durante i test, come il login, usato come precondizione, o l'elenco delle richieste attive mostrato all'Operator in UC_GM_1, ma non sono oggetto di test case dedicati.

Anche alcuni aspetti dei casi d'uso testati non vengono verificati. Per il Modulo AI non si valuta la qualità del punteggio di compatibilità, perché il suo valore semantico non ha un oracolo deterministico: si controlla solo che il modulo risponda nel formato JSON previsto, che restituisca un punteggio per ogni Host idoneo e che la graduatoria sia ordinata correttamente. Restano fuori anche le interazioni concorrenti, come due Operator che inviano proposte nello stesso istante, perché il Category Partition non è adatto a coprirle; questo vincolo è affidato alle transazioni del database. Per UC_GC_1, infine, la specifica di sistema copre i filtri per stato, periodo di inizio e Host; i filtri per periodo di fine e per Guest, previsti dal flusso 3.a, non hanno categorie dedicate perché applicano la stessa logica dei filtri sul periodo di inizio e sul nominativo dell'Host, già esercitata dai frame PI e FN. La loro verifica è affidata ai test di unità di ConvivenzaService (verificaCriteri e filtraConvivenze), progettati durante l'implementazione.
