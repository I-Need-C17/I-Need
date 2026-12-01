package it.unisa.ineed.autenticazione;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeParseException;

import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Parametri di firma e durata dei token JWT del sottosistema Autenticazione.
 *
 * <p>La chiave deriva dalla proprietà {@code ineed.jwt.secret} (variabile
 * {@code JWT_SECRET}, obbligatoria nel deployment Docker Compose). Se la
 * proprietà manca o non è risolta, come nei test automatici e nell'avvio locale
 * senza {@code .env}, si usa una chiave casuale valida solo per il processo
 * corrente: i token non sopravvivono al riavvio. Una chiave presente ma più
 * corta di 256 bit è rifiutata all'avvio.</p>
 */
@Component
public class ConfigurazioneToken {

    static final String PROPRIETA_SEGRETO = "ineed.jwt.secret";
    static final String PROPRIETA_DURATA = "ineed.jwt.durata";
    static final Duration DURATA_PREDEFINITA = Duration.ofHours(8);
    static final int LUNGHEZZA_MINIMA_BYTE = 32;

    private static final Logger LOG = LoggerFactory.getLogger(ConfigurazioneToken.class);

    private final SecretKey chiave;
    private final Duration durata;

    @Autowired
    public ConfigurazioneToken(Environment environment) {
        this(leggi(environment, PROPRIETA_SEGRETO), leggiDurata(environment));
    }

    ConfigurazioneToken(String segreto, Duration durata) {
        if (segreto == null || segreto.isBlank()) {
            LOG.warn("{} non impostata: uso una chiave casuale valida solo per questa esecuzione.", PROPRIETA_SEGRETO);
            this.chiave = Jwts.SIG.HS256.key().build();
        } else {
            byte[] byteChiave = segreto.getBytes(StandardCharsets.UTF_8);
            if (byteChiave.length < LUNGHEZZA_MINIMA_BYTE) {
                throw new IllegalStateException(PROPRIETA_SEGRETO + " deve contenere almeno "
                        + LUNGHEZZA_MINIMA_BYTE + " byte (256 bit).");
            }
            this.chiave = Keys.hmacShaKeyFor(byteChiave);
        }
        if (durata == null || durata.isNegative() || durata.isZero()) {
            throw new IllegalStateException(PROPRIETA_DURATA + " deve essere una durata positiva.");
        }
        this.durata = durata;
    }

    /** Chiave HMAC usata per firmare e verificare i token. */
    public SecretKey getChiave() {
        return chiave;
    }

    /** Durata di validità di un token dall'emissione. */
    public Duration getDurata() {
        return durata;
    }

    /** Valore della proprietà, o null se assente o con segnaposto non risolto (es. variabile non definita). */
    private static String leggi(Environment environment, String proprieta) {
        try {
            String valore = environment.getProperty(proprieta);
            return valore == null || valore.startsWith("${") ? null : valore;
        } catch (IllegalArgumentException segnapostoNonRisolto) {
            return null;
        }
    }

    /** Durata in formato ISO-8601 (es. PT8H); predefinita se la proprietà non è impostata. */
    private static Duration leggiDurata(Environment environment) {
        String valore = leggi(environment, PROPRIETA_DURATA);
        if (valore == null || valore.isBlank()) {
            return DURATA_PREDEFINITA;
        }
        try {
            return Duration.parse(valore.trim());
        } catch (DateTimeParseException formatoNonValido) {
            throw new IllegalStateException(PROPRIETA_DURATA + " deve essere una durata ISO-8601, es. PT8H.",
                    formatoNonValido);
        }
    }
}
