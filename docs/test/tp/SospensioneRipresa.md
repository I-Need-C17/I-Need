# 7 Sospensione e ripresa

## 7.1 Criteri di sospensione

L'esecuzione dei test viene sospesa, del tutto o in parte, al verificarsi di una delle condizioni seguenti:

- **Failure bloccante sull'autenticazione** (login, emissione o validazione del JWT, verifica del ruolo): si sospendono tutti i test di integrazione del livello Control e tutti i test di sistema, perché ogni caso d'uso richiede un utente autenticato.
- **Ambiente di test non disponibile**: database di test non raggiungibile, container non avviabili, script di popolamento che fallisce
- **Modulo AI non funzionante nella fase 6**: si sospendono solo i frame validi di TC_GM_1 e i test di TC_GM_2 che dipendono da una proposta creata tramite il sistema; le altre suite proseguono e TC_GM_1 può continuare a livello di Service con lo stub.
- **Tasso di failure elevato**: se in una suite fallisce più del 30% dei test case previsti dalla suite, quella suite viene sospesa, perché è probabile un fault comune che rende inutili le esecuzioni successive.

## 7.2 Criteri di ripresa e regressione

I test riprendono quando la causa della sospensione è stata rimossa e la correzione è stata documentata nel sistema di tracciamento degli incident. Alla ripresa si eseguono:

- il test case che ha provocato la failure, per confermare la correzione;
- l'intera suite del caso d'uso coinvolto;
- le suite degli altri casi d'uso che usano la componente modificata, individuate tramite la tabella delle dipendenze tra Service e repository dell'SDD (regression testing).
