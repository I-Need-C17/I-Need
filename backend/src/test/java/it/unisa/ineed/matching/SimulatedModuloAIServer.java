package it.unisa.ineed.matching;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Server HTTP simulato locale per verificare ModuloAIAdapter sul confine HTTP/JSON (Test Plan §6.3-6.4, MA2).
 */
public class SimulatedModuloAIServer implements AutoCloseable {

    private final HttpServer server;
    private final AtomicInteger statusCode = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>("{\"score\": 0.85}");
    private final AtomicReference<String> lastRequestMethod = new AtomicReference<>();
    private final AtomicReference<String> lastRequestPath = new AtomicReference<>();
    private final AtomicReference<String> lastRequestBody = new AtomicReference<>();

    public SimulatedModuloAIServer() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        this.server.createContext("/", this::handleRequest);
        this.server.start();
    }

    public String getBaseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public void respondWithJson(int status, String json) {
        statusCode.set(status);
        responseBody.set(json);
    }

    public void respondWithScore(double score) {
        respondWithJson(200, String.format(
                Locale.ROOT,
                "{\"score\": %.4f, \"structuredScore\": %.4f, \"semanticScore\": %.4f}",
                score, score, score));
    }

    public void respondWithMalformedJson() {
        respondWithJson(200, "{malformed-json");
    }

    public void respondWithMissingScore() {
        respondWithJson(200, "{\"structuredScore\": 0.90}");
    }

    public void respondWithError(int status, String detail) {
        respondWithJson(status, "{\"detail\": \"" + detail.replace("\"", "\\\"") + "\"}");
    }

    public String getLastRequestMethod() {
        return lastRequestMethod.get();
    }

    public String getLastRequestPath() {
        return lastRequestPath.get();
    }

    public String getLastRequestBody() {
        return lastRequestBody.get();
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
        lastRequestMethod.set(exchange.getRequestMethod());
        lastRequestPath.set(exchange.getRequestURI().getPath());
        lastRequestBody.set(new String(bodyBytes, StandardCharsets.UTF_8));

        byte[] out = responseBody.get().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode.get(), out.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(out);
        } finally {
            exchange.close();
        }
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
