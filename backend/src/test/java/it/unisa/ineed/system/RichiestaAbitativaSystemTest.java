package it.unisa.ineed.system;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;
import it.unisa.ineed.system.DatabaseDiTest.PermessoRevocabile;

/**
 * Test di sistema della suite TC_GR_1 – Presentazione richiesta abitativa
 * (UC_GR_1, TCS §3.1). Ogni metodo esegue la scheda omonima: flusso di eventi
 * sull'interfaccia web e oracolo, compreso lo stato finale del database letto
 * con query di sola lettura. Dataset della suite TC_GR_1 ripristinato prima di
 * ogni test case.
 */
class RichiestaAbitativaSystemTest extends SupportoTestDiSistema {

    private static final String EMAIL_MARCO = "marco.rossi@test.ineed.example";
    private static final String EMAIL_LUCA = "luca@test.ineed.example";
    private static final String EMAIL_ANDREA = "andrea.neri@test.ineed.example";

    private static final String TITOLO_ELENCO = "Le mie richieste abitative";
    private static final String TITOLO_MODULO = "Crea richiesta abitativa";
    private static final String MESSAGGIO_DATE_PE2 = "Impossibile creare la richiesta: la data di fine permanenza deve "
            + "essere successiva alla data di inizio permanenza. Correggi le date e riprova.";
    private static final String FRAMMENTO_DATE = "la data di fine permanenza deve essere successiva alla data di "
            + "inizio permanenza";

    private static final LocalDate PRIMO_FEBBRAIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate TRENTA_GIUGNO = LocalDate.of(2027, 6, 30);

    private static final String RICHIESTE_DEL_GUEST =
            "select count(*) from richiesta_abitativa where guest_id = ?";
    private static final String RICHIESTE_TOTALI = "select count(*) from richiesta_abitativa";
    private static final String STATO_RICHIESTA = "select stato from richiesta_abitativa where codice = ?";
    private static final String STATO_PROPOSTA = "select stato from proposta_abbinamento where codice = ?";
    private static final String STATO_CONVIVENZA = "select stato from convivenza where codice = ?";
    private static final String RICHIESTA_REGISTRATA = "select count(*) from richiesta_abitativa where guest_id = ? "
            + "and area_geografica_id = 'AG-MI-NAVIGLI' and data_inizio_permanenza = ? "
            + "and data_fine_permanenza = ? and stato = 'ATTIVA'";
    private static final String CODICE_RICHIESTA = "select codice from richiesta_abitativa where guest_id = ?";

    /** Codici già presenti nel dataset comune e della suite TC_GR_1 (TCS §2.5). */
    private static final List<String> CODICI_DEL_DATASET = List.of(
            "RA-2026-0001", "RA-2027-0003", "RA-2027-0004", "RA-2027-0006", "RA-2027-0010", "RA-2027-0011");

    @Override
    protected SuiteTest suite() {
        return SuiteTest.TC_GR_1;
    }

