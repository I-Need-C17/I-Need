package it.unisa.ineed.autenticazione;

import java.util.Objects;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import jakarta.validation.Valid;

/**
 * Control REST del sottosistema Autenticazione (RF_GU_3, RF_GU_4): espone login,
 * logout e utente corrente sotto {@code /api/v1/auth} e delega ogni elaborazione
 * ad AutenticazioneService (Façade).
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AutenticazioneControl {

    private final AutenticazioneService autenticazioneService;

    public AutenticazioneControl(AutenticazioneService autenticazioneService) {
        this.autenticazioneService = Objects.requireNonNull(autenticazioneService);
    }

    /** Accesso con email e password: 200 con token e utente, 401 con credenziali errate, 400 con campi mancanti. */
    @PostMapping("/login")
    public RispostaLoginDTO login(@Valid @RequestBody RichiestaLoginDTO richiesta) {
        String token = autenticazioneService.login(richiesta.email(), richiesta.password());
        UtenteRegistrato utente = autenticazioneService.getUtenteAutenticato(token);
        if (utente == null) {
            throw new BadCredentialsException(AutenticazioneService.CREDENZIALI_NON_VALIDE);
        }
        return new RispostaLoginDTO(token, RispostaLoginDTO.TIPO_BEARER, UtenteAutenticatoDTO.da(utente));
    }

    /** Uscita: revoca il token corrente. Richiede un token valido (altrimenti 401). */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        autenticazioneService.logout(FiltroAutenticazioneJwt.estraiToken(authorization));
        return ResponseEntity.noContent().build();
    }

    /** Utente autenticato, identificato dai dati persistiti: usato dal Client Layer per ripristinare la sessione. */
    @GetMapping("/utente")
    public UtenteAutenticatoDTO utenteAutenticato(@AuthenticationPrincipal UtenteRegistrato utente) {
        return UtenteAutenticatoDTO.da(utente);
    }
}
