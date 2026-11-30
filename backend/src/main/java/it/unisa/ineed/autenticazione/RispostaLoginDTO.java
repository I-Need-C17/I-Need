package it.unisa.ineed.autenticazione;

/** Risposta di login: token da inviare nell'header Authorization e utente autenticato. */
public record RispostaLoginDTO(String token, String tipo, UtenteAutenticatoDTO utente) {

    public static final String TIPO_BEARER = "Bearer";
}
