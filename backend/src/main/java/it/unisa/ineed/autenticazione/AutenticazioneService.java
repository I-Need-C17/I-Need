package it.unisa.ineed.autenticazione;

import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

/**
 * Façade del sottosistema Autenticazione (ODD, CD_Autenticazione; SDD §3.2):
 * accesso e uscita degli utenti registrati, emissione e validazione del token
 * JWT, identificazione dell'utente e verifica del ruolo.
 *
 * <p>Le operazioni pubbliche hanno le firme del Class Diagram ODD. Il ruolo e
 * l'identità dell'utente sono sempre letti dai dati persistiti: il token porta
 * solo l'identificativo dell'utente e non è mai considerato fonte del ruolo.</p>
 */
@Service
@Transactional(readOnly = true)
public class AutenticazioneService {

    /** Messaggio unico per credenziali errate: non rivela se l'email esiste. */
    public static final String CREDENZIALI_NON_VALIDE = "Email o password non corretti.";

    static final String EMITTENTE = "ineed-backend";
    static final String CLAIM_RUOLO = "ruolo";

    private final UtenteRegistratoRepository utenteRegistratoRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConfigurazioneToken configurazioneToken;

    /**
     * Hash BCrypt generato una sola volta all'inizializzazione su un valore casuale
     * non associato a nessun utente reale: usato per uniformare i tempi di risposta
     * quando l'email non esiste, senza esporre un hash hardcoded.
     */
    private final String hashFittizio;

    /** Token revocati con logout: identificativo (jti) e scadenza, per la pulizia. */
    private final Map<String, Instant> tokenRevocati = new ConcurrentHashMap<>();

    public AutenticazioneService(UtenteRegistratoRepository utenteRegistratoRepository,
            PasswordEncoder passwordEncoder, ConfigurazioneToken configurazioneToken) {
        this.utenteRegistratoRepository = Objects.requireNonNull(utenteRegistratoRepository);
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder);
        this.configurazioneToken = Objects.requireNonNull(configurazioneToken);
        this.hashFittizio = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    /**
     * Verifica le credenziali di un account preconfigurato e restituisce un token JWT.
     *
     * @throws BadCredentialsException se email o password sono assenti o non corrispondono
     */
    public String login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new BadCredentialsException(CREDENZIALI_NON_VALIDE);
        }
        UtenteRegistrato utente = utenteRegistratoRepository.findByEmail(email.trim()).orElse(null);
        if (utente == null || utente.getPassword() == null) {
            passwordEncoder.matches(password, hashFittizio);
            throw new BadCredentialsException(CREDENZIALI_NON_VALIDE);
        }
        if (!passwordEncoder.matches(password, utente.getPassword()) || utente.getRuolo() == null) {
            throw new BadCredentialsException(CREDENZIALI_NON_VALIDE);
        }
        return generaToken(utente);
    }

    /** Revoca il token: da questo momento validaToken restituisce false. Un token non valido è ignorato. */
    public void logout(String token) {
        Claims claims = leggiClaims(token);
        if (claims == null || claims.getId() == null) {
            return;
        }
        Instant adesso = Instant.now();
        tokenRevocati.entrySet().removeIf(voce -> voce.getValue().isBefore(adesso));
        tokenRevocati.put(claims.getId(), claims.getExpiration().toInstant());
    }

    /** Emette un token firmato per l'utente, con identificativo univoco e scadenza. */
    public String generaToken(UtenteRegistrato u) {
        Objects.requireNonNull(u, "utente");
        if (u.getIdUtente() == null || u.getRuolo() == null) {
            throw new IllegalArgumentException("L'utente deve avere identificativo e ruolo.");
        }
        Instant emissione = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(EMITTENTE)
                .subject(u.getIdUtente())
                .claim(CLAIM_RUOLO, u.getRuolo().name())
                .issuedAt(Date.from(emissione))
                .expiration(Date.from(emissione.plus(configurazioneToken.getDurata())))
                .signWith(configurazioneToken.getChiave())
                .compact();
    }

    /** Indica se il token ha firma valida, è emesso dal backend, non è scaduto e non è stato revocato. */
    public Boolean validaToken(String token) {
        Claims claims = leggiClaims(token);
        return claims != null && claims.getId() != null && !tokenRevocati.containsKey(claims.getId());
    }

    /**
     * Restituisce l'utente persistito a cui appartiene il token, oppure null se il
     * token non è valido o l'utente non esiste più.
     */
    public UtenteRegistrato getUtenteAutenticato(String token) {
        if (!Boolean.TRUE.equals(validaToken(token))) {
            return null;
        }
        String idUtente = leggiClaims(token).getSubject();
        return idUtente == null ? null : utenteRegistratoRepository.findById(idUtente).orElse(null);
    }

    /** Indica se l'utente ha il ruolo indicato (RNF_A_1). */
    public Boolean verificaRuolo(UtenteRegistrato u, Ruolo ruolo) {
        return u != null && ruolo != null && ruolo == u.getRuolo();
    }

    private Claims leggiClaims(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            return Jwts.parser()
                    .verifyWith(configurazioneToken.getChiave())
                    .requireIssuer(EMITTENTE)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException tokenNonValido) {
            return null;
        }
    }
}
