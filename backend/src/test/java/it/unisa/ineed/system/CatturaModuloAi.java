package it.unisa.ineed.system;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * Accesso agli scambi registrati dall'intermediario tra backend e Modulo AI reale
 * (test-env/ai-intermediario, compose.test.yml). Serve a verificare l'oracolo di
 * TC_GM_1.10 sul formato di scambio dati (RNF_IN_1) e a salvarlo tra le evidenze.
 */
final class CatturaModuloAi {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final URI indirizzo;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();

    CatturaModuloAi(String urlBase) {
        this.indirizzo = URI.create(urlBase + "/cattura");
    }

    /** Cancella gli scambi registrati, così che restino solo quelli del test in corso. */
    void azzera() {
        invia(HttpRequest.newBuilder(indirizzo).timeout(TIMEOUT).DELETE().build());
    }

    /** Scambi registrati, ciascuno con percorso, richiesta, stato e risposta. */
    List<JsonNode> scambi() {
        String corpo = invia(HttpRequest.newBuilder(indirizzo).timeout(TIMEOUT).GET().build());
        try {
            List<JsonNode> elenco = new ArrayList<>();
            JSON.readTree(corpo).forEach(elenco::add);
            return elenco;
        } catch (IOException errore) {
            throw new IllegalStateException("Risposta dell'intermediario non leggibile: " + corpo, errore);
        }
    }

    /** Salva gli scambi come evidenza JSON. */
    static void salva(List<JsonNode> scambi, Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, JSON.writeValueAsString(scambi), StandardCharsets.UTF_8);
        } catch (IOException errore) {
            throw new IllegalStateException("Evidenza non salvata: " + file, errore);
        }
    }

    private String invia(HttpRequest richiesta) {
        try {
            HttpResponse<String> risposta = client.send(richiesta, HttpResponse.BodyHandlers.ofString());
            if (risposta.statusCode() != 200) {
                throw new IllegalStateException("Intermediario del Modulo AI: HTTP " + risposta.statusCode());
            }
            return risposta.body();
        } catch (IOException errore) {
            throw new IllegalStateException("Intermediario del Modulo AI non raggiungibile su " + indirizzo
                    + ": avviare lo stack con compose.test.yml (docs/test/collaudo/README.md).", errore);
        } catch (InterruptedException errore) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Attesa dell'intermediario interrotta", errore);
        }
    }
}
