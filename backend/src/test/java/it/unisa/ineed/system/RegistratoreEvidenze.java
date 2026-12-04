package it.unisa.ineed.system;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

/**
 * Salva, al termine di ogni test case e prima della chiusura del browser, uno
 * screenshot della pagina con l'esito nel nome del file: è l'evidenza da citare
 * nel TIR (docs/test/collaudo/). Le cartelle sono separate per browser.
 */
final class RegistratoreEvidenze implements AfterTestExecutionCallback {

    private final Supplier<WebDriver> driver;
    private final Supplier<Path> cartella;

    RegistratoreEvidenze(Supplier<WebDriver> driver, Supplier<Path> cartella) {
        this.driver = driver;
        this.cartella = cartella;
    }

    @Override
    public void afterTestExecution(ExtensionContext contesto) throws IOException {
        WebDriver corrente = driver.get();
        Path destinazione = cartella.get();
        if (!(corrente instanceof TakesScreenshot fotocamera) || destinazione == null) {
            return;
        }
        String esito = contesto.getExecutionException()
                .map(errore -> errore instanceof TestAbortedException ? "SALTATO" : "FALLITO")
                .orElse("SUPERATO");
        String nome = contesto.getRequiredTestClass().getSimpleName() + "."
                + contesto.getRequiredTestMethod().getName() + "-" + esito + ".png";
        try {
            Path immagine = fotocamera.getScreenshotAs(OutputType.FILE).toPath();
            Files.createDirectories(destinazione);
            Files.copy(immagine, destinazione.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
        } catch (WebDriverException errore) {
            contesto.publishReportEntry("evidenza", "Screenshot non disponibile: " + errore.getMessage());
        }
    }
}
