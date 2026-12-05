package it.unisa.ineed.matching;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

class ModuloAIAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void calcolaCompatibilitaSerializesContractAndReturnsScore() throws Exception {
        try (SimulatedModuloAIServer server = new SimulatedModuloAIServer()) {
            server.respondWithScore(0.8421);
            ModuloAIAdapter adapter = new ModuloAIAdapter(server.getBaseUrl(), objectMapper);

            List<Domanda> domande = List.of(
                    creaDomanda("D-01", "Abitudine al fumo", "[\"Non fumatore\",\"Non fumatrice\"]"),
                    creaDomanda("D-04", "Descrivi le tue abitudini quotidiane in casa", "[]"));
            UtenteRegistrato host = creaUtente("U-HOST-01", Ruolo.HOST);
            UtenteRegistrato guest = creaUtente("U-GUEST-01", Ruolo.GUEST);

            List<Risposta> risposteHost = List.of(
                    creaRisposta("R-H-1", host, domande.get(0), "Non fumatore"),
                    creaRisposta("R-H-4", host, domande.get(1), "Lavoro da casa nei giorni feriali."));
            List<Risposta> risposteGuest = List.of(
                    creaRisposta("R-G-1", guest, domande.get(0), "Non fumatrice"),
                    creaRisposta("R-G-4", guest, domande.get(1), "Studio al pomeriggio in casa."));

            Double score = adapter.calcolaCompatibilita(domande, risposteHost, risposteGuest);

            assertThat(score).isEqualTo(0.8421);
            assertThat(server.getLastRequestMethod()).isEqualTo("POST");
            assertThat(server.getLastRequestPath()).isEqualTo("/api/v1/compatibility");

            JsonNode sent = objectMapper.readTree(server.getLastRequestBody());
            assertThat(sent.get("domande")).hasSize(2);
            assertThat(sent.get("domande").get(0).get("idDomanda").asText()).isEqualTo("D-01");
            assertThat(sent.get("domande").get(0).get("opzioni")).hasSize(2);
            assertThat(sent.get("domande").get(1).get("opzioni")).isEmpty();
            assertThat(sent.get("risposteHost")).hasSize(2);
            assertThat(sent.get("risposteGuest")).hasSize(2);
        }
    }

    @Test
    void calcolaCompatibilitaRejectsMalformedOrMissingScoreResponses() throws Exception {
        try (SimulatedModuloAIServer server = new SimulatedModuloAIServer()) {
            ModuloAIAdapter adapter = new ModuloAIAdapter(server.getBaseUrl(), objectMapper);
            List<Domanda> domande = List.of(creaDomanda("D-01", "Fumo", "[\"Non fumatore\"]"));
            UtenteRegistrato host = creaUtente("U-HOST-01", Ruolo.HOST);
            UtenteRegistrato guest = creaUtente("U-GUEST-01", Ruolo.GUEST);
            List<Risposta> rh = List.of(creaRisposta("R-1", host, domande.get(0), "Non fumatore"));
            List<Risposta> rg = List.of(creaRisposta("R-2", guest, domande.get(0), "Non fumatore"));

            server.respondWithMalformedJson();
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithMissingScore();
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithJson(200, "{\"score\": 1.5}");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithJson(200, "{\"score\": -0.1}");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithJson(200, "{\"score\": \"0.85\"}");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithJson(200, "{\"score\": true}");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);
        }
    }

    @Test
    void calcolaCompatibilitaThrowsOnHttpErrorOrUnreachableServer() throws Exception {
        String closedUrl;
        try (SimulatedModuloAIServer server = new SimulatedModuloAIServer()) {
            closedUrl = server.getBaseUrl();
            ModuloAIAdapter adapter = new ModuloAIAdapter(closedUrl, objectMapper);
            List<Domanda> domande = List.of(creaDomanda("D-04", "Abitudini", "[]"));
            UtenteRegistrato host = creaUtente("U-HOST-01", Ruolo.HOST);
            UtenteRegistrato guest = creaUtente("U-GUEST-01", Ruolo.GUEST);
            List<Risposta> rh = List.of(creaRisposta("R-1", host, domande.get(0), "Testo"));
            List<Risposta> rg = List.of(creaRisposta("R-2", guest, domande.get(0), "Testo"));

            server.respondWithError(422, "Nessuna coppia confrontabile");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);

            server.respondWithError(500, "Errore interno");
            assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, rh, rg))
                    .isInstanceOf(ModuloAIException.class);
        }

        ModuloAIAdapter unreachableAdapter = new ModuloAIAdapter(closedUrl, objectMapper);
        List<Domanda> domande = List.of(creaDomanda("D-04", "Abitudini", "[]"));
        assertThatThrownBy(() -> unreachableAdapter.calcolaCompatibilita(domande, List.of(), List.of()))
                .isInstanceOf(ModuloAIException.class);
    }

    @Test
    void calcolaCompatibilitaRejectsInvalidJsonOptionsInDomanda() {
        ModuloAIAdapter adapter = new ModuloAIAdapter("http://127.0.0.1:1", objectMapper);
        List<Domanda> domande = List.of(creaDomanda("D-01", "Fumo", "{not-json"));

        assertThatThrownBy(() -> adapter.calcolaCompatibilita(domande, List.of(), List.of()))
                .isInstanceOf(ModuloAIException.class)
                .hasMessageContaining("D-01");
    }

    @Test
    void costruttoreNormalizzaUrlConSlashFinali() throws Exception {
        try (SimulatedModuloAIServer server = new SimulatedModuloAIServer()) {
            List<Domanda> domande = List.of(creaDomanda("D-01", "Fumo", "[]"));
            UtenteRegistrato host = creaUtente("U-HOST-01", Ruolo.HOST);
            UtenteRegistrato guest = creaUtente("U-GUEST-01", Ruolo.GUEST);
            List<Risposta> rh = List.of(creaRisposta("R-1", host, domande.get(0), "v"));
            List<Risposta> rg = List.of(creaRisposta("R-2", guest, domande.get(0), "v"));

            // senza slash finale
            server.respondWithScore(0.5);
            new ModuloAIAdapter(server.getBaseUrl(), objectMapper).calcolaCompatibilita(domande, rh, rg);
            assertThat(server.getLastRequestPath()).isEqualTo("/api/v1/compatibility");

            // con uno slash finale
            server.respondWithScore(0.5);
            new ModuloAIAdapter(server.getBaseUrl() + "/", objectMapper).calcolaCompatibilita(domande, rh, rg);
            assertThat(server.getLastRequestPath()).isEqualTo("/api/v1/compatibility");

            // con più slash finali
            server.respondWithScore(0.5);
            new ModuloAIAdapter(server.getBaseUrl() + "///", objectMapper).calcolaCompatibilita(domande, rh, rg);
            assertThat(server.getLastRequestPath()).isEqualTo("/api/v1/compatibility");
        }
    }

    @Test
    void stubModuloAIClientSupportsTcGm1ScoresAndErrorMode() {
        StubModuloAIClient stub = StubModuloAIClient.forTcGm1();
        List<Domanda> domande = List.of(creaDomanda("D-01", "Fumo", "[\"Non fumatore\"]"));
        UtenteRegistrato emanuele = creaUtente("U-HOST-01", Ruolo.HOST);
        UtenteRegistrato paolo = creaUtente("U-HOST-05", Ruolo.HOST);
        UtenteRegistrato marco = creaUtente("U-GUEST-01", Ruolo.GUEST);

        List<Risposta> rEmanuele = List.of(creaRisposta("R-1", emanuele, domande.get(0), "Non fumatore"));
        List<Risposta> rPaolo = List.of(creaRisposta("R-2", paolo, domande.get(0), "Non fumatore"));
        List<Risposta> rMarco = List.of(creaRisposta("R-3", marco, domande.get(0), "Non fumatore"));

        assertThat(stub.calcolaCompatibilita(domande, rEmanuele, rMarco)).isEqualTo(0.87);
        assertThat(stub.calcolaCompatibilita(domande, rPaolo, rMarco)).isEqualTo(0.72);

        stub.withErrorMode("Servizio non disponibile");
        assertThatThrownBy(() -> stub.calcolaCompatibilita(domande, rEmanuele, rMarco))
                .isInstanceOf(ModuloAIException.class)
                .hasMessageContaining("Servizio non disponibile");
    }

    private Domanda creaDomanda(String id, String testo, String opzioni) {
        Domanda d = new Domanda();
        d.setIdDomanda(id);
        d.setTesto(testo);
        d.setOpzioni(opzioni);
        return d;
    }

    private UtenteRegistrato creaUtente(String id, Ruolo ruolo) {
        UtenteRegistrato u = new UtenteRegistrato();
        u.setIdUtente(id);
        u.setRuolo(ruolo);
        return u;
    }

    private Risposta creaRisposta(String id, UtenteRegistrato convivente, Domanda domanda, String valore) {
        Risposta r = new Risposta();
        r.setIdRisposta(id);
        r.setConvivente(convivente);
        r.setDomanda(domanda);
        r.setValore(valore);
        return r;
    }
}
