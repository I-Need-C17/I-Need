package it.unisa.ineed.matching;

import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.matching.dto.CompatibilityRequestDto;
import it.unisa.ineed.matching.dto.CompatibilityResponseDto;
import it.unisa.ineed.matching.dto.DomandaAIDto;
import it.unisa.ineed.matching.dto.RispostaAIDto;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.Risposta;

/**
 * Adapter HTTP/JSON verso il microservizio FastAPI del Modulo AI (ODD DesignPattern §2.2).
 */
@Component
public class ModuloAIAdapter implements ModuloAIClient {

    private static final String COMPATIBILITY_PATH = "/api/v1/compatibility";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(8);
    private static final double DEFAULT_WEIGHT = 1.0;
    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Autowired
    public ModuloAIAdapter(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${ineed.ai-service.url:http://localhost:8000}") String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("ineed.ai-service.url non può essere vuoto");
        }
        String normalizedBaseUrl = baseUrl;
        while (normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1);
        }
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(READ_TIMEOUT);

        this.restClient = restClientBuilder.clone()
                .baseUrl(normalizedBaseUrl)
                .requestFactory(requestFactory)
                .build();
        this.objectMapper = objectMapper;
    }

    public ModuloAIAdapter(String baseUrl, ObjectMapper objectMapper) {
        this(RestClient.builder(), objectMapper, baseUrl);
    }

    @Override
    public Double calcolaCompatibilita(
            List<Domanda> elencoDomande,
            List<Risposta> risposteHost,
            List<Risposta> risposteGuest) {
        if (elencoDomande == null || elencoDomande.isEmpty()) {
            throw new ModuloAIException("L'elenco delle domande per il Modulo AI non può essere vuoto");
        }
        if (risposteHost == null || risposteGuest == null) {
            throw new ModuloAIException("Le liste di risposte Host e Guest non possono essere nulle");
        }

        CompatibilityRequestDto requestDto = new CompatibilityRequestDto(
                elencoDomande.stream().map(this::toDomandaDto).toList(),
                risposteHost.stream().map(this::toRispostaDto).toList(),
                risposteGuest.stream().map(this::toRispostaDto).toList());

        String requestBody = serializeRequest(requestDto);
        String responseBody;
        try {
            responseBody = restClient.post()
                    .uri(COMPATIBILITY_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new ModuloAIException("Errore nella comunicazione con il Modulo AI", ex);
        }

        return parseAndValidateScore(responseBody);
    }

    private DomandaAIDto toDomandaDto(Domanda domanda) {
        if (domanda == null || domanda.getIdDomanda() == null || domanda.getIdDomanda().isBlank()) {
            throw new ModuloAIException("Domanda non valida o priva di identificativo");
        }
        List<String> opzioni = parseOpzioni(domanda.getOpzioni(), domanda.getIdDomanda());
        String testo = domanda.getTesto() != null ? domanda.getTesto() : "";
        return new DomandaAIDto(domanda.getIdDomanda(), testo, opzioni, DEFAULT_WEIGHT);
    }

    private List<String> parseOpzioni(String opzioniJson, String idDomanda) {
        if (opzioniJson == null || opzioniJson.isBlank()) {
            return List.of();
        }
        try {
            List<String> parsed = objectMapper.readValue(opzioniJson, STRING_LIST_TYPE);
            return parsed != null ? parsed : List.of();
        } catch (JsonProcessingException ex) {
            throw new ModuloAIException(
                    "Formato JSONB delle opzioni non valido per la domanda " + idDomanda, ex);
        }
    }

    private RispostaAIDto toRispostaDto(Risposta risposta) {
        if (risposta == null || risposta.getDomanda() == null
                || risposta.getDomanda().getIdDomanda() == null
                || risposta.getDomanda().getIdDomanda().isBlank()) {
            throw new ModuloAIException("Risposta non valida o priva di riferimento alla domanda");
        }
        String valore = risposta.getValore() != null ? risposta.getValore() : "";
        return new RispostaAIDto(risposta.getDomanda().getIdDomanda(), valore);
    }

    private String serializeRequest(CompatibilityRequestDto requestDto) {
        try {
            return objectMapper.writeValueAsString(requestDto);
        } catch (JsonProcessingException ex) {
            throw new ModuloAIException("Errore nella serializzazione JSON per il Modulo AI", ex);
        }
    }

    private Double parseAndValidateScore(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new ModuloAIException("Risposta vuota ricevuta dal Modulo AI");
        }
        JsonNode root;
        CompatibilityResponseDto responseDto;
        try {
            root = objectMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(responseBody);
            if (root == null || !root.isObject()) {
                throw new ModuloAIException("Risposta JSON non valida ricevuta dal Modulo AI");
            }
            JsonNode scoreNode = root.get("score");
            if (scoreNode == null || !scoreNode.isNumber()) {
                throw new ModuloAIException("Campo score mancante o non numerico nella risposta del Modulo AI");
            }
            responseDto = objectMapper.treeToValue(root, CompatibilityResponseDto.class);
        } catch (JsonProcessingException ex) {
            throw new ModuloAIException("Risposta JSON malformata ricevuta dal Modulo AI", ex);
        }

        if (responseDto == null || responseDto.score() == null || !Double.isFinite(responseDto.score())) {
            throw new ModuloAIException("Campo score mancante o non valido nella risposta del Modulo AI");
        }
        double score = responseDto.score();
        if (score < 0.0 || score > 1.0) {
            throw new ModuloAIException("Punteggio fuori dall'intervallo [0.0, 1.0]: " + score);
        }
        return score;
    }
}
