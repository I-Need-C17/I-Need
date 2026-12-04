package it.unisa.ineed.system;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;

/**
 * Test di sistema della suite TC_GC_1 – Consultazione stato convivenze (UC_GC_1,
 * TCS §3.5). Ogni metodo esegue la scheda omonima sull'interfaccia web e
 * verifica l'oracolo. Dataset della suite TC_GC_1 (CV-2027-0001, CV-2027-0002,
 * CV-2026-0001) ripristinato prima di ogni test case.
 */
class ConsultazioneConvivenzeSystemTest extends SupportoTestDiSistema {

    private static final String EMAIL_JEAN_CLAUDE = "jean.claude@test.ineed.example";

    private static final String TITOLO_ELENCO = "Convivenze";
    private static final String TITOLO_DETTAGLIO = "Dettaglio convivenza";
    /** Etichetta implementata del ritorno all'elenco. */
    private static final String TORNA_ALL_ELENCO = "Torna all’elenco";
    private static final String NESSUN_RISULTATO =
            "Nessuna convivenza trovata per i criteri selezionati. Modifica i filtri e riprova.";
    private static final List<String> TUTTE = List.of("CV-2027-0001", "CV-2027-0002", "CV-2026-0001");

    private static final LocalDate PRIMO_FEBBRAIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate VENTOTTO_FEBBRAIO = LocalDate.of(2027, 2, 28);

    private static final String STATI_CONVIVENZE = "select string_agg(codice || ':' || stato, ',' order by codice) "
            + "from convivenza";
    private static final String STATI_INIZIALI = "CV-2026-0001:CONCLUSA,CV-2027-0001:ATTIVA,CV-2027-0002:ATTIVA";

    @Override
    protected SuiteTest suite() {
        return SuiteTest.TC_GC_1;
    }

    @Test
    void TC_GC_1_1_periodoDiInizioConAlPrecedenteADalNonEsegueLaRicerca() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        impostaData("filtro-inizio-da", VENTOTTO_FEBBRAIO);
        impostaData("filtro-inizio-a", PRIMO_FEBBRAIO);
        clicca("Applica filtri");
        String errore = attendiMessaggioErrore(ATTESA);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("la data «al» del periodo di inizio non può precedere la data «dal»")
                .contains("al").contains("dal").containsIgnoringCase("precedere");
        verifica.assertThat(colonna(0)).as("elenco non filtrato").containsExactlyInAnyOrderElementsOf(TUTTE);
        verifica.assertThat(opzioneSelezionata("filtro-stato")).isEqualTo("Tutti");
        verifica.assertThat(valoreCampo("filtro-inizio-da")).isEqualTo("2027-02-28");
        verifica.assertThat(valoreCampo("filtro-inizio-a")).isEqualTo("2027-02-01");
        verifica.assertThat(database.valore(STATI_CONVIVENZE)).isEqualTo(STATI_INIZIALI);
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_2_databaseNonDisponibileNonMostraUnElencoParziale() {
        accedi(EMAIL_JEAN_CLAUDE);
        ComandiCompose compose = new ComandiCompose(configurazione.fileCompose());
        SoftAssertions verifica = new SoftAssertions();
        compose.arresta("db");
        try {
            selezionaVoceMenu(TITOLO_ELENCO);
            String errore = attendiMessaggioErrore(ATTESA_LUNGA);
            attendiFineCaricamento(ATTESA_LUNGA);
            verifica.assertThat(errore).as("impossibilità di consultare i dati e invito a riprovare (flusso 2.c)")
                    .containsIgnoringCase("riprova");
            verifica.assertThat(righeTabella()).as("nessuna tabella parziale o vuota presentata come risultato")
                    .isEmpty();
        } finally {
            compose.avvia("db");
            database.attendiDisponibilita(Duration.ofMinutes(2));
        }
        verifica.assertThat(database.valore(STATI_CONVIVENZE)).as("convivenze invariate dopo il riavvio")
                .isEqualTo(STATI_INIZIALI);
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_3_filtroPerPeriodoDiInizio() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        impostaData("filtro-inizio-da", PRIMO_FEBBRAIO);
        impostaData("filtro-inizio-a", VENTOTTO_FEBBRAIO);
        applicaFiltri();

        SoftAssertions verifica = new SoftAssertions();
        verificaSoloCV0001(verifica);
        verifica.assertThat(valoreCampo("filtro-inizio-da")).isEqualTo("2027-02-01");
        verifica.assertThat(valoreCampo("filtro-inizio-a")).isEqualTo("2027-02-28");
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_4_filtroPerNominativoHost() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        scrivi("filtro-host", "Marta Verdi");
        applicaFiltri();

        SoftAssertions verifica = new SoftAssertions();
        verificaSoloCV0001(verifica);
        verifica.assertThat(valoreCampo("filtro-host")).isEqualTo("Marta Verdi");
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_5_nessunRisultatoPoiNuovaRicercaEDettaglio() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        seleziona("filtro-stato", "Conclusa");
        impostaData("filtro-inizio-da", PRIMO_FEBBRAIO);
        impostaData("filtro-inizio-a", VENTOTTO_FEBBRAIO);
        clicca("Applica filtri");
        String messaggio = attendiMessaggio("Nessuna convivenza trovata");

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(messaggio).as("messaggio di elenco vuoto (RS2)").isEqualTo(NESSUN_RISULTATO);
        verifica.assertThat(righeTabella()).as("tabella vuota").isEmpty();
        verifica.assertThat(opzioneSelezionata("filtro-stato")).isEqualTo("Conclusa");
        verifica.assertThat(valoreCampo("filtro-inizio-da")).isEqualTo("2027-02-01");
        verifica.assertThat(comandoPresente("Applica filtri") && comandoPresente("Reimposta filtri"))
                .as("«Applica filtri» e «Reimposta filtri» disponibili").isTrue();

        seleziona("filtro-stato", "Attiva");
        applicaFiltri();
        verificaSoloCV0001(verifica);

        cliccaInRiga("CV-2027-0001", "Visualizza dettaglio");
        verificaDettaglioCV0001(verifica);
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_6_elencoCompletoDettaglioERitorno() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(colonna(0)).as("tutte e tre le convivenze").containsExactlyInAnyOrderElementsOf(TUTTE);
        verifica.assertThat(riga("CV-2027-0001")).contains("Marta Verdi", "Andrea Neri", "01/02/2027", "31/07/2027",
                "Attiva");
        verifica.assertThat(riga("CV-2027-0002")).contains("Chiara Galli", "Davide Moretti", "01/03/2027",
                "31/08/2027", "Attiva");
        verifica.assertThat(riga("CV-2026-0001")).contains("Giulia Bianchi", "Sara", "01/03/2026", "31/08/2026",
                "Conclusa");

        cliccaInRiga("CV-2027-0001", "Visualizza dettaglio");
        verificaDettaglioCV0001(verifica);
        clicca(TORNA_ALL_ELENCO);
        attendiTitolo(TITOLO_ELENCO);
        attendiFineCaricamento(ATTESA);
        verifica.assertThat(colonna(0)).as("al passo 3 la tabella completa").containsExactlyInAnyOrderElementsOf(TUTTE);
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_7_filtroPerStatoAttiva() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        seleziona("filtro-stato", "Attiva");
        applicaFiltri();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(entro(() -> Set.copyOf(colonna(0)).equals(Set.of("CV-2027-0001", "CV-2027-0002"))))
                .as("solo le convivenze ATTIVE CV-2027-0001 e CV-2027-0002").isTrue();
        verifica.assertThat(opzioneSelezionata("filtro-stato")).isEqualTo("Attiva");
        verifica.assertAll();
    }

