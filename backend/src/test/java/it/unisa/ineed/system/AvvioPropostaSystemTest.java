package it.unisa.ineed.system;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import it.unisa.ineed.dataset.CaricatoreDataset.ScriptSetup;
import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;
import it.unisa.ineed.system.DatabaseDiTest.PermessoRevocabile;

/**
 * Test di sistema della suite TC_GM_1 – Avvio proposta di abbinamento (UC_GM_1,
 * TCS §3.3), con il Modulo AI reale tranne TC_GM_1.6 (server HTTP simulato,
 * scelta MA2). Con il Modulo AI reale i punteggi non sono deterministici: gli
 * oracoli verificano Host presenti ed esclusi, punteggio visibile e ordine
 * decrescente, e le scelte PG1/PG2 si riferiscono alla posizione osservata
 * (TCS §2.6). I metodi PR_P1_* applicano la procedura PR_P1 per RNF_P_1.
 */
class AvvioPropostaSystemTest extends SupportoTestDiSistema {

    private static final String EMAIL_LUIGI = "luigi@test.ineed.example";
    private static final String EMAIL_MARCO = "marco.rossi@test.ineed.example";

    private static final String TITOLO_RICHIESTE = "Richieste abitative attive";
    private static final String TITOLO_GRADUATORIA = "Graduatoria Host idonei";
    private static final String TITOLO_DETTAGLIO_HOST = "Dettaglio Host";
    private static final String RICHIESTA_MARCO = "RA-2027-0001";
    private static final String INVIA = "Invia proposta di abbinamento";
    private static final String CONFERMA_INVIO = "inviata con successo";

    /** Host del dataset della suite: identificativo, email e risposte chiuse D-01 – D-03 (TCS §2.5). */
    private record HostDelDataset(String idUtente, String email, List<String> risposteChiuse) {
    }

    private static final Map<String, HostDelDataset> HOST = Map.of(
            "Emanuele Russo", new HostDelDataset("U-HOST-01", "emanuele.russo@test.ineed.example", List.of(
                    "Non fumatore",
                    "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
                    "Disponibile a condividere gli spazi comuni")),
            "Paolo Ferri", new HostDelDataset("U-HOST-05", "paolo.ferri@test.ineed.example", List.of(
                    "Non fumatore",
                    "Preferisce mantenere tranquilli gli ambienti comuni dopo le 24:00",
                    "Disponibile a condividere gli spazi comuni")));

    private static final String PROPOSTE_TOTALI = "select count(*) from proposta_abbinamento";
    private static final String PROPOSTE_DELLA_RICHIESTA =
            "select count(*) from proposta_abbinamento where richiesta_id = ?";
    private static final String PROPOSTE_TRA = "select count(*) from proposta_abbinamento where richiesta_id = ? "
            + "and host_id = ?";
    private static final String RISPOSTE_DEL_CONVIVENTE =
            "select domanda_id, valore from risposta where convivente_id = ? order by domanda_id";
    private static final String PROPOSTE_DELL_HOST = "select count(*) from proposta_abbinamento where host_id = ?";
    private static final String PROPOSTE_PENDENTI_DELL_HOST = "select count(*) from proposta_abbinamento "
            + "where host_id = ? and stato = 'IN_ATTESA_RISPOSTA'";
    private static final String PROPOSTE_DEL_GUEST = "select count(*) from proposta_abbinamento p "
            + "join richiesta_abitativa r on r.codice = p.richiesta_id where r.guest_id = ?";
    private static final String PROPOSTA_REGISTRATA = "select count(*) from proposta_abbinamento "
            + "where richiesta_id = ? and host_id = ? and operator_id = 'U-OP-01' "
            + "and stato = 'IN_ATTESA_RISPOSTA' and esito_host = 'IN_ATTESA' and esito_guest = 'IN_ATTESA'";
    private static final String CODICE_PROPOSTA = "select codice from proposta_abbinamento where richiesta_id = ?";
    private static final String STATO_RICHIESTA = "select stato from richiesta_abitativa where codice = ?";
    private static final String STATO_PROPOSTA = "select stato from proposta_abbinamento where codice = ?";
    private static final String STATO_CONVIVENZA = "select stato from convivenza where codice = ?";

    private static final int COLONNA_HOST = 1;
    private static final int COLONNA_PUNTEGGIO = 4;
    private static final int RIPETIZIONI_PR_P1 = 5;

    @Override
    protected SuiteTest suite() {
        return SuiteTest.TC_GM_1;
    }

