package it.unisa.ineed.system;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Parametri del collaudo di sistema (issue #49), letti dalle proprietà di
 * sistema impostate dal profilo Maven "collaudo" (backend/pom.xml) e, per la
 * password del superutente del database di test, dalla variabile d'ambiente
 * INEED_TEST_DB_ADMIN_PASSWORD (.env.test). Vedi docs/test/collaudo/README.md.
 */
record ConfigurazioneCollaudo(
        String urlApplicazione,
        String browser,
        boolean headless,
        String moduloAi,
        String urlDatabase,
        String utenteAmministratore,
        String passwordAmministratore,
        String urlCatturaModuloAi,
        Path fileCompose,
        Path cartellaEvidenze) {

    static final String MODULO_AI_REALE = "reale";
    static final String MODULO_AI_SIMULATO = "simulato";

    static ConfigurazioneCollaudo daAmbiente() {
        String password = System.getenv("INEED_TEST_DB_ADMIN_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Variabile INEED_TEST_DB_ADMIN_PASSWORD non impostata: caricare .env.test "
                            + "prima di eseguire il profilo collaudo (docs/test/collaudo/README.md).");
        }
        String browser = proprieta("ineed.system.browser").toLowerCase(Locale.ROOT);
        if (!browser.equals("chrome") && !browser.equals("firefox")) {
            throw new IllegalStateException("ineed.system.browser deve valere chrome o firefox: " + browser);
        }
        String moduloAi = proprieta("ineed.system.modulo-ai").toLowerCase(Locale.ROOT);
        if (!moduloAi.equals(MODULO_AI_REALE) && !moduloAi.equals(MODULO_AI_SIMULATO)) {
            throw new IllegalStateException("ineed.system.modulo-ai deve valere reale o simulato: " + moduloAi);
        }
        return new ConfigurazioneCollaudo(
                rimuoviBarraFinale(proprieta("ineed.system.url")),
                browser,
                Boolean.parseBoolean(proprieta("ineed.system.headless")),
                moduloAi,
                proprieta("ineed.system.db.url"),
                proprieta("ineed.system.db.admin-user"),
                password,
                rimuoviBarraFinale(proprieta("ineed.system.ai-cattura")),
                Path.of(proprieta("ineed.system.compose-file")).toAbsolutePath().normalize(),
                Path.of(proprieta("ineed.system.evidenze"), browser).toAbsolutePath().normalize());
    }

    boolean moduloAiSimulato() {
        return MODULO_AI_SIMULATO.equals(moduloAi);
    }

    private static String proprieta(String nome) {
        String valore = System.getProperty(nome);
        if (valore == null || valore.isBlank()) {
            throw new IllegalStateException("Proprietà " + nome
                    + " non impostata: eseguire i test di sistema con ./mvnw -P collaudo test.");
        }
        return valore.trim();
    }

    private static String rimuoviBarraFinale(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    @Override
    public String toString() {
        return "ConfigurazioneCollaudo[url=" + urlApplicazione + ", browser=" + browser
                + ", headless=" + headless + ", moduloAi=" + moduloAi + ", database=" + urlDatabase + "]";
    }
}
