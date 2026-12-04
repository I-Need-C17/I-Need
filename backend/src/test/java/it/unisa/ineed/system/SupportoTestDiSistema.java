package it.unisa.ineed.system;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.unisa.ineed.dataset.CaricatoreDataset;
import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;

/**
 * Base dei test di sistema Selenium (TP §6.3 fase 7, TCS §2.4–§2.6, issue #49).
 *
 * <p>Prima di ogni test case ripristina il dataset della suite (TCS §2.5) e i
 * permessi dell'utente ineed_test, poi apre un browser nuovo; al termine salva
 * lo screenshot di evidenza, ripristina i permessi e chiude il browser. Il login
 * è una precondizione delle schede, non oggetto di test (TCS §2.4).</p>
 *
 * <p>I selettori usano le etichette effettivamente implementate (TCS §2.3); gli
 * oracoli sono quelli delle schede: una differenza tra etichetta della TCS e
 * interfaccia si registra come incident nel TIR, non si corregge nel test.</p>
 */
abstract class SupportoTestDiSistema {

    protected static final String PASSWORD_TEST = CaricatoreDataset.PASSWORD_TEST;
    protected static final Duration ATTESA = Duration.ofSeconds(20);
    /** Attesa per graduatoria con il Modulo AI reale e per errori del database arrestato. */
    protected static final Duration ATTESA_LUNGA = Duration.ofSeconds(90);
    /** Requisito RNF_P_1: graduatoria entro 10 secondi (procedura PR_P1, TCS §2.6). */
    protected static final Duration LIMITE_RNF_P_1 = Duration.ofSeconds(10);

    private static final ObjectMapper JSON = new ObjectMapper();

    /** Chiamata REST dal browser autenticato, con il token JWT della sessione (sessionStorage). */
    private static final String SCRIPT_API = """
            const [metodo, percorso, corpo] = arguments;
            const fine = arguments[arguments.length - 1];
            const intestazioni = { 'Content-Type': 'application/json' };
            const token = window.sessionStorage.getItem('ineed.token');
            if (token) { intestazioni['Authorization'] = 'Bearer ' + token; }
            fetch('/api/v1' + percorso, { method: metodo, headers: intestazioni, body: corpo })
              .then((risposta) => risposta.text().then((testo) => fine({ stato: risposta.status, corpo: testo })))
              .catch((errore) => fine({ stato: -1, corpo: String(errore) }));
            """;

    /** Imposta un campo data come farebbe l'utente, indipendentemente dal formato locale del browser. */
    private static final String SCRIPT_DATA = """
            const campo = document.getElementById(arguments[0]);
            const imposta = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
            imposta.call(campo, arguments[1]);
            campo.dispatchEvent(new Event('input', { bubbles: true }));
            campo.dispatchEvent(new Event('change', { bubbles: true }));
            """;

    private static final String SCRIPT_CENTRA = "arguments[0].scrollIntoView({block: 'center', inline: 'center'});";

    protected ConfigurazioneCollaudo configurazione;
    protected DatabaseDiTest database;
    protected WebDriver driver;
    private int azioniUtente;

    @RegisterExtension
    final RegistratoreEvidenze evidenze = new RegistratoreEvidenze(
            () -> driver, () -> configurazione == null ? null : configurazione.cartellaEvidenze());

    /** Suite della TCS di cui la classe esegue i test case. */
    protected abstract SuiteTest suite();

    @BeforeEach
    void preparaAmbiente() {
        configurazione = ConfigurazioneCollaudo.daAmbiente();
        database = new DatabaseDiTest(configurazione);
        database.ripristinaPermessi();
        database.ripristinaSuite(suite());
        driver = Browser.avvia(configurazione);
    }