    @Test
    void TC_GM_1_1_richiestaAbbinataNonProduceUnaGraduatoria() {
        long proposteIniziali = database.conta(PROPOSTE_TOTALI);
        accedi(EMAIL_LUIGI);

        apriRichieste();
        List<String> codici = colonna(0);
        RispostaApi risposta = chiamaApi("GET", "/matching/richieste/RA-2027-0010/host-idonei", null);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(codici).as("RA-2027-0010 non compare tra le richieste attive")
                .isNotEmpty().doesNotContain("RA-2027-0010");
        verifica.assertThat(risposta.stato()).as("chiamata diretta rifiutata").isBetween(400, 499);
        verifica.assertThat(risposta.messaggio()).as("messaggio esplicito").isNotBlank();
        verifica.assertThat(risposta.corpo()).as("nessuna graduatoria").doesNotContain("hostIdonei");
        verifica.assertThat(database.conta(PROPOSTE_TOTALI)).isEqualTo(proposteIniziali);
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0010")).isEqualTo("ABBINATA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_2_nessunAlloggioNellAreaNonGeneraLaGraduatoria() {
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei("RA-2027-0003");
        String messaggio = attendiMessaggio("Host idonei");

        SoftAssertions verifica = new SoftAssertions();
        verificaAssenzaDiHostIdonei(verifica, messaggio);
        clicca("Torna alle richieste");
        verifica.assertThat(entro(() -> presente(By.xpath("//h1[normalize-space()='" + TITOLO_RICHIESTE + "']"))))
                .as("al passo 3 l'elenco delle richieste attive").isTrue();
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, "RA-2027-0003")).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0003")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_3_hostDellAreaTuttiImpegnatiNonGeneranoLaGraduatoria() {
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei("RA-2027-0006");
        String messaggio = attendiMessaggio("Host idonei");

