package it.unisa.ineed.autenticazione;

import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/** Dati essenziali dell'utente autenticato restituiti al Client Layer (senza password). */
public record UtenteAutenticatoDTO(String idUtente, String nome, String cognome, String email, String ruolo) {

    public static UtenteAutenticatoDTO da(UtenteRegistrato utente) {
        return new UtenteAutenticatoDTO(utente.getIdUtente(), utente.getNome(), utente.getCognome(),
                utente.getEmail(), utente.getRuolo() == null ? null : utente.getRuolo().name());
    }
}
