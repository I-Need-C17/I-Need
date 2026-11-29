# 2 Relazione con altri documenti

Il Test Plan è costruito a partire dai documenti prodotti nelle fasi precedenti: il RAD fornisce i casi d'uso da verificare nel test di sistema, l'SDD la decomposizione in sottosistemi che guida il test di integrazione, l'ODD le classi, gli attributi e i metodi su cui si definiscono parametri e categorie.

## 2.1 Relazione con il RAD

Dal RAD si ricavano le funzionalità da testare (casi d'uso e requisiti funzionali), gli scenari usati come dati di test concreti, i requisiti non funzionali da verificare e gli statechart che definiscono le transizioni di stato attese. Ogni test case è legato a un caso d'uso e ai requisiti che questo include.

| Caso d'uso | Scenari | Requisiti funzionali | Requisiti non funzionali | Suite |
|---|---|---|---|---|
| UC_GR_1 Presentazione richiesta abitativa | SC_GR_1, SC_GR_2 | RF_GR_1 | RNF_U_1, RNF_U_2, RNF_A_1, RNF_A_2, RNF_A_3 | TC_GR_1 |
| UC_GA_1 Registrazione alloggio | SC_GA_1, SC_GA_2 | RF_GA_1 | RNF_U_2, RNF_A_1, RNF_A_2 | TC_GA_1 |
| UC_GM_1 Avvio proposta di abbinamento | SC_GM_1, SC_GM_2 | RF_GM_1, RF_GM_2, RF_GM_3 | RNF_U_2, RNF_A_1, RNF_P_1, RNF_IN_1, RNF_I_2 | TC_GM_1 |
| UC_GM_2 Risposta alla proposta di abbinamento | SC_GM_3, SC_GM_4 | RF_GM_5, RF_GM_6, RF_GM_7, RF_GM_9 | RNF_U_2, RNF_A_1, RNF_A_3 | TC_GM_2 |
| UC_GC_1 Consultazione stato convivenze | SC_GC_1, SC_GC_2 | RF_GC_2 | RNF_U_2, RNF_A_1, RNF_A_3 | TC_GC_1 |

## 2.2 Relazione con l'SDD

L'SDD determina la strategia di integrazione (sezione 6.3) e l'ordine in cui le componenti vengono aggiunte. La tabella delle dipendenze tra Service e repository dell'SDD indica quali componenti devono essere presenti, o sostituite da stub, quando si testa ciascun Service.

Dal mapping hardware/software dell'SDD derivano invece i materiali di testing (sezione 8): l'ambiente di test replica i quattro container Docker previsti in produzione (frontend Nginx, backend Spring Boot, Modulo AI FastAPI, database PostgreSQL).

## 2.3 Relazione con l'ODD

Il Class Diagram ristrutturato dell'ODD, organizzato per sottosistema, è la fonte dei parametri del Category Partition: i campi dei moduli corrispondono agli attributi delle entity e le operazioni testate corrispondono ai metodi pubblici dei Service. La tabella seguente riporta, per ogni caso d'uso, gli attributi e i metodi da cui derivano le categorie.

| Suite | Parametro / oggetto d'ambiente | Attributo nel Class Diagram ristrutturato | Metodo del Service |
|---|---|---|---|
| TC_GR_1 | Città, zona | AreaGeografica.citta, AreaGeografica.zona | RichiestaAbitativaService.verificaDati(area, dataInizio, dataFine) |
| TC_GR_1 | Date di permanenza | RichiestaAbitativa.dataInizioPermanenza, dataFinePermanenza | verificaDati(…), registra(r) |
| TC_GR_1 | Impegni del Guest | RichiestaAbitativa.stato, PropostaAbbinamento.stato, Convivenza.stato | puoPresentareRichiesta(guest) |
| TC_GA_1 | Indirizzo, tipologia, area, date | Alloggio.indirizzo, tipologia, areaGeografica, dataInizioDisponibilita, dataFineDisponibilita | AlloggioService.verificaDatiAlloggio(…), registraAlloggio(a) |
| TC_GA_1 | Alloggio già registrato | UtenteRegistrato.alloggio (associazione 0..1) | AlloggioService.recuperaAlloggio(host) |
| TC_GM_1 | Richiesta selezionata | RichiestaAbitativa.stato | MatchingService.avviaRicercaHost(r) |
| TC_GM_1 | Host idonei, copertura del periodo | Alloggio.areaGeografica, dataInizioDisponibilita, dataFineDisponibilita | corrispondenzaArea(…), AlloggioService.coprePeriodo(a, inizio, fine) |
| TC_GM_1 | Impegni di Host e Guest | PropostaAbbinamento.stato, Convivenza.stato | verificaAssenzaImpegni(…), PropostaAbbinamentoService.verificaDisponibilitaParti(…) |
| TC_GM_1 | Invio della proposta | PropostaAbbinamento.host, richiesta, operator, stato, esitoHost, esitoGuest | PropostaAbbinamentoService.registraProposta(p) |
| TC_GM_1 | Punteggio di compatibilità | Domanda, Risposta, QuestionarioPreferenze | ModuloAIClient.calcolaCompatibilita(…), ordinaPerPunteggioDecrescente(…) |
| TC_GM_2 | Convivente, stato ed esiti della proposta | UtenteRegistrato.ruolo, PropostaAbbinamento.stato, esitoHost, esitoGuest | verificaPuoRispondere(p, c), accetta(p, c), rifiuta(p, c), accettataDaEntrambi(p), avviaConvivenza(p), RichiestaAbitativaService.segnaAbbinata(r) |
| TC_GC_1 | Filtri dell'elenco | Convivenza.stato, dataInizio, dataFinePrevista, host, guest | ConvivenzaService.recuperaConvivenze(), verificaCriteri(…), filtraConvivenze(…), recuperaDettaglio(codice) |

I design pattern dell'ODD influenzano direttamente l'approccio. Con il pattern **Façade** ogni sottosistema si testa attraverso il proprio Service, che diventa il punto di aggancio dei driver. Con il pattern **Adapter** il Modulo AI è raggiungibile solo tramite l'interfaccia **ModuloAIClient**, realizzata da

**ModuloAIAdapter**: questa interfaccia è il punto naturale in cui sostituire il servizio esterno con uno stub.

## 2.4 Convenzioni di tracciabilità

Ogni suite prende il nome dal caso d'uso (TC_GR_1, TC_GA_1, TC_GM_1, TC_GM_2, TC_GC_1) e ogni test case è numerato progressivamente all'interno della suite (es. TC_GR_1.4). A ogni scelta del Category Partition è assegnato un codice di due lettere e un numero; il frame di un test case è la sequenza dei codici delle scelte, per esempio TC_GR_1.8 [SG1-CO1-PE1-ST1-AF1]. Per i frame derivati da scelte [error] e [single] si riporta solo il codice della scelta, perché le scelte [single] vengono combinate una sola volta con una combinazione valida delle altre categorie, mentre le scelte [error] vengono isolate fissando valori validi di default sugli altri parametri. Gli stessi codici saranno usati nella TCS, nel TIR e nel TSR.