        SoftAssertions verifica = new SoftAssertions();
        verificaAssenzaDiHostIdonei(verifica, messaggio);
        verifica.assertThat(testoPagina()).as("Giulia Bianchi e Chiara Galli escluse")
                .doesNotContain("Giulia Bianchi", "Chiara Galli");
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, "RA-2027-0006")).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0006")).isEqualTo("ATTIVA");
        verifica.assertThat(database.valore(STATO_PROPOSTA, "PA-2027-0005")).isEqualTo("IN_ATTESA_RISPOSTA");
        verifica.assertThat(database.valore(STATO_CONVIVENZA, "CV-2027-0002")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_4_hostImpegnatoDopoLaGraduatoriaNonRiceveLaProposta() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        database.eseguiSetup(ScriptSetup.IP2);
        apriDettaglioEInvia("Emanuele Russo");
        String errore = attendiMessaggioErrore(ATTESA);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("indisponibilità dell'Host (RF_GM_3, RNF_U_2)")
                .contains("Host").containsIgnoringCase("disponibile");
        verifica.assertThat(testoPagina()).doesNotContain(CONFERMA_INVIO);
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, RICHIESTA_MARCO)).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertThat(database.conta(PROPOSTE_DELL_HOST, "U-HOST-01")).as("solo PA-2027-0009").isEqualTo(1);
        verifica.assertThat(database.valore(STATO_PROPOSTA, "PA-2027-0009")).isEqualTo("IN_ATTESA_RISPOSTA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_5_guestGiaDestinatarioDiUnaPropostaNonRiceveLaProposta() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        database.eseguiSetup(ScriptSetup.IP3);
        apriDettaglioEInvia("Emanuele Russo");
        String errore = attendiMessaggioErrore(ATTESA);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("indisponibilità del Guest (RF_GM_3, RNF_U_2)")
                .contains("Guest").containsIgnoringCase("disponibile");
        verifica.assertThat(testoPagina()).doesNotContain(CONFERMA_INVIO);
        verifica.assertThat(database.conta(PROPOSTE_TRA, RICHIESTA_MARCO, "U-HOST-01")).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertThat(database.conta(PROPOSTE_DEL_GUEST, "U-GUEST-01")).as("solo PA-2027-0010").isEqualTo(1);
        verifica.assertThat(database.valore(STATO_PROPOSTA, "PA-2027-0010")).isEqualTo("IN_ATTESA_RISPOSTA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_6_erroreDelModuloAINonProduceLaGraduatoria() {
        richiediModuloAiSimulato();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        String errore = attendiMessaggioErrore(ATTESA_LUNGA);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("impossibilità di completare l'operazione e invito a riprovare (flusso 8.d)")
                .containsIgnoringCase("riprova");
        verifica.assertThat(righeTabella()).as("nessuna graduatoria né punteggio (RNF_IN_1)").isEmpty();
        verifica.assertThat(comandoPresente(INVIA)).isFalse();
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, RICHIESTA_MARCO)).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertThat(database.conta(PROPOSTE_PENDENTI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertThat(database.conta(PROPOSTE_PENDENTI_DELL_HOST, "U-HOST-05")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_7_erroreNelSalvataggioDellaPropostaNonLaRegistra() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        cliccaInRiga("Emanuele Russo", "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        database.revoca(PermessoRevocabile.INSERT_PROPOSTA_ABBINAMENTO);
        clicca(INVIA);
        String errore = attendiMessaggioErrore(ATTESA);
        database.ripristinaPermessi();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("impossibilità di completare l'operazione e invito a riprovare (flusso 8.d)")
                .containsIgnoringCase("riprova");
        verifica.assertThat(testoPagina()).as("nessuna conferma di invio").doesNotContain(CONFERMA_INVIO);
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, RICHIESTA_MARCO)).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertThat(database.conta(PROPOSTE_PENDENTI_DELL_HOST, "U-HOST-01")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_8_dalDettaglioHostTornaAlleRichiesteSenzaInviare() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        cliccaInRiga("Emanuele Russo", "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        clicca("Torna alle richieste");
        attendiTitolo(TITOLO_RICHIESTE);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(riga(RICHIESTA_MARCO)).as("richiesta ancora nell'elenco delle attive").isNotBlank();
        verifica.assertThat(database.conta(PROPOSTE_DELLA_RICHIESTA, RICHIESTA_MARCO)).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_9_unicoHostIdoneoRiceveLaProposta() {
        richiediModuloAiReale();
        database.eseguiSetup(ScriptSetup.HI3);
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        List<String> host = colonna(COLONNA_HOST);
        List<Double> punteggi = punteggi();
        apriDettaglioEInvia("Emanuele Russo");
        attendiMessaggio(CONFERMA_INVIO);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(host).as("solo Emanuele Russo; esclusi Paolo Ferri e Marta Verdi (RF_GM_1)")
                .containsExactly("Emanuele Russo");
        verifica.assertThat(punteggi).as("punteggio visibile in [0, 1] (RF_GM_2)").hasSize(1)
                .allSatisfy(punteggio -> assertThat(punteggio).isBetween(0.0, 1.0));
        verifica.assertThat(database.conta(PROPOSTA_REGISTRATA, RICHIESTA_MARCO, "U-HOST-01")).isEqualTo(1);
        verifica.assertThat(database.valore(STATO_RICHIESTA, RICHIESTA_MARCO)).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_10_invioAlPrimoHostDellaGraduatoria() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        CatturaModuloAi cattura = new CatturaModuloAi(configurazione.urlCatturaModuloAi());
        apriRichieste();
        cattura.azzera();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        List<String> host = colonna(COLONNA_HOST);
        List<Double> punteggi = punteggi();
        SoftAssertions verifica = new SoftAssertions();
        verificaGraduatoriaHI4(verifica, host, punteggi);
        assertThat(host).as("Host in prima posizione del dataset").isNotEmpty().first().isIn(HOST.keySet());
        HostDelDataset primo = HOST.get(host.get(0));
        List<JsonNode> scambi = cattura.scambi();
        CatturaModuloAi.salva(scambi, configurazione.cartellaEvidenze()
                .resolve("TC_GM_1.10-scambi-modulo-ai-" + configurazione.browser() + ".json"));
        verificaScambiConIlModuloAi(verifica, scambi, host, punteggi);

        cliccaInRiga(host.get(0), "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        attendiVisibile(By.xpath("//*[normalize-space()=" + letterale(host.get(0)) + "]"));
        verificaDettaglioHost(verifica, primo);
        verificaFattoriDiCompatibilita(verifica, punteggi.get(0), 1, host.size());
        clicca(INVIA);
        verifica.assertThat(attendiMessaggio(CONFERMA_INVIO)).as("conferma dell'invio (RNF_U_2)").isNotBlank();
        verifica.assertThat(database.conta(PROPOSTA_REGISTRATA, RICHIESTA_MARCO, primo.idUtente())).isEqualTo(1);

        String codice = database.valore(CODICE_PROPOSTA, RICHIESTA_MARCO);
        assertThat(codice).as("proposta registrata").isNotNull();
        esci();
        verificaPropostaNellElencoDi(verifica, primo.email(), codice);
        esci();
        verificaPropostaNellElencoDi(verifica, EMAIL_MARCO, codice);
        verifica.assertAll();
    }

    @Test
    void TC_GM_1_11_invioAlSecondoHostDopoLaConsultazioneDiPiuDettagli() {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);

        apriRichieste();
        cercaHostIdonei(RICHIESTA_MARCO);
        attendiGraduatoria();
        List<String> ordineIniziale = colonna(COLONNA_HOST);
        assertThat(ordineIniziale).as("graduatoria con almeno due Host (HI4)").hasSizeGreaterThanOrEqualTo(2);
        String primo = ordineIniziale.get(0);
        String secondo = ordineIniziale.get(1);

        cliccaInRiga(primo, "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        clicca("Torna alla graduatoria");
        attendiGraduatoria();
        List<String> ordineRipristinato = colonna(COLONNA_HOST);
        cliccaInRiga(secondo, "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        attendiVisibile(By.xpath("//*[normalize-space()=" + letterale(secondo) + "]"));
        clicca(INVIA);
        attendiMessaggio(CONFERMA_INVIO);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(ordineRipristinato).as("al passo 4 stesso ordinamento del passo 2 (flusso 6.a)")
                .isEqualTo(ordineIniziale);
        verifica.assertThat(HOST).as("Host in seconda posizione del dataset").containsKey(secondo);
        String idSecondo = HOST.containsKey(secondo) ? HOST.get(secondo).idUtente() : secondo;
        String idPrimo = HOST.containsKey(primo) ? HOST.get(primo).idUtente() : primo;
        verifica.assertThat(database.conta(PROPOSTA_REGISTRATA, RICHIESTA_MARCO, idSecondo)).isEqualTo(1);
        verifica.assertThat(database.conta(PROPOSTE_TRA, RICHIESTA_MARCO, idPrimo))
                .as("nessuna proposta con l'Host in prima posizione").isZero();
        verifica.assertAll();
    }

    @Test
    void PR_P1_TC_GM_1_9_graduatoriaEntroDieciSecondiInCinqueEsecuzioni() throws IOException {
        verificaPrestazioni("TC_GM_1.9", true);
    }

    @Test
    void PR_P1_TC_GM_1_10_graduatoriaEntroDieciSecondiInCinqueEsecuzioni() throws IOException {
        verificaPrestazioni("TC_GM_1.10", false);
    }

    @Test
    void PR_P1_TC_GM_1_11_graduatoriaEntroDieciSecondiInCinqueEsecuzioni() throws IOException {
        verificaPrestazioni("TC_GM_1.11", false);
    }

    // --- Passi comuni --------------------------------------------------------------

    private void apriRichieste() {
        selezionaVoceMenu("Richieste abitative");
        attendiTitolo(TITOLO_RICHIESTE);
        attendiFineCaricamento(ATTESA);
    }

    private void cercaHostIdonei(String codiceRichiesta) {
        cliccaInRiga(codiceRichiesta, "Cerca Host idonei");
        attendiTitolo(TITOLO_GRADUATORIA);
    }

    private void attendiGraduatoria() {
        attendiTitolo(TITOLO_GRADUATORIA);
        attendi(ATTESA_LUNGA).until(ExpectedConditions.presenceOfAllElementsLocatedBy(
                By.cssSelector("table tbody tr")));
    }

    private void apriDettaglioEInvia(String nomeHost) {
        cliccaInRiga(nomeHost, "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO_HOST);
        attendiVisibile(By.xpath("//*[normalize-space()=" + letterale(nomeHost) + "]"));
        clicca(INVIA);
    }

    private List<Double> punteggi() {
        return colonna(COLONNA_PUNTEGGIO).stream().map(Double::valueOf).toList();
    }

    private void verificaAssenzaDiHostIdonei(SoftAssertions verifica, String messaggio) {
        verifica.assertThat(messaggio).as("assenza di Host idonei (flusso 4.c)").containsIgnoringCase("Host idonei");
        verifica.assertThat(righeTabella()).as("nessuna graduatoria").isEmpty();
        verifica.assertThat(comandoPresente(INVIA)).as("«Invia proposta di abbinamento» non disponibile").isFalse();
    }

    private void verificaGraduatoriaHI4(SoftAssertions verifica, List<String> host, List<Double> punteggi) {
        verifica.assertThat(host).as("esattamente Emanuele Russo e Paolo Ferri; Marta Verdi esclusa (RF_GM_1)")
                .containsExactlyInAnyOrder("Emanuele Russo", "Paolo Ferri");
        verifica.assertThat(punteggi).as("un punteggio visibile per Host (RF_GM_2)").hasSameSizeAs(host)
                .allSatisfy(punteggio -> assertThat(punteggio).isBetween(0.0, 1.0));
        verifica.assertThat(punteggi).as("ordine di punteggio decrescente")
                .isSortedAccordingTo(Comparator.reverseOrder());
    }

    private void verificaDettaglioHost(SoftAssertions verifica, HostDelDataset host) {
        String pagina = testoPagina();
        verifica.assertThat(pagina).as("alloggio di Milano").contains("Milano");
        verifica.assertThat(pagina).as("risposte chiuse del questionario dell'Host (TCS §2.5)")
                .contains(host.risposteChiuse());
        verifica.assertThat(comandoPresente(INVIA)).isTrue();
    }

    /**
     * Oracolo di TC_GM_1.10 con il Modulo AI reale (RNF_IN_1): ogni richiesta JSON registrata
     * dall'intermediario è conforme al contratto docs/contratti/modulo-ai.md e contiene, per Marco
     * Rossi e per ciascuno degli Host idonei, le risposte alle domande D-01 – D-05 con i valori del
     * dataset (letti dal database); ogni risposta contiene un punteggio e l'ordine mostrato in
     * graduatoria è coerente con i punteggi restituiti.
     */
    private void verificaScambiConIlModuloAi(SoftAssertions verifica, List<JsonNode> scambi,
            List<String> host, List<Double> punteggi) {
        List<String> domandeAttese = List.of("D-01", "D-02", "D-03", "D-04", "D-05");
        Map<String, String> risposteMarco = database.coppie(RISPOSTE_DEL_CONVIVENTE, "U-GUEST-01");
        verifica.assertThat(risposteMarco.keySet()).as("risposte di Marco Rossi nel dataset")
                .containsExactlyInAnyOrderElementsOf(domandeAttese);
        verifica.assertThat(scambi).as("una richiesta al Modulo AI per ciascun Host idoneo")
                .hasSize(host.size());

        for (int posizione = 0; posizione < host.size(); posizione++) {
            HostDelDataset atteso = HOST.get(host.get(posizione));
            if (atteso == null) {
                continue;
            }
            Map<String, String> risposteHost = database.coppie(RISPOSTE_DEL_CONVIVENTE, atteso.idUtente());
            JsonNode scambio = scambi.stream()
                    .filter(candidato -> risposte(candidato.path("richiesta").path("risposteHost")).equals(risposteHost))
                    .findFirst().orElse(null);
            verifica.assertThat(scambio).as("richiesta con le risposte D-01 – D-05 di " + host.get(posizione))
                    .isNotNull();
            if (scambio == null) {
                continue;
            }
            JsonNode richiesta = scambio.path("richiesta");
            verifica.assertThat(scambio.path("percorso").asText()).as("endpoint del contratto")
                    .isEqualTo("/api/v1/compatibility");
            List<String> domande = new ArrayList<>();
            richiesta.path("domande").forEach(domanda -> {
                domande.add(domanda.path("idDomanda").asText());
                verifica.assertThat(domanda.has("testo") && domanda.path("opzioni").isArray())
                        .as("domanda " + domanda.path("idDomanda").asText() + " con testo e opzioni").isTrue();
            });
            verifica.assertThat(domande).as("domande D-01 – D-05 nella richiesta per " + host.get(posizione))
                    .containsExactlyInAnyOrderElementsOf(domandeAttese);
            verifica.assertThat(risposte(richiesta.path("risposteGuest")))
                    .as("risposte di Marco Rossi nella richiesta per " + host.get(posizione))
                    .isEqualTo(risposteMarco);
            verifica.assertThat(scambio.path("stato").asInt()).as("esito HTTP del Modulo AI").isEqualTo(200);
            JsonNode punteggio = scambio.path("risposta").path("score");
            verifica.assertThat(punteggio.isNumber()).as("punteggio nella risposta per " + host.get(posizione))
                    .isTrue();
            if (punteggio.isNumber() && posizione < punteggi.size()) {
                verifica.assertThat(punteggi.get(posizione)).as("punteggio mostrato per " + host.get(posizione)
                        + " coerente con quello restituito dal Modulo AI")
                        .isCloseTo(punteggio.asDouble(), org.assertj.core.data.Offset.offset(0.0051));
            }
        }
    }

    private static Map<String, String> risposte(JsonNode elenco) {
        Map<String, String> risultato = new java.util.TreeMap<>();
        elenco.forEach(risposta -> risultato.put(risposta.path("idDomanda").asText(), risposta.path("valore").asText()));
        return risultato;
    }

    /**
     * Fattori di compatibilità nel dettaglio Host (oracolo di TC_GM_1.10, SC_GM_1). Decisione del
     * team (INC-01): sono il punteggio di compatibilità calcolato per la graduatoria e la posizione
     * dell'Host. Il punteggio deve coincidere con quello mostrato in graduatoria per lo stesso Host.
     */
    private void verificaFattoriDiCompatibilita(SoftAssertions verifica, double punteggioInGraduatoria,
            int posizione, int totale) {
        String riquadro = driver.findElement(
                By.cssSelector("section[aria-label='Compatibilità con la richiesta']")).getText();
        verifica.assertThat(riquadro).as("punteggio di compatibilità uguale a quello della graduatoria")
                .contains("Punteggio di compatibilità: "
                        + String.format(java.util.Locale.ROOT, "%.2f", punteggioInGraduatoria));
        verifica.assertThat(riquadro).as("posizione dell'Host in graduatoria")
                .contains("Posizione in graduatoria: " + posizione + " di " + totale);
    }

    private void verificaPropostaNellElencoDi(SoftAssertions verifica, String email, String codice) {
        accedi(email);
        selezionaVoceMenu("Proposte di abbinamento");
        attendiTitolo("Proposte di abbinamento");
        verifica.assertThat(riga(codice)).as("proposta nell'elenco di " + email)
                .contains("In attesa delle risposte", "Visualizza dettaglio");
    }

    /**
     * Procedura PR_P1 (TCS §2.6): tempo tra il clic su «Cerca Host idonei» e la
     * comparsa della graduatoria, misurato 5 volte con il dataset ripristinato
     * prima di ogni ripetizione. I tempi sono salvati in PR_P1.csv tra le evidenze.
     */
    private void verificaPrestazioni(String testCase, boolean conSetupHI3) throws IOException {
        richiediModuloAiReale();
        accedi(EMAIL_LUIGI);
        List<Duration> tempi = new ArrayList<>();
        for (int ripetizione = 1; ripetizione <= RIPETIZIONI_PR_P1; ripetizione++) {
            database.ripristinaSuite(suite());
            if (conSetupHI3) {
                database.eseguiSetup(ScriptSetup.HI3);
            }
            apri("/operator");
            apriRichieste();
            tempi.add(misuraGraduatoria());
        }
        registraTempi(testCase, tempi);
        assertThat(tempi).as("graduatoria entro 10 secondi in 5 esecuzioni su 5 (RNF_P_1)")
                .hasSize(RIPETIZIONI_PR_P1)
                .allSatisfy(tempo -> assertThat(tempo).isLessThanOrEqualTo(LIMITE_RNF_P_1));
    }

    private Duration misuraGraduatoria() {
        By comando = By.xpath("//tr[td[normalize-space()='" + RICHIESTA_MARCO + "']]//a[normalize-space()='Cerca Host idonei']");
        WebElement cerca = attendi().until(ExpectedConditions.elementToBeClickable(comando));
        long inizio = System.nanoTime();
        cerca.click();
        new WebDriverWait(driver, ATTESA_LUNGA, Duration.ofMillis(50)).until(
                ExpectedConditions.presenceOfAllElementsLocatedBy(By.xpath(
                        "//h1[normalize-space()='" + TITOLO_GRADUATORIA + "']/following::table[1]//tbody/tr/td")));
        return Duration.ofNanos(System.nanoTime() - inizio);
    }

    private void registraTempi(String testCase, List<Duration> tempi) throws IOException {
        Path cartella = configurazione.cartellaEvidenze();
        Files.createDirectories(cartella);
        Path file = cartella.resolve("PR_P1.csv");
        StringBuilder righe = new StringBuilder();
        if (!Files.exists(file)) {
            righe.append("test_case;browser;ripetizione;millisecondi;entro_10_secondi").append(System.lineSeparator());
        }
        for (int indice = 0; indice < tempi.size(); indice++) {
            long millisecondi = tempi.get(indice).toMillis();
            righe.append(testCase).append(';').append(configurazione.browser()).append(';').append(indice + 1)
                    .append(';').append(millisecondi).append(';')
                    .append(millisecondi <= LIMITE_RNF_P_1.toMillis()).append(System.lineSeparator());
        }
        Files.writeString(file, righe, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