    @AfterEach
    void chiudiAmbiente() {
        try {
            if (database != null) {
                database.ripristinaPermessi();
            }
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    // --- Precondizioni ---------------------------------------------------------

    /** Login con l'account preconfigurato: l'utente arriva nella home (dashboard) del proprio ruolo. */
    protected void accedi(String email) {
        apri("/login");
        attendiVisibile(By.id("email")).sendKeys(email);
        driver.findElement(By.id("password")).sendKeys(PASSWORD_TEST);
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        attendiVisibile(By.xpath("//h1[starts-with(normalize-space(), 'Home ')]"));
        azioniUtente = 0;
    }

    /** Uscita dall'account corrente con il comando «Esci» della barra laterale. */
    protected void esci() {
        clicca(comando("Esci"));
        attendiVisibile(By.id("email"));
    }

    /** I frame che richiedono il Modulo AI reale non si eseguono con il server simulato (procedura MA2). */
    protected void richiediModuloAiReale() {
        Assumptions.assumeFalse(configurazione.moduloAiSimulato(),
                "Test case eseguito con il Modulo AI reale: rieseguire con -Dineed.system.modulo-ai=reale.");
    }

    /** Solo TC_GM_1.6 (MA2) si esegue con il backend collegato al server simulato. */
    protected void richiediModuloAiSimulato() {
        Assumptions.assumeTrue(configurazione.moduloAiSimulato(),
                "TC_GM_1.6 richiede il backend collegato al server simulato (INEED_TEST_AI_URL=http://ai-simulato:8000) "
                        + "e -Dineed.system.modulo-ai=simulato: vedi docs/test/collaudo/README.md.");
    }

    // --- Azioni dell'utente ----------------------------------------------------

    protected void apri(String percorso) {
        driver.get(configurazione.urlApplicazione() + percorso);
    }

    protected void selezionaVoceMenu(String etichetta) {
        clicca(By.xpath("//aside[@aria-label='Navigazione principale']//a[normalize-space()="
                + letterale(etichetta) + "]"));
    }

    /** Clic su un pulsante o un link con il testo indicato. */
    protected void clicca(String testo) {
        clicca(comando(testo));
    }

    /** Clic sul comando indicato nella riga di tabella che contiene la cella indicata. */
    protected void cliccaInRiga(String cella, String testoComando) {
        clicca(By.xpath("//tr[td[normalize-space()=" + letterale(cella) + "]]//*[self::a or self::button]"
                + "[normalize-space()=" + letterale(testoComando) + "]"));
    }

    /**
     * Clic come farebbe l'utente: porta l'elemento al centro della finestra e
     * riprova finché non è coperto da altri elementi (per esempio dopo un nuovo
     * rendering o quando si trova sotto il bordo inferiore della finestra).
     */
    protected void clicca(By selettore) {
        attendi().ignoring(ElementClickInterceptedException.class).until(browser -> {
            WebElement elemento = ExpectedConditions.elementToBeClickable(selettore).apply(browser);
            if (elemento == null) {
                return false;
            }
            ((JavascriptExecutor) browser).executeScript(SCRIPT_CENTRA, elemento);
            elemento.click();
            return true;
        });
        azioniUtente++;
    }

    protected void scrivi(String id, String testo) {
        WebElement campo = attendiVisibile(By.id(id));
        campo.clear();
        if (!testo.isEmpty()) {
            campo.sendKeys(testo);
        }
        azioniUtente++;
    }

    protected void seleziona(String id, String testoVisibile) {
        attendi().until(ExpectedConditions.elementToBeClickable(By.id(id)));
        attendi().until(ExpectedConditions.presenceOfElementLocated(By.xpath(
                "//select[@id=" + letterale(id) + "]/option[normalize-space()=" + letterale(testoVisibile) + "]")));
        new Select(driver.findElement(By.id(id))).selectByVisibleText(testoVisibile);
        azioniUtente++;
    }

    protected void impostaData(String id, LocalDate data) {
        attendiVisibile(By.id(id));
        ((JavascriptExecutor) driver).executeScript(SCRIPT_DATA, id, data == null ? "" : data.toString());
        azioniUtente++;
    }

    /** Numero di azioni dell'utente dall'ultimo login (RNF_U_1, TC_GR_1.8). */
    protected int azioniUtente() {
        return azioniUtente;
    }

    // --- Osservazione dell'interfaccia ------------------------------------------

    protected WebDriverWait attendi() {
        return attendi(ATTESA);
    }

    /** Attesa che tollera gli elementi sostituiti da React durante un nuovo rendering. */
    protected WebDriverWait attendi(Duration attesa) {
        WebDriverWait attendi = new WebDriverWait(driver, attesa);
        attendi.ignoring(StaleElementReferenceException.class);
        return attendi;
    }

    protected WebElement attendiVisibile(By selettore) {
        return attendi().until(ExpectedConditions.visibilityOfElementLocated(selettore));
    }

    protected void attendiTitolo(String titolo) {
        attendiTitolo(titolo, ATTESA);
    }

    protected void attendiTitolo(String titolo, Duration attesa) {
        attendi(attesa).until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//h1[normalize-space()=" + letterale(titolo) + "]")));
    }

    /** Attende che non sia più mostrato un indicatore di caricamento. */
    protected void attendiFineCaricamento(Duration attesa) {
        attendi(attesa).until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(".spinner-border")));
    }

    /** Attende un messaggio dell'area messaggi (classe Bootstrap alert) che contenga il frammento. */
    protected String attendiMessaggio(String frammento) {
        return attendiMessaggio(frammento, ATTESA);
    }

    protected String attendiMessaggio(String frammento, Duration attesa) {
        Function<WebDriver, String> messaggio = browser -> messaggi(browser).stream()
                .filter(testo -> testo.contains(frammento))
                .findFirst()
                .orElse(null);
        return attendi(attesa).until(messaggio);
    }

