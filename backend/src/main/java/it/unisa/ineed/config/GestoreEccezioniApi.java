package it.unisa.ineed.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;
import it.unisa.ineed.abitazione.AlloggioGiaRegistratoException;
import it.unisa.ineed.abitazione.DatiAlloggioNonValidiException;
import it.unisa.ineed.convivenza.CriteriConvivenzaNonValidiException;
import it.unisa.ineed.matching.ModuloAIException;

/**
 * Traduzione comune delle eccezioni dei Control in risposte JSON
 * {@link RispostaErroreDTO}, così che i cinque UC non duplichino la gestione
 * degli errori. I Service segnalano un accesso non consentito al ruolo o una
 * risorsa di cui l'utente non è titolare con {@link AccessDeniedException} (403).
 */
@RestControllerAdvice
public class GestoreEccezioniApi {

    public static final String MESSAGGIO_RICHIESTA_NON_VALIDA = "Richiesta non valida.";
    public static final String MESSAGGIO_ERRORE_TECNICO =
            "Si è verificato un errore tecnico: impossibile completare l'operazione. Riprova più tardi.";

    private static final Logger LOG = LoggerFactory.getLogger(GestoreEccezioniApi.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RispostaErroreDTO> datiNonValidi(MethodArgumentNotValidException eccezione,
            HttpServletRequest request) {
        var errori = eccezione.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .distinct()
                .toList();
        String messaggio = isRegistrazioneAlloggio(request)
                ? String.join(" ", errori)
                : errori.stream().findFirst().orElse(MESSAGGIO_RICHIESTA_NON_VALIDA);
        return risposta(HttpStatus.BAD_REQUEST, messaggio, request);
    }

    @ExceptionHandler(DatiAlloggioNonValidiException.class)
    public ResponseEntity<RispostaErroreDTO> datiAlloggioNonValidi(
            DatiAlloggioNonValidiException eccezione, HttpServletRequest request) {
        return risposta(HttpStatus.BAD_REQUEST, eccezione.getMessage(), request);
    }

    @ExceptionHandler(CriteriConvivenzaNonValidiException.class)
    public ResponseEntity<RispostaErroreDTO> criteriConvivenzaNonValidi(
            CriteriConvivenzaNonValidiException eccezione, HttpServletRequest request) {
        return risposta(HttpStatus.BAD_REQUEST, eccezione.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RispostaErroreDTO> corpoNonLeggibile(HttpServletRequest request) {
        return risposta(HttpStatus.BAD_REQUEST, MESSAGGIO_RICHIESTA_NON_VALIDA, request);
    }

    @ExceptionHandler(AlloggioGiaRegistratoException.class)
    public ResponseEntity<RispostaErroreDTO> alloggioGiaRegistrato(
            AlloggioGiaRegistratoException eccezione, HttpServletRequest request) {
        return risposta(HttpStatus.CONFLICT, eccezione.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<RispostaErroreDTO> nonAutenticato(AuthenticationException eccezione,
            HttpServletRequest request) {
        String messaggio = eccezione.getMessage() == null
                ? GestoreRisposteSicurezza.MESSAGGIO_NON_AUTENTICATO : eccezione.getMessage();
        return risposta(HttpStatus.UNAUTHORIZED, messaggio, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<RispostaErroreDTO> accessoNegato(HttpServletRequest request) {
        return risposta(HttpStatus.FORBIDDEN, GestoreRisposteSicurezza.MESSAGGIO_ACCESSO_NEGATO, request);
    }

    @ExceptionHandler(ModuloAIException.class)
    public ResponseEntity<RispostaErroreDTO> erroreModuloAI(ModuloAIException eccezione,
            HttpServletRequest request) {
        return risposta(HttpStatus.SERVICE_UNAVAILABLE,
                "Impossibile calcolare la compatibilità. Riprova più tardi.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RispostaErroreDTO> errore(Exception eccezione, HttpServletRequest request) {
        if (eccezione instanceof ErrorResponse rispostaMvc) {
            HttpStatusCode stato = rispostaMvc.getStatusCode();
            String dettaglio = rispostaMvc.getBody().getDetail();
            boolean dettaglioConvivenzaNonTrovata = isConvivenze(request)
                    && stato.value() == HttpStatus.NOT_FOUND.value();
            String messaggio;
            if (dettaglio != null && !dettaglio.isBlank()
                    && (isMatching(request) || dettaglioConvivenzaNonTrovata)) {
                messaggio = dettaglio;
            } else {
                messaggio = stato.is5xxServerError()
                        ? MESSAGGIO_ERRORE_TECNICO
                        : MESSAGGIO_RICHIESTA_NON_VALIDA;
            }
            return risposta(HttpStatus.valueOf(stato.value()), messaggio, request);
        }
        LOG.error("Errore non gestito su {}", request.getRequestURI(), eccezione);
        return risposta(HttpStatus.INTERNAL_SERVER_ERROR, MESSAGGIO_ERRORE_TECNICO, request);
    }

    private static ResponseEntity<RispostaErroreDTO> risposta(HttpStatus stato, String messaggio,
            HttpServletRequest request) {
        return ResponseEntity.status(stato)
                .body(RispostaErroreDTO.di(stato.value(), stato.getReasonPhrase(), messaggio, request.getRequestURI()));
    }

    private static boolean isRegistrazioneAlloggio(HttpServletRequest request) {
        return "/api/v1/abitazione".equals(request.getServletPath());
    }

    private static boolean isMatching(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (eUnPercorsoMatching(uri)) {
            return true;
        }
        String servletPath = request.getServletPath();
        return eUnPercorsoMatching(servletPath);
    }

    private static boolean isConvivenze(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (eUnPercorsoConvivenze(uri)) {
            return true;
        }
        return eUnPercorsoConvivenze(request.getServletPath());
    }

    private static boolean eUnPercorsoConvivenze(String percorso) {
        return percorso != null
                && (percorso.equals("/api/v1/convivenze")
                        || percorso.startsWith("/api/v1/convivenze/"));
    }

    private static boolean eUnPercorsoMatching(String percorso) {
        return percorso != null
                && (percorso.equals("/api/v1/matching")
                        || percorso.startsWith("/api/v1/matching/"));
    }
}
