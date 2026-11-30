package it.unisa.ineed.matching;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.Risposta;

/**
 * Stub deterministico di {@link ModuloAIClient} previsto dal Test Plan (§6.4) e dalla TCS (TC_GM_1).
 */
public class StubModuloAIClient implements ModuloAIClient {

    private record PairKey(String hostId, String guestId) {
    }

    private final Map<PairKey, Double> pairScores = new HashMap<>();
    private Double defaultScore;
    private boolean errorMode;
    private String errorMessage = "Errore simulato del Modulo AI (frame MA2)";

    public StubModuloAIClient() {
        this.defaultScore = 0.50;
    }

    public StubModuloAIClient(double defaultScore) {
        this.defaultScore = defaultScore;
    }

    /**
     * Crea uno stub preconfigurato con i punteggi della TCS (§2.6 / TC_GM_1).
     */
    public static StubModuloAIClient forTcGm1() {
        return new StubModuloAIClient()
                .withScore("U-HOST-01", "U-GUEST-01", 0.87)
                .withScore("U-HOST-05", "U-GUEST-01", 0.72);
    }

    public StubModuloAIClient withScore(String hostId, String guestId, double score) {
        pairScores.put(new PairKey(hostId, guestId), score);
        return this;
    }

    public StubModuloAIClient withDefaultScore(Double defaultScore) {
        this.defaultScore = defaultScore;
        return this;
    }

    public StubModuloAIClient withErrorMode(String message) {
        this.errorMode = true;
        if (message != null && !message.isBlank()) {
            this.errorMessage = message;
        }
        return this;
    }

    public StubModuloAIClient clearErrorMode() {
        this.errorMode = false;
        return this;
    }

    @Override
    public Double calcolaCompatibilita(
            List<Domanda> elencoDomande,
            List<Risposta> risposteHost,
            List<Risposta> risposteGuest) {
        if (errorMode) {
            throw new ModuloAIException(errorMessage);
        }
        String hostId = extractUserId(risposteHost);
        String guestId = extractUserId(risposteGuest);
        if (hostId != null && guestId != null) {
            Double configured = pairScores.get(new PairKey(hostId, guestId));
            if (configured != null) {
                return configured;
            }
        }
        if (defaultScore != null) {
            return defaultScore;
        }
        throw new ModuloAIException(
                "Nessun punteggio configurato nello stub per la coppia (" + hostId + ", " + guestId + ")");
    }

    private String extractUserId(List<Risposta> risposte) {
        if (risposte == null) {
            return null;
        }
        return risposte.stream()
                .filter(Objects::nonNull)
                .map(Risposta::getConvivente)
                .filter(Objects::nonNull)
                .map(u -> u.getIdUtente())
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
}
