package it.unisa.ineed.config;

import java.io.IOException;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Risposte JSON di Spring Security: 401 per richieste senza token o con token
 * non valido, 403 per accessi non consentiti al ruolo dell'utente (RNF_A_1).
 */
public class GestoreRisposteSicurezza implements AuthenticationEntryPoint, AccessDeniedHandler {

    public static final String MESSAGGIO_NON_AUTENTICATO = "Autenticazione richiesta: effettuare l'accesso.";
    public static final String MESSAGGIO_ACCESSO_NEGATO = "Operazione non consentita per il tuo ruolo.";

    private final ObjectMapper objectMapper;

    public GestoreRisposteSicurezza(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper);
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException eccezione) throws IOException {
        scrivi(request, response, HttpStatus.UNAUTHORIZED, MESSAGGIO_NON_AUTENTICATO);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException eccezione) throws IOException {
        scrivi(request, response, HttpStatus.FORBIDDEN, MESSAGGIO_ACCESSO_NEGATO);
    }

    private void scrivi(HttpServletRequest request, HttpServletResponse response, HttpStatus stato, String messaggio)
            throws IOException {
        response.setStatus(stato.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(),
                RispostaErroreDTO.di(stato.value(), stato.getReasonPhrase(), messaggio, request.getRequestURI()));
    }
}