    /** Attende un messaggio di errore (role="alert") e ne restituisce il testo. */
    protected String attendiMessaggioErrore(Duration attesa) {
        return attendi(attesa).until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector(".alert[role='alert']"))).getText().transform(SupportoTestDiSistema::normalizza);
    }

    /**
     * Vero se la condizione diventa vera entro l'attesa standard: l'interfaccia
     * React aggiorna la pagina in modo asincrono dopo ogni azione.
     */
    protected boolean entro(BooleanSupplier condizione) {
        try {
            attendi().until(browser -> condizione.getAsBoolean());
            return true;
        } catch (TimeoutException assente) {
            return false;
        }
    }

    /** Vero se il testo compare nella pagina entro l'attesa standard. */
    protected boolean testoComparso(String testo) {
        return entro(() -> testoPagina().contains(testo));
    }

    /** Testi dei messaggi visibili nell'area messaggi. */
    protected List<String> messaggi() {
        return messaggi(driver);
    }

    private static List<String> messaggi(WebDriver browser) {
        return browser.findElements(By.cssSelector(".alert")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .map(SupportoTestDiSistema::normalizza)
                .toList();
    }

    protected boolean presente(By selettore) {
        return driver.findElements(selettore).stream().anyMatch(WebElement::isDisplayed);
    }

    protected boolean comandoPresente(String testo) {
        return presente(comando(testo));
    }

    protected static By comando(String testo) {
        return By.xpath("//*[self::button or self::a][normalize-space()=" + letterale(testo) + "]");
    }

    protected String valoreCampo(String id) {
        return driver.findElement(By.id(id)).getDomProperty("value");
    }

    protected String opzioneSelezionata(String id) {
        return new Select(driver.findElement(By.id(id))).getFirstSelectedOption().getText();
    }

    /** Campo evidenziato in rosso (classe Bootstrap is-invalid). */
    protected boolean evidenziato(String id) {
        String classi = driver.findElement(By.id(id)).getDomAttribute("class");
        return classi != null && classi.contains("is-invalid");
    }

    protected String testoPagina() {
        return normalizza(driver.findElement(By.tagName("body")).getText());
    }

    /** Testi delle righe del corpo della tabella visibile. */
    protected List<String> righeTabella() {
        return driver.findElements(By.cssSelector("table tbody tr")).stream()
                .map(WebElement::getText)
                .map(SupportoTestDiSistema::normalizza)
                .toList();
    }

    /** Testo della riga di tabella che contiene la cella indicata. */
    protected String riga(String cella) {
        return normalizza(attendiVisibile(By.xpath("//tr[td[normalize-space()=" + letterale(cella) + "]]")).getText());
    }

    /** Valori della colonna indicata (da 0) nelle righe della tabella. */
    protected List<String> colonna(int indice) {
        return driver.findElements(By.cssSelector("table tbody tr")).stream()
                .map(rigaTabella -> normalizza(rigaTabella.findElements(By.tagName("td")).get(indice).getText()))
                .toList();
    }

    // --- API REST dal browser ----------------------------------------------------

    /**
     * Invia una richiesta all'API REST con il token JWT dell'utente autenticato nel
     * browser, come prevedono i passi «Il tester invia all'API REST…» delle schede.
     */
    protected RispostaApi chiamaApi(String metodo, String percorso, String corpoJson) {
        driver.manage().timeouts().scriptTimeout(ATTESA);
        Object risultato = ((JavascriptExecutor) driver).executeAsyncScript(SCRIPT_API, metodo, percorso, corpoJson);
        if (!(risultato instanceof Map<?, ?> risposta)) {
            throw new IllegalStateException("Risposta inattesa dallo script API: " + risultato);
        }
        return new RispostaApi(((Number) risposta.get("stato")).intValue(), String.valueOf(risposta.get("corpo")));
    }

    /** Risposta HTTP osservata: stato e campo «messaggio» del corpo JSON di errore. */
    protected record RispostaApi(int stato, String corpo) {

        String messaggio() {
            try {
                return JSON.readTree(corpo).path("messaggio").asText("");
            } catch (JsonProcessingException errore) {
                return "";
            }
        }
    }

    // --- Utilità -----------------------------------------------------------------

    /**
     * Uniforma l'apostrofo tipografico (’) a quello semplice usato nelle schede:
     * la differenza è solo tipografica e non è oggetto degli oracoli.
     */
    protected static String normalizza(String testo) {
        return testo == null ? null : testo.replace('\u2019', '\'');
    }

    /** Letterale XPath per un testo che può contenere apici singoli o doppi. */
    protected static String letterale(String testo) {
        if (!testo.contains("'")) {
            return "'" + testo + "'";
        }
        if (!testo.contains("\"")) {
            return "\"" + testo + "\"";
        }
        return "concat('" + testo.replace("'", "',\"'\",'") + "')";
    }
}
