package it.unisa.ineed.matching;

import java.util.List;

import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.Risposta;

/**
 * Interfaccia client HTTP/JSON verso il Modulo AI secondo l'ODD (CD_GestioneMatching).
 */
public interface ModuloAIClient {

    /**
     * Calcola il punteggio di compatibilità tra Host e Guest nell'intervallo [0.0, 1.0].
     *
     * @param elencoDomande elenco delle domande del questionario delle preferenze
     * @param risposteHost  risposte fornite dall'Host
     * @param risposteGuest risposte fornite dal Guest
     * @return punteggio di compatibilità in [0.0, 1.0]
     */
    Double calcolaCompatibilita(
            List<Domanda> elencoDomande,
            List<Risposta> risposteHost,
            List<Risposta> risposteGuest);
}