    @Test
    void TC_GR_1_1_guestConRichiestaAttivaNonApreIlModulo() {
        long richiesteIniziali = database.conta(RICHIESTE_TOTALI);
        accedi(EMAIL_LUCA);

        apriElencoRichieste();
        attendiMessaggio("richiesta abitativa attiva");
        clicca("Nuova richiesta");

        SoftAssertions verifica = new SoftAssertions();
        verificaModuloNonAperto(verifica);
        verifica.assertThat(messaggi()).as("messaggio sulla richiesta già attiva (RNF_U_2)")
                .anySatisfy(testo -> assertThat(testo).containsIgnoringCase("richiesta abitativa attiva"));
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-02")).isEqualTo(1);
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0004")).isEqualTo("ATTIVA");
        verifica.assertThat(database.valore(STATO_PROPOSTA, "PA-2027-0005")).isEqualTo("IN_ATTESA_RISPOSTA");
        verifica.assertThat(database.conta(RICHIESTE_TOTALI)).isEqualTo(richiesteIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_2_guestConConvivenzaAttivaNonApreIlModulo() {
        accedi(EMAIL_ANDREA);

        apriElencoRichieste();
        attendiMessaggio("convivenza attiva");
        clicca("Nuova richiesta");

        SoftAssertions verifica = new SoftAssertions();
        verificaModuloNonAperto(verifica);
        verifica.assertThat(messaggi()).as("messaggio sulla convivenza in corso (RNF_U_2)")
                .anySatisfy(testo -> assertThat(testo).containsIgnoringCase("convivenza"));
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-04")).isEqualTo(1);
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0010")).isEqualTo("ABBINATA");
        verifica.assertThat(database.valore(STATO_CONVIVENZA, "CV-2027-0001")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_3_zonaNonSelezionataNonRegistraLaRichiesta() {
        accedi(EMAIL_MARCO);
        apriModulo();

        seleziona("citta", "Milano");
        impostaData("dataInizio", PRIMO_FEBBRAIO);
        impostaData("dataFine", TRENTA_GIUGNO);
        clicca("Conferma richiesta");

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(attendiMessaggioErrore(ATTESA)).as("messaggio sul campo da valorizzare")
                .containsIgnoringCase("zona");
        verificaSulModulo(verifica);
        verifica.assertThat(evidenziato("zona")).as("campo «Zona o quartiere» evidenziato").isTrue();
        verifica.assertThat(opzioneSelezionata("citta")).isEqualTo("Milano");
        verifica.assertThat(valoreCampo("dataInizio")).isEqualTo("2027-02-01");
        verifica.assertThat(valoreCampo("dataFine")).isEqualTo("2027-06-30");
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_4_dateInvertiteSonoRifiutateEPoiCorrette() {
        accedi(EMAIL_MARCO);
        apriModulo();

        compilaModulo(TRENTA_GIUGNO, PRIMO_FEBBRAIO);
        clicca("Conferma richiesta");
        attendiMessaggioErrore(ATTESA);

        SoftAssertions verifica = new SoftAssertions();
        verificaSulModulo(verifica);
        verifica.assertThat(messaggi()).as("messaggio in cima al modulo (SC_GR_2)").contains(MESSAGGIO_DATE_PE2);
        verificaDateEvidenziateEConservate(verifica, "2027-06-30", "2027-02-01");
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).as("checkpoint 1").isZero();

        impostaData("dataInizio", PRIMO_FEBBRAIO);
        impostaData("dataFine", TRENTA_GIUGNO);
        clicca("Conferma richiesta");
        attendiTitolo(TITOLO_ELENCO);

        verifica.assertThat(attendiMessaggio("Richiesta abitativa creata con successo")).isNotBlank();
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).as("checkpoint 2").isEqualTo(1);
        verifica.assertThat(database.conta(RICHIESTA_REGISTRATA, "U-GUEST-01", PRIMO_FEBBRAIO, TRENTA_GIUGNO))
                .isEqualTo(1);
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_5_dataDiFineUgualeAllaDataDiInizioNonERegistrata() {
        accedi(EMAIL_MARCO);
        apriModulo();

        compilaModulo(PRIMO_FEBBRAIO, PRIMO_FEBBRAIO);
        clicca("Conferma richiesta");
        attendiMessaggioErrore(ATTESA);

        SoftAssertions verifica = new SoftAssertions();
        verificaSulModulo(verifica);
        verifica.assertThat(testoPagina()).as("messaggio di errore sulle date").contains(FRAMMENTO_DATE);
        verificaDateEvidenziateEConservate(verifica, "2027-02-01", "2027-02-01");
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_6_erroreTecnicoNelSalvataggioNonRegistraLaRichiesta() {
        accedi(EMAIL_MARCO);
        apriModulo();
        database.revoca(PermessoRevocabile.INSERT_RICHIESTA_ABITATIVA);

        compilaModulo(PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Conferma richiesta");
        String errore = attendiMessaggioErrore(ATTESA);
        database.ripristinaPermessi();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("errore tecnico con invito a riprovare").containsIgnoringCase("riprova");
        verificaSulModulo(verifica);
        verifica.assertThat(testoPagina()).doesNotContain("Richiesta abitativa creata con successo");
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_7_annullaInterrompeLaCompilazione() {
        accedi(EMAIL_MARCO);
        apriModulo();

        compilaModulo(PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Annulla");
        attendiTitolo(TITOLO_ELENCO);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(testoComparso("Non hai ancora inserito richieste abitative"))
                .as("messaggio «Non hai ancora inserito richieste abitative» (flusso 3.a)").isTrue();
        verifica.assertThat(database.conta(RICHIESTE_DEL_GUEST, "U-GUEST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GR_1_8_guestPresentaUnaRichiestaValidaInAlPiuSettePassaggi() {
        accedi(EMAIL_MARCO);

        selezionaVoceMenu("Le mie richieste");
        cliccaNuovaRichiestaAbilitata();
        attendiTitolo(TITOLO_MODULO);
        compilaModulo(PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Conferma richiesta");
        attendiTitolo(TITOLO_ELENCO);
        String conferma = attendiMessaggio("Richiesta abitativa creata con successo");
        String codice = database.valore(CODICE_RICHIESTA, "U-GUEST-01");
        assertThat(codice).as("richiesta registrata per Marco Rossi").isNotNull();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(azioniUtente()).as("azioni dell'utente dalla dashboard (RNF_U_1)").isLessThanOrEqualTo(7);
        verifica.assertThat(codice).as("formato RA-AAAA-NNNN").matches("RA-\\d{4}-\\d{4}");
        verifica.assertThat(CODICI_DEL_DATASET).as("codice nuovo rispetto al dataset").doesNotContain(codice);
        verifica.assertThat(database.conta(RICHIESTA_REGISTRATA, "U-GUEST-01", PRIMO_FEBBRAIO, TRENTA_GIUGNO))
                .isEqualTo(1);
        verifica.assertThat(conferma).as("riepilogo della richiesta (RNF_U_2)")
                .contains(codice + " – Milano, Navigli – Dal 01/02/2027 al 30/06/2027 – Stato: Attiva");
        verifica.assertThat(riga(codice)).as("richiesta nell'elenco con stato «Attiva»").contains("Attiva");
        verifica.assertAll();
    }

    private void apriElencoRichieste() {
        selezionaVoceMenu("Le mie richieste");
        attendiTitolo(TITOLO_ELENCO);
    }

    private void apriModulo() {
        apriElencoRichieste();
        cliccaNuovaRichiestaAbilitata();
        attendiTitolo(TITOLO_MODULO);
    }

    /**
     * «Nuova richiesta» è attivo solo dopo la verifica di presentabilità
     * (TCS §2.3): si attende che la pagina l'abbia completata, come l'utente.
     */
    private void cliccaNuovaRichiestaAbilitata() {
        clicca(By.xpath("//a[normalize-space()='Nuova richiesta' and @aria-disabled='false']"));
    }

    private void compilaModulo(LocalDate inizio, LocalDate fine) {
        seleziona("citta", "Milano");
        seleziona("zona", "Navigli");
        impostaData("dataInizio", inizio);
        impostaData("dataFine", fine);
    }

    private void verificaModuloNonAperto(SoftAssertions verifica) {
        verifica.assertThat(presente(By.xpath("//h1[normalize-space()='" + TITOLO_MODULO + "']")))
                .as("la pagina «Crea richiesta abitativa» non viene aperta").isFalse();
        verifica.assertThat(driver.getCurrentUrl()).doesNotEndWith("/guest/richieste/nuova");
    }

    private void verificaSulModulo(SoftAssertions verifica) {
        verifica.assertThat(presente(By.xpath("//h1[normalize-space()='" + TITOLO_MODULO + "']")))
                .as("il sistema resta sulla pagina «Crea richiesta abitativa»").isTrue();
        verifica.assertThat(messaggi()).as("nessuna conferma").noneMatch(testo -> testo.contains("creata con successo"));
    }

    private void verificaDateEvidenziateEConservate(SoftAssertions verifica, String inizio, String fine) {
        verifica.assertThat(evidenziato("dataInizio")).as("data di inizio evidenziata").isTrue();
        verifica.assertThat(evidenziato("dataFine")).as("data di fine evidenziata").isTrue();
        verifica.assertThat(opzioneSelezionata("citta")).isEqualTo("Milano");
        verifica.assertThat(opzioneSelezionata("zona")).isEqualTo("Navigli");
        verifica.assertThat(valoreCampo("dataInizio")).isEqualTo(inizio);
        verifica.assertThat(valoreCampo("dataFine")).isEqualTo(fine);
    }
}
