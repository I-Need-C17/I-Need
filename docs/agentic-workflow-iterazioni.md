# I-Need - Guida operativa

## Flusso normale

1. Un PM o TM con Write crea una Issue usando il template Task per agente, assegna i responsabili e applica `fase:piano`.
2. Il Pianificatore pubblica il piano. Un collaboratore Write lo verifica; se va bene applica `fase:implementazione` (questa label è l'autorizzazione). Non serve un commento aggiuntivo.
3. L'Implementatore pubblica il codice su un branch del task e apre una Draft PR con gli stessi assegnatari della Issue. Il runner verifica l'ambito prima della pubblicazione; la CI verifica il codice.
4. Applicare `fase:test` alla PR. Il Tester indipendente aggiunge o aggiorna i test, li fa eseguire dalla CI ordinaria e attende il risultato. Il recap riporta gli esiti reali, i conteggi ed eventuali errori; se la CI ordinaria fallisce la fase non è superata. Se non servono modifiche, riusa una CI ordinaria valida del commit corrente oppure la avvia se assente, senza produrre commit fittizi. Una precedente run `CI-EXTENDED` o la CI finale su merge ref non sostituisce l'esito ordinario del Tester, che seleziona solo push e dispatch ordinari. I test e gli helper Python risiedono in `ai-service/tests/`.
5. Verificare il commento CI aggiornato nella PR, i dettagli in Actions e i Test Frame. La CI ordinaria parte sui push manuali e dopo ogni commit dell'agente, senza avvio duplicato su apertura o sincronizzazione PR. Se non parte, usare Actions > CI > Run workflow selezionando il branch della PR.
6. Selezionare Ready for review una sola volta. Il Revisore parte automaticamente anche all'apertura di una PR direttamente Ready e dopo un nuovo commit su una PR non Draft. Il Revisore AI pubblica rilievi e suggerimenti consultivi, con commit, contesto e stato CI.
7. Una persona con Write non coinvolta nel task verifica i risultati, risolve eventuali rilievi reali e approva la PR. La review umana invia la CI finale sul merge proposto: attendere repository-checks verde, quindi effettuare il merge manuale. Il check di una CI avviata via workflow_dispatch da solo non soddisfa il Ruleset.

## Se qualcosa non va

Per ripianificare, l'agente riceve il testo della Issue, l'ultimo piano, la richiesta attuale e la discussione cronologica, entro il limite del contesto disponibile. Non usa soltanto l'ultimo commento.

Usare un commento nella conversazione della Issue o della PR:

| Dove | Commento | Effetto |
| --- | --- | --- |
| Issue | `AGENTE PIANO:` + spiegazione | Nuovo piano |
| PR | `AGENTE CORREGGI:` + problema da risolvere | Correzione sul branch della stessa PR |
| PR | `AGENTE TEST:` | Nuova sessione Tester |


Anche rimuovere e riapplicare la label della fase avvia un nuovo run. Non serve una label aggiuntiva, un particolare assegnatario o un commento di autorizzazione. Tester, Revisore e Correttore possono essere usati anche su PR manuali interne. Non occorre convertire la PR in Draft e poi Ready per ogni correzione: una nuova modifica rende comunque obsolete le approvazioni precedenti. Se l'aggiornamento del piano non produce un commit, chiedere comunque una nuova review umana sul nuovo ambito. Non avviare più agenti sulla stessa PR contemporaneamente; i run sono serializzati.

Per modifiche al requisito, aggiornare la Issue e richiedere un nuovo piano. Prima della PR si approva con fase:implementazione; se esiste già una PR, un collaboratore Write approva il piano nuovo con il commento AGENTE CORREGGI: seguito da una riga `PIANO APPROVATO: 123456` (sostituire il numero con l'ID del commento del piano, visibile nel link `#issuecomment-...`) e la descrizione della modifica. Il runner verifica che il piano sia quello più recente e aggiorna il riferimento nella PR dopo la pubblicazione. Se il cambiamento è fuori dall'obiettivo originario, creare un nuovo task. Se esiste un branch senza PR perché la creazione automatica è stata negata, aprire manualmente una Draft PR verso main con Closes #N.

Un errore di autenticazione Copilot, di GitHub o di disponibilità delle dipendenze non dimostra un difetto nel codice. Consultare il run in Actions e rilanciare la fase solo dopo aver risolto l'errore. Non usare bypass amministrativi per eludere test o review.

## Sviluppo manuale

È sempre possibile lavorare senza agenti: branch per task, PR collegata alla Issue, CI verde, verifica dei Test Frame e review umana indipendente. Gli agenti restano strumenti di supporto. Per i commit generati, la Git History mostra il bot come autore, Copilot come coautore e il richiedente nel titolo, con responsabili e URL del run nel messaggio. I contributi manuali risultano invece attribuiti ai membri che li hanno realmente effettuati. La coautorialità umana è automatica: l'assegnatario della Issue collegata (o della PR manuale senza Issue) che avvia implementazione, test o correzione viene aggiunto al commit generato con email noreply GitHub. Non serve alcun commento aggiuntivo. Avviare la fase come assegnatario implica aver contribuito al task; tutti gli altri assegnatari restano indicati come responsabili, non come coautori. Nessuna attribuzione automatica per chi avvia la fase senza essere assegnatario. I cambi a dipendenze, configurazione, modelli e workflow sono umani e tracciati.

## Requisiti tecnici

Usare il secret COPILOT_GITHUB_TOKEN già configurato; non aggiungere token Claude o servizi a pagamento. La CI ordinaria esegue build, test e coverage di Java/Spring Boot, React e Python/FastAPI, il test d'integrazione PostgreSQL e i controlli strutturali. Usa cache delle dipendenze e PyTorch CPU; i test ordinari AI non scaricano né caricano il modello. L'avvio dello stack Compose, l'inferenza reale e la verifica della cache `hf_model_cache` sono eseguiti localmente dai Team Member quando pertinenti alle modifiche, prima del push, con comandi ed esiti documentati nella PR. La CI non scarica né carica il modello NLP. Le verifiche locali non sostituiscono l'esito CI del Tester né i test di sistema e prestazione previsti dal TP e dalla TCS. Il workflow SonarQube Cloud separato parte dopo una CI ordinaria riuscita su `push` o `workflow_dispatch` (titolo `CI / ...`, inclusi i commit agentici, escluse le precedenti run `CI-EXTENDED` e la CI finale su review), scarica i report da quella stessa run e analizza lo stesso SHA senza rieseguire i test. Configurare il secret repository `SONAR_TOKEN` e le variabili `SONAR_PROJECT_KEY` e `SONAR_ORGANIZATION`; l'esito informativo non è parte del check obbligatorio `repository-checks`. Nessun token Copilot è passato al codice applicativo. I workflow agentici utilizzano una versione approvata della configurazione da main; la CI ordinaria verifica il commit del branch e, alla review, il merge proposto. Non occorre un nuovo token GitHub.

## Controllo coerenza prima del codice

Il Pianificatore verifica UC, Sequence Diagram, Class Diagram ristrutturato, Class Diagram ODD, contratti, Category Partition e Test Frame nella pianificazione normale. Il team corregge le incoerenze dei modelli e richiede il piano aggiornato con AGENTE PIANO: prima di applicare fase:implementazione.

## Attività documentali e bootstrap

Usare un task manuale senza label di fase per caricare Category Partition, Test Frame, Test Case, modelli o configurazioni. Le PR manuali seguono CI e review umana. I PM gestiscono ODD e diagrammi; i TM le specifiche di testing. Il bootstrap umano introduce manifest, lockfile, configurazioni e dipendenze concordate; il codice applicativo e i test possono poi usare i ruoli agentici. Non inizializzare funzionalità di dominio durante il bootstrap.

SonarQube Cloud: creare un progetto dedicato e configurare in **Settings > Secrets and variables > Actions** il secret `SONAR_TOKEN` e le variabili `SONAR_PROJECT_KEY` e `SONAR_ORGANIZATION`; `SONAR_HOST_URL` è facoltativa, con default `https://sonarcloud.io`. Dopo averli configurati, avviare una CI ordinaria (push o dispatch) dopo il merge del workflow in `main`. I report importati sono JaCoCo XML (`backend/target/site/jacoco/jacoco.xml`), LCOV (`frontend/coverage/lcov.info`) e Coverage XML (`ai-service/coverage.xml`); il backend fornisce inoltre il bytecode generato dalla stessa build. Un errore di analisi o un Quality Gate negativo è visibile nel workflow SonarQube Cloud, separato da `repository-checks`; il Quality Gate resta informativo. La decorazione delle PR dipende dal collegamento GitHub e dal piano adottato. Non utilizzare credenziali o identificativi di altri progetti.
