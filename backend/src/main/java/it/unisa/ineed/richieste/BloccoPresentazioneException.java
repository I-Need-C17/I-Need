package it.unisa.ineed.richieste;

/** Segnala una condizione di presentabilità che impedisce la registrazione. */
public class BloccoPresentazioneException extends RuntimeException {

    public BloccoPresentazioneException(String message) {
        super(message);
    }
}
