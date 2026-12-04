package it.unisa.ineed.system;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Comandi Docker Compose sullo stack di test, per le procedure della TCS che
 * richiedono di arrestare un container (TC_GC_1.2: «docker compose stop db»).
 * Usa lo stesso file compose.test.yml con cui è stato avviato lo stack.
 */
final class ComandiCompose {

    private static final long ATTESA_MASSIMA_SECONDI = 120;

    private final Path fileCompose;

    ComandiCompose(Path fileCompose) {
        this.fileCompose = fileCompose;
    }

    void arresta(String servizio) {
        esegui("stop", servizio);
    }

    void avvia(String servizio) {
        esegui("start", servizio);
    }

    private void esegui(String comando, String servizio) {
        List<String> argomenti = new ArrayList<>(List.of(
                "docker", "compose", "-f", fileCompose.toString(), comando, servizio));
        ProcessBuilder processo = new ProcessBuilder(argomenti)
                .directory(fileCompose.getParent().toFile())
                .redirectErrorStream(true);
        try {
            Process avviato = processo.start();
            if (!avviato.waitFor(ATTESA_MASSIMA_SECONDI, TimeUnit.SECONDS)) {
                avviato.destroyForcibly();
                throw new IllegalStateException("Timeout del comando " + argomenti);
            }
            String uscita = new String(avviato.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (avviato.exitValue() != 0) {
                throw new IllegalStateException("Comando " + argomenti + " non riuscito: " + uscita);
            }
        } catch (IOException errore) {
            throw new IllegalStateException("Impossibile eseguire " + argomenti, errore);
        } catch (InterruptedException errore) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Comando interrotto: " + argomenti, errore);
        }
    }
}
