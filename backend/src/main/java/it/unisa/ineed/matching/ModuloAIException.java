package it.unisa.ineed.matching;

/**
 * Eccezione sollevata quando l'invocazione del Modulo AI fallisce o produce una risposta non valida.
 */
public class ModuloAIException extends RuntimeException {

    public ModuloAIException(String message) {
        super(message);
    }

    public ModuloAIException(String message, Throwable cause) {
        super(message, cause);
    }
}