    @Test
    void TC_GC_1_8_filtroPerStatoConclusaEDettaglioDelloStorico() {
        accedi(EMAIL_JEAN_CLAUDE);
        apriElenco();

        seleziona("filtro-stato", "Conclusa");
        applicaFiltri();
        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(entro(() -> colonna(0).equals(List.of("CV-2026-0001"))))
                .as("solo la convivenza CONCLUSA CV-2026-0001").isTrue();
        verifica.assertThat(riga("CV-2026-0001")).contains("Giulia Bianchi", "Sara", "01/03/2026", "31/08/2026");

        cliccaInRiga("CV-2026-0001", "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO);
        attendiVisibile(By.cssSelector("section[aria-label='Informazioni sulla convivenza']"));
        verifica.assertThat(testoPagina()).as("dettaglio consultabile con stato «Conclusa» (RNF_A_3)")
                .contains("CV-2026-0001", "Conclusa");
        verifica.assertAll();
    }

    private void apriElenco() {
        selezionaVoceMenu(TITOLO_ELENCO);
        attendiTitolo(TITOLO_ELENCO);
        attendiFineCaricamento(ATTESA);
        attendiVisibile(By.cssSelector("table tbody tr"));
    }

    private void applicaFiltri() {
        clicca("Applica filtri");
        attendiFineCaricamento(ATTESA);
        attendi().until(browser -> comandoPresente("Applica filtri"));
    }

    private void verificaSoloCV0001(SoftAssertions verifica) {
        verifica.assertThat(entro(() -> colonna(0).equals(List.of("CV-2027-0001"))))
                .as("solo CV-2027-0001 nell'elenco filtrato").isTrue();
        verifica.assertThat(riga("CV-2027-0001")).contains("Marta Verdi", "Andrea Neri", "01/02/2027", "31/07/2027",
                "Attiva");
    }

    private void verificaDettaglioCV0001(SoftAssertions verifica) {
        attendiTitolo(TITOLO_DETTAGLIO);
        attendiVisibile(By.cssSelector("section[aria-label='Informazioni sulla convivenza']"));
        verifica.assertThat(testoPagina()).as("dettaglio di CV-2027-0001").contains("CV-2027-0001", "Marta Verdi",
                "Andrea Neri", "Via Vigevano 8", "Milano – Navigli", "Stanza singola", "01/02/2027", "31/07/2027",
                "Attiva");
        verifica.assertThat(comandoPresente(TORNA_ALL_ELENCO)).as("pulsante «Torna all'elenco»").isTrue();
    }
}
