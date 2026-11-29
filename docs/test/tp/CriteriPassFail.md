# 5 Criteri di Pass/Fail

## 5.1 Criterio per il singolo test case

Un test case è **superato** se l'output osservato coincide con l'oracolo riportato nella TCS. Il confronto riguarda:

- il messaggio mostrato all'utente e lo stato dell'interfaccia (pagina visualizzata, campi evidenziati, valori conservati nel modulo);
- il valore restituito dal metodo del Service o il codice e il corpo della risposta HTTP;
- lo stato finale del database (record creati, attributo stato delle entity, esiti della proposta).

Per i frame derivati da scelte [error] il test è superato solo se il sistema rifiuta l'operazione, mostra un messaggio esplicito e **lascia invariato** lo stato del database: un salvataggio parziale è una failure anche se il messaggio di errore è corretto. Ogni discrepanza tra comportamento atteso e osservato viene registrata come incident nel TIR.

## 5.2 Criteri relativi ai requisiti non funzionali

| Requisito | Criterio di superamento | Test case |
|---|---|---|
| RNF_A_1 Separazione dei permessi | Una richiesta con ruolo non autorizzato o su una risorsa altrui riceve una risposta di accesso negato e non modifica dati | TC_GM_2.1 a livello di sistema; controllo dei permessi per ruolo su tutti gli endpoint nei test di integrazione del livello Control (fase 5), progettati durante l’implementazione |
| RNF_A_2 Validazione degli input | Tutti i frame [error] su campi di input sono superati | Frame [error] di TC_GR_1, TC_GA_1, TC_GC_1 |
| RNF_U_1 Rapidità di inserimento | La richiesta abitativa si completa in al più 7 passaggi | TC_GR_1.8 |
| RNF_U_2 Chiarezza dei riscontri | Ogni creazione, invio, accettazione e rifiuto mostra una notifica esplicita dell'esito | TC_GR_1.8, TC_GA_1.7, TC_GM_1.10, TC_GM_2.7, TC_GM_2.8, TC_GM_2.9 |
| RNF_A_3 Conservazione dello storico | Nessun record viene cancellato fisicamente: le entity passano a uno stato finale | TC_GM_2.8, TC_GM_2.9 per richieste e proposte; per le convivenze copertura parziale: TC_GC_1.8 verifica solo la consultazione, perché la chiusura non rientra nei casi d'uso testati |
| RNF_P_1 Tempo di calcolo | La graduatoria è mostrata entro 10 secondi dal comando «Cerca Host idonei» in 5 esecuzioni su 5 | Frame validi di TC_GM_1 |
| RNF_IN_1 Formato di scambio dati | Il Modulo AI riceve una richiesta JSON conforme al contratto e la sua risposta viene convertita in un punteggio per ogni Host idoneo; una risposta malformata viene rifiutata senza registrare proposte | Frame validi e MA2 di TC_GM_1 (fase 6 di integrazione) |

## 5.3 Classificazione degli incident

| Gravità | Definizione |
|---|---|
| Bloccante | Impedisce l'esecuzione di altri test case (es. login non funzionante, database di test non raggiungibile) |
| Alta | Viola un requisito funzionale o un vincolo di dominio, o altera dati persistenti in modo errato |
| Media | Comportamento errato senza perdita o corruzione di dati (es. messaggio di errore assente o non pertinente) |
| Bassa | Difetto estetico o di testo che non compromette la funzionalità |

## 5.4 Criterio di completamento del testing

Il testing dei cinque casi d'uso si considera completato quando sono soddisfatte tutte le condizioni seguenti:

- tutti i 44 test case della sezione 9 sono stati eseguiti almeno una volta, cioè è stata raggiunta la copertura del 100% dei test frame;
- tutti i test case sono superati, compresi quelli derivati da scelte [error] e [single], dato che tutti i casi d'uso hanno priorità Alta;
- non risultano incident aperti di gravità bloccante, alta o media; eventuali incident di gravità bassa sono documentati nel TSR con la relativa pianificazione;
- i test case superati sono stati rieseguiti dopo l'ultima correzione, secondo le regole di regressione della sezione 7.2.
