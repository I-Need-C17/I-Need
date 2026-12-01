package it.unisa.ineed.config;

import java.time.Instant;

/**
 * Corpo JSON comune delle risposte di errore delle API: lo stato HTTP, una
 * descrizione breve e il messaggio da mostrare nell'area messaggi del Client
 * Layer (RNF_U_2).
 */
public record RispostaErroreDTO(int stato, String errore, String messaggio, String percorso, Instant istante) {

    public static RispostaErroreDTO di(int stato, String errore, String messaggio, String percorso) {
        return new RispostaErroreDTO(stato, errore, messaggio, percorso, Instant.now());
    }
}
