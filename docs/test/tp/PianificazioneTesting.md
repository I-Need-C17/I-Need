# 10 Pianificazione del testing

## 10.1 Ruoli e responsabilità

Per aumentare la probabilità di trovare failure, ogni suite è assegnata a un Team Member diverso dall'autore del caso d'uso nel RAD. Il membro assegnato è responsabile della suite: verifica che i test automatizzati seguano schede, flussi e oracoli della TCS e controlla esiti ed evidenze del collaudo. I Project Manager supervisionano l'avanzamento e approvano il Test Summary Report.

L'esecuzione dei test di sistema è automatizzata (Selenium WebDriver, script `test-env/collaudo.sh`) e può essere avviata da un solo Team Member per tutte le suite, con gli esiti e le evidenze raccolti in un'unica cartella per ogni esecuzione. L'indipendenza è garantita dal fatto che gli oracoli sono quelli della TCS e che esiti ed evidenze di ogni suite sono controllati dal membro assegnato.

| Membro | Autore nel RAD | Suite assegnate | Altre responsabilità |
|---|---|---|---|
| Matteo Marotta (MM) | UC_GR_1 | TC_GA_1 | Script di popolamento del database di test |
| Emanuele Pagano (EP) | UC_GA_1 | TC_GR_1 | Configurazione dell'ambiente Docker di test |
| Jean Claude Coppola (JCC) | UC_GC_1 | TC_GM_2 | Test del livello Control con MockMvc |
| Luigi Barberio (LB) | UC_GM_1 | TC_GC_1 | Test Summary Report |
| Luca Natale (LN) | UC_GM_2 | TC_GM_1 | Stub di ModuloAIClient e integrazione del Modulo AI |
| Choaib Goumri (CG), Salvatore Di Martino (SDM) | — | — | Supervisione, revisione del Test Plan e approvazione dei report |
