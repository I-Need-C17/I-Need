package it.unisa.ineed.system;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

/**
 * Crea il driver Selenium WebDriver 4 per Google Chrome o Mozilla Firefox
 * (RNF_I_1, TP §8.2). Il driver del browser è risolto da Selenium Manager.
 * Il certificato self-signed del frontend di test (compose.test.yml) è accettato
 * solo in questa sessione del browser.
 */
final class Browser {

    private static final Dimension DIMENSIONI_FINESTRA = new Dimension(1400, 1000);

    private Browser() {
    }

    static WebDriver avvia(ConfigurazioneCollaudo configurazione) {
        WebDriver driver = crea(configurazione);
        driver.manage().window().setSize(DIMENSIONI_FINESTRA);
        return driver;
    }

    private static WebDriver crea(ConfigurazioneCollaudo configurazione) {
        if ("firefox".equals(configurazione.browser())) {
            FirefoxOptions opzioni = new FirefoxOptions();
            opzioni.setAcceptInsecureCerts(true);
            opzioni.addPreference("intl.accept_languages", "it-IT");
            if (configurazione.headless()) {
                opzioni.addArguments("-headless");
            }
            return new FirefoxDriver(opzioni);
        }
        ChromeOptions opzioni = new ChromeOptions();
        opzioni.setAcceptInsecureCerts(true);
        opzioni.addArguments("--lang=it-IT");
        if (configurazione.headless()) {
            opzioni.addArguments("--headless=new");
        }
        return new ChromeDriver(opzioni);
    }
}
