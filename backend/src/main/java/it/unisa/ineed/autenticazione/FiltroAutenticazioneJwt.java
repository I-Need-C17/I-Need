package it.unisa.ineed.autenticazione;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Autenticazione stateless (SDD §3.3): legge il token JWT dall'header
 * {@code Authorization: Bearer <token>} e, se AutenticazioneService lo
 * riconosce, registra nel contesto di sicurezza l'utente persistito con
 * l'autorità {@code ROLE_<ruolo>}. Senza token valido la richiesta prosegue
 * come anonima e Spring Security risponde 401 sugli endpoint protetti.
 */
public class FiltroAutenticazioneJwt extends OncePerRequestFilter {

    static final String PREFISSO_BEARER = "Bearer ";

    private final AutenticazioneService autenticazioneService;

    public FiltroAutenticazioneJwt(AutenticazioneService autenticazioneService) {
        this.autenticazioneService = Objects.requireNonNull(autenticazioneService);
    }

    /** Estrae il token dall'header Authorization, o null se assente o non di tipo Bearer. */
    public static String estraiToken(String headerAuthorization) {
        if (headerAuthorization == null || !headerAuthorization.startsWith(PREFISSO_BEARER)) {
            return null;
        }
        String token = headerAuthorization.substring(PREFISSO_BEARER.length()).trim();
        return token.isEmpty() ? null : token;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = estraiToken(request.getHeader(HttpHeaders.AUTHORIZATION));
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UtenteRegistrato utente = autenticazioneService.getUtenteAutenticato(token);
            if (utente != null && utente.getRuolo() != null) {
                UsernamePasswordAuthenticationToken autenticazione = new UsernamePasswordAuthenticationToken(
                        utente, token, List.of(new SimpleGrantedAuthority("ROLE_" + utente.getRuolo().name())));
                SecurityContextHolder.getContext().setAuthentication(autenticazione);
            }
        }
        filterChain.doFilter(request, response);
    }
}
