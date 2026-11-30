package it.unisa.ineed.autenticazione;

import java.util.Objects;

import org.springframework.security.access.AccessDeniedException;

import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

/**
 * Controlli di accesso comuni per i Service dei cinque UC (RNF_A_1, DG_2).
 *
 * <p>Il ruolo si dichiara sul Control con {@code @PreAuthorize}. Nei Service,
 * che secondo l'ODD applicano il controllo per ruolo, si verificano qui ruolo e
 * titolarità della risorsa, per esempio la proposta del Convivente o l'alloggio
 * dell'Host. In caso di esito negativo viene sollevata
 * {@link AccessDeniedException}, che le API traducono in 403 con il messaggio
 * comune.</p>
 */
public final class ControlliAccesso {

    private ControlliAccesso() {
    }

    /** Richiede che l'utente abbia il ruolo indicato, verificato tramite AutenticazioneService (Façade). */
    public static void richiediRuolo(AutenticazioneService autenticazioneService, UtenteRegistrato utente,
            Ruolo ruolo) {
        Objects.requireNonNull(autenticazioneService, "autenticazioneService");
        if (!Boolean.TRUE.equals(autenticazioneService.verificaRuolo(utente, ruolo))) {
            throw new AccessDeniedException("Ruolo richiesto: " + ruolo);
        }
    }

    /** Richiede che l'utente sia il titolare della risorsa (stesso idUtente). */
    public static void richiediTitolarita(UtenteRegistrato utente, UtenteRegistrato titolare) {
        if (!eTitolare(utente, titolare)) {
            throw new AccessDeniedException("L'utente non è titolare della risorsa.");
        }
    }

    /** Indica se l'utente è il titolare della risorsa (stesso idUtente, entrambi presenti). */
    public static boolean eTitolare(UtenteRegistrato utente, UtenteRegistrato titolare) {
        return utente != null && titolare != null && utente.getIdUtente() != null
                && utente.getIdUtente().equals(titolare.getIdUtente());
    }
}
