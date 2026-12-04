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
 * Test di sistema della suite TC_GA_1 – Registrazione abitazione (UC_GA_1,
 * TCS §3.2). Ogni metodo esegue la scheda omonima sull'interfaccia web e
 * verifica l'oracolo, compreso lo stato finale del database. Dataset della
 * suite TC_GA_1 (senza l'alloggio di Emanuele Russo) ripristinato prima di ogni
 * test case.
 */
class RegistrazioneAlloggioSystemTest extends SupportoTestDiSistema {

    private static final String EMAIL_GIULIA = "giulia.bianchi@test.ineed.example";
    private static final String EMAIL_EMANUELE = "emanuele.russo@test.ineed.example";

    private static final String TITOLO_ABITAZIONE = "La mia abitazione";
    private static final String TITOLO_MODULO = "Inserisci abitazione";
    private static final String INDIRIZZO = "Via Ripa di Porta Ticinese 25";
    private static final String TIPOLOGIA = "Stanza singola in appartamento condiviso";
    private static final String MESSAGGIO_PERIODO = "Il periodo di disponibilità non è valido: la data di fine deve "
            + "essere successiva alla data di inizio. Correggi le date per proseguire";

    private static final LocalDate PRIMO_FEBBRAIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate TRENTA_GIUGNO = LocalDate.of(2027, 6, 30);

    private static final String ALLOGGI_DELL_HOST = "select count(*) from alloggio where host_id = ?";
    private static final String ALLOGGI_TOTALI = "select count(*) from alloggio";
    private static final String DATI_ALLOGGIO = "select concat_ws('|', indirizzo, tipologia, data_inizio_disponibilita, "
            + "data_fine_disponibilita, stato, area_geografica_id) from alloggio where codice = ?";
    private static final String ALLOGGIO_REGISTRATO = "select count(*) from alloggio where host_id = ? "
            + "and area_geografica_id = 'AG-MI-NAVIGLI' and indirizzo = ? and tipologia = ? "
            + "and data_inizio_disponibilita = ? and data_fine_disponibilita = ? and stato = 'DISPONIBILE'";
    private static final String CODICE_ALLOGGIO = "select codice from alloggio where host_id = ?";

    /** Codici degli alloggi del dataset comune (TCS §2.5); AL-2027-0001 è assente nella suite TC_GA_1. */
    private static final List<String> CODICI_DEL_DATASET =
            List.of("AL-2026-0001", "AL-2027-0003", "AL-2027-0004", "AL-2027-0005");

    private static final String CORPO_REGISTRAZIONE_GIULIA = """
            {"idArea":"AG-MI-CITTASTUDI","indirizzo":"Via Giovanni Pacini 16",\
            "tipologia":"Stanza singola in appartamento condiviso",\
            "dataInizioDisponibilita":"2027-03-01","dataFineDisponibilita":"2027-07-31"}""";

    @Override
    protected SuiteTest suite() {
        return SuiteTest.TC_GA_1;
    }

    @Test
    void TC_GA_1_1_hostConAlloggioNonPuoRegistrarneUnAltro() {
        String datiIniziali = database.valore(DATI_ALLOGGIO, "AL-2026-0001");
        long alloggiIniziali = database.conta(ALLOGGI_TOTALI);
        accedi(EMAIL_GIULIA);

        selezionaVoceMenu(TITOLO_ABITAZIONE);
        attendiTitolo(TITOLO_ABITAZIONE);
        attendiVisibile(By.xpath("//*[normalize-space()='AL-2026-0001']"));
        RispostaApi risposta = chiamaApi("POST", "/abitazione", CORPO_REGISTRAZIONE_GIULIA);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(testoPagina()).as("alloggio AL-2026-0001 con i suoi dati")
                .contains("Milano, Città Studi", "Via Giovanni Pacini 14", "Disponibile");
        verifica.assertThat(comandoPresente("Inserisci abitazione")).as("pulsante «Inserisci abitazione» assente")
                .isFalse();
        verifica.assertThat(risposta.stato()).as("registrazione rifiutata").isBetween(400, 499);
        verifica.assertThat(risposta.messaggio()).as("messaggio sull'alloggio già registrato (RNF_U_2)")
                .containsIgnoringCase("alloggio").containsIgnoringCase("registrato");
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-02")).isEqualTo(1);
        verifica.assertThat(database.valore(DATI_ALLOGGIO, "AL-2026-0001")).isEqualTo(datiIniziali);
        verifica.assertThat(database.conta(ALLOGGI_TOTALI)).isEqualTo(alloggiIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_2_indirizzoVuotoNonRegistraLAlloggio() {
        accedi(EMAIL_EMANUELE);
        apriModulo();

        compilaModulo("", PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Conferma inserimento");
        attendiVisibile(By.cssSelector("#indirizzo.is-invalid"));

        SoftAssertions verifica = new SoftAssertions();
        verificaSulModulo(verifica);
        verifica.assertThat(testoPagina()).as("messaggio che indica il campo da valorizzare")
                .containsIgnoringCase("indirizzo");
        verifica.assertThat(evidenziato("indirizzo")).as("campo «Indirizzo» evidenziato").isTrue();
        verificaValoriConservati(verifica, "", "2027-02-01", "2027-06-30");
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_3_periodoInvertitoERifiutatoEPoiCorretto() {
        accedi(EMAIL_EMANUELE);
        apriModulo();

        compilaModulo(INDIRIZZO, TRENTA_GIUGNO, PRIMO_FEBBRAIO);
        clicca("Conferma inserimento");
        attendiVisibile(By.cssSelector("#dataFineDisponibilita.is-invalid"));

        SoftAssertions verifica = new SoftAssertions();
        verificaSulModulo(verifica);
        verificaPeriodoNonValido(verifica);
        verificaValoriConservati(verifica, INDIRIZZO, "2027-06-30", "2027-02-01");
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).as("checkpoint 1").isZero();

        impostaData("dataInizioDisponibilita", PRIMO_FEBBRAIO);
        impostaData("dataFineDisponibilita", TRENTA_GIUGNO);
        verifica.assertThat(entro(() -> !evidenziato("dataInizioDisponibilita") && !evidenziato("dataFineDisponibilita")))
                .as("evidenziazione rimossa dopo la nuova data di fine (SC_GA_2)").isTrue();
        verifica.assertThat(entro(() -> !testoPagina().contains(MESSAGGIO_PERIODO)))
                .as("messaggio rimosso dopo la nuova data di fine (SC_GA_2)").isTrue();

        clicca("Conferma inserimento");
        attendiTitolo(TITOLO_ABITAZIONE);
        verifica.assertThat(attendiMessaggio("Abitazione inserita con successo")).isNotBlank();
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).as("checkpoint 2").isEqualTo(1);
        verifica.assertThat(database.conta(ALLOGGIO_REGISTRATO, "U-HOST-01", INDIRIZZO, TIPOLOGIA,
                PRIMO_FEBBRAIO, TRENTA_GIUGNO)).isEqualTo(1);
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_4_dataDiFineUgualeAllaDataDiInizioNonERegistrata() {
        accedi(EMAIL_EMANUELE);
        apriModulo();

        compilaModulo(INDIRIZZO, PRIMO_FEBBRAIO, PRIMO_FEBBRAIO);
        clicca("Conferma inserimento");
        attendiVisibile(By.cssSelector("#dataFineDisponibilita.is-invalid"));

        SoftAssertions verifica = new SoftAssertions();
        verificaSulModulo(verifica);
        verifica.assertThat(testoPagina()).as("messaggio di errore sul periodo di disponibilità")
                .contains("la data di fine deve essere successiva alla data di inizio");
        verifica.assertThat(evidenziato("dataInizioDisponibilita")).isTrue();
        verifica.assertThat(evidenziato("dataFineDisponibilita")).isTrue();
        verificaValoriConservati(verifica, INDIRIZZO, "2027-02-01", "2027-02-01");
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_5_erroreTecnicoNelSalvataggioNonRegistraLAlloggio() {
        accedi(EMAIL_EMANUELE);
        apriModulo();
        database.revoca(PermessoRevocabile.INSERT_ALLOGGIO);

        compilaModulo(INDIRIZZO, PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Conferma inserimento");
        String errore = attendiMessaggioErrore(ATTESA);
        database.ripristinaPermessi();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("mancata registrazione con invito a riprovare (flusso 5.c)")
                .containsIgnoringCase("riprova");
        verificaSulModulo(verifica);
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_6_annullaInterrompeLInserimento() {
        accedi(EMAIL_EMANUELE);
        apriModulo();

        compilaModulo(INDIRIZZO, PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Annulla");
        attendiTitolo(TITOLO_ABITAZIONE);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(testoComparso("Non hai ancora inserito un'abitazione"))
                .as("messaggio della pagina «La mia abitazione» (flusso 4.a)").isTrue();
        verifica.assertThat(database.conta(ALLOGGI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GA_1_7_hostRegistraUnAlloggioValido() {
        accedi(EMAIL_EMANUELE);
        apriModulo();

        compilaModulo(INDIRIZZO, PRIMO_FEBBRAIO, TRENTA_GIUGNO);
        clicca("Conferma inserimento");
        attendiTitolo(TITOLO_ABITAZIONE);
        String conferma = attendiMessaggio("Abitazione inserita con successo");
        String codice = database.valore(CODICE_ALLOGGIO, "U-HOST-01");
        assertThat(codice).as("alloggio registrato per Emanuele Russo").isNotNull();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(codice).as("formato AL-AAAA-NNNN").matches("AL-\\d{4}-\\d{4}");
        verifica.assertThat(CODICI_DEL_DATASET).as("codice nuovo rispetto al dataset").doesNotContain(codice);
        verifica.assertThat(database.conta(ALLOGGIO_REGISTRATO, "U-HOST-01", INDIRIZZO, TIPOLOGIA,
                PRIMO_FEBBRAIO, TRENTA_GIUGNO)).isEqualTo(1);
        verifica.assertThat(conferma).as("riepilogo dell'abitazione (RNF_U_2)").contains(codice
                + " – Milano, Navigli, Via Ripa di Porta Ticinese 25 – Stanza singola in appartamento condiviso"
                + " – Dal 01/02/2027 al 30/06/2027 – Stato: Disponibile");
        verifica.assertThat(testoPagina()).as("alloggio con stato «Disponibile»").contains(codice, "Disponibile");
        verifica.assertAll();
    }

    private void apriModulo() {
        selezionaVoceMenu(TITOLO_ABITAZIONE);
        attendiTitolo(TITOLO_ABITAZIONE);
        clicca("Inserisci abitazione");
        attendiTitolo(TITOLO_MODULO);
    }

    private void compilaModulo(String indirizzo, LocalDate inizio, LocalDate fine) {
        seleziona("idCitta", "Milano");
        seleziona("idZona", "Navigli");
        scrivi("indirizzo", indirizzo);
        seleziona("tipologia", TIPOLOGIA);
        impostaData("dataInizioDisponibilita", inizio);
        impostaData("dataFineDisponibilita", fine);
    }

    private void verificaSulModulo(SoftAssertions verifica) {
        verifica.assertThat(presente(By.xpath("//h1[normalize-space()='" + TITOLO_MODULO + "']")))
                .as("il sistema resta sulla pagina «Inserisci abitazione»").isTrue();
        verifica.assertThat(testoPagina()).as("nessuna conferma").doesNotContain("Abitazione inserita con successo");
    }

    private void verificaPeriodoNonValido(SoftAssertions verifica) {
        verifica.assertThat(testoPagina()).as("messaggio sul periodo (SC_GA_2)").contains(MESSAGGIO_PERIODO);
        verifica.assertThat(evidenziato("dataInizioDisponibilita")).as("data di inizio evidenziata").isTrue();
        verifica.assertThat(evidenziato("dataFineDisponibilita")).as("data di fine evidenziata").isTrue();
    }

    private void verificaValoriConservati(SoftAssertions verifica, String indirizzo, String inizio, String fine) {
        verifica.assertThat(opzioneSelezionata("idCitta")).isEqualTo("Milano");
        verifica.assertThat(opzioneSelezionata("idZona")).isEqualTo("Navigli");
        verifica.assertThat(valoreCampo("indirizzo")).isEqualTo(indirizzo);
        verifica.assertThat(opzioneSelezionata("tipologia")).isEqualTo(TIPOLOGIA);
        verifica.assertThat(valoreCampo("dataInizioDisponibilita")).isEqualTo(inizio);
        verifica.assertThat(valoreCampo("dataFineDisponibilita")).isEqualTo(fine);
    }
}
