package it.unisa.ineed.system;

import java.util.List;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;

import it.unisa.ineed.dataset.CaricatoreDataset.SuiteTest;
import it.unisa.ineed.system.DatabaseDiTest.PermessoRevocabile;

/**
 * Test di sistema della suite TC_GM_2 – Risposta alla proposta di abbinamento
 * (UC_GM_2, TCS §3.4). Ogni metodo esegue la scheda omonima sull'interfaccia
 * web e verifica l'oracolo, compreso lo stato finale del database. Dataset della
 * suite TC_GM_2 (con PA-2027-0006) ripristinato prima di ogni test case.
 */
class RispostaPropostaSystemTest extends SupportoTestDiSistema {

    private static final String EMAIL_LUCA = "luca@test.ineed.example";
    private static final String EMAIL_MARCO = "marco.rossi@test.ineed.example";
    private static final String EMAIL_EMANUELE = "emanuele.russo@test.ineed.example";

    private static final String TITOLO_ELENCO = "Proposte di abbinamento";
    private static final String TITOLO_DETTAGLIO = "Dettaglio proposta di abbinamento";
    /** Etichetta implementata del ritorno all'elenco (TCS §2.3: «Torna alle proposte»). */
    private static final String TORNA_ALL_ELENCO = "Torna all’elenco";
    private static final String ACCETTA = "Accetta proposta";
    private static final String RIFIUTA = "Rifiuta proposta";
    private static final String MESSAGGIO_CONVIVENZA_ATTIVATA = "Proposta di abbinamento accettata con successo. "
            + "Entrambi i conviventi hanno accettato la proposta e la convivenza è stata attivata.";
    private static final String MESSAGGIO_RIFIUTO_GUEST = "Proposta di abbinamento rifiutata con successo. "
            + "La tua richiesta abitativa è nuovamente disponibile per futuri abbinamenti.";

    private static final List<String> RISPOSTE_EMANUELE = List.of("Non fumatore",
            "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
            "Disponibile a condividere gli spazi comuni");
    private static final List<String> RISPOSTE_MARCO = RISPOSTE_EMANUELE;
    private static final List<String> RISPOSTE_GIULIA = List.of("Non fumatrice",
            "Preferisce mantenere tranquilli gli ambienti comuni dopo le 22:00",
            "Disponibile a condividere gli spazi comuni");

    private static final String STATO_ED_ESITI = "select concat_ws('|', stato, esito_host, esito_guest) "
            + "from proposta_abbinamento where codice = ?";
    private static final String STATO_RICHIESTA = "select stato from richiesta_abitativa where codice = ?";
    private static final String CONVIVENZE_TOTALI = "select count(*) from convivenza";
    private static final String CONVIVENZE_DELLA_PROPOSTA = "select count(*) from convivenza where proposta_id = ?";
    private static final String PROPOSTE_CON_CODICE = "select count(*) from proposta_abbinamento where codice = ?";
    private static final String RICHIESTE_CON_CODICE = "select count(*) from richiesta_abitativa where codice = ?";
    private static final String CONVIVENZA_ATTIVATA = "select codice from convivenza where proposta_id = ? "
            + "and host_id = 'U-HOST-02' and guest_id = 'U-GUEST-02' and alloggio_id = 'AL-2026-0001' "
            + "and data_inizio = '2027-02-01' and data_fine_prevista = '2027-06-30' and stato = 'ATTIVA'";

    private static final String PA_0005_INIZIALE = "IN_ATTESA_RISPOSTA|ACCETTATA|IN_ATTESA";
    private static final List<String> CODICI_CONVIVENZE_DEL_DATASET =
            List.of("CV-2026-0001", "CV-2027-0001", "CV-2027-0002");

    @Override
    protected SuiteTest suite() {
        return SuiteTest.TC_GM_2;
    }

    @Test
    void TC_GM_2_1_utenteNonDestinatarioNonPuoRispondere() {
        long convivenzeIniziali = database.conta(CONVIVENZE_TOTALI);
        accedi(EMAIL_MARCO);

        apriElenco();
        List<String> codici = colonna(0);
        apri("/guest/proposte/PA-2027-0005");
        attendiTitolo(TITOLO_DETTAGLIO);
        String errore = attendiMessaggioErrore(ATTESA);
        RispostaApi risposta = chiamaApi("POST", "/matching/proposte/PA-2027-0005/accetta", null);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(codici).as("PA-2027-0005 non compare tra le proposte di Marco").doesNotContain("PA-2027-0005");
        verifica.assertThat(errore).as("accesso negato mostrato all'utente").isNotBlank();
        verifica.assertThat(presente(By.cssSelector("section[aria-label='Informazioni sulla proposta']")))
                .as("dettaglio non mostrato").isFalse();
        verificaPulsantiDiRisposta(verifica, false);
        verifica.assertThat(risposta.stato()).as("accesso negato (HTTP 403, RNF_A_1)").isEqualTo(403);
        verificaPropostaPA0005Invariata(verifica, convivenzeIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_2_propostaGiaRifiutataNonAccettaRisposte() {
        String statoIniziale = database.valore(STATO_ED_ESITI, "PA-2027-0002");
        accedi(EMAIL_LUCA);

        apriElenco();
        String rigaElenco = riga("PA-2027-0002");
        apriDettaglio("PA-2027-0002");
        String dettaglio = testoPagina();
        RispostaApi risposta = chiamaApi("POST", "/matching/proposte/PA-2027-0002/accetta", null);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(rigaElenco).as("stato «Rifiutata» nell'elenco").contains("Rifiutata");
        verifica.assertThat(dettaglio).as("stato «Rifiutata» nel dettaglio").contains("Rifiutata");
        verificaPulsantiDiRisposta(verifica, false);
        verifica.assertThat(risposta.stato()).as("comando rifiutato").isBetween(400, 499);
        verifica.assertThat(risposta.messaggio()).as("messaggio esplicito").isNotBlank();
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0002")).isEqualTo(statoIniziale)
                .isEqualTo("RIFIUTATA|RIFIUTATA|IN_ATTESA");
        verifica.assertThat(database.conta(CONVIVENZE_DELLA_PROPOSTA, "PA-2027-0002")).isZero();
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_3_erroreTecnicoNellaRegistrazioneDellaRisposta() {
        long convivenzeIniziali = database.conta(CONVIVENZE_TOTALI);
        accedi(EMAIL_LUCA);

        apriElenco();
        apriDettaglio("PA-2027-0005");
        database.revoca(PermessoRevocabile.UPDATE_PROPOSTA_ABBINAMENTO);
        clicca(ACCETTA);
        String errore = attendiMessaggioErrore(ATTESA);
        database.ripristinaPermessi();

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(errore).as("impossibilità di completare l'operazione e invito a riprovare (flusso 6.d)")
                .containsIgnoringCase("riprova");
        verifica.assertThat(testoPagina()).as("nessuna conferma di accettazione")
                .doesNotContain("accettata con successo", "Accettazione registrata");
        verificaPropostaPA0005Invariata(verifica, convivenzeIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_4_hostAccettaPerPrimo() {
        accedi(EMAIL_EMANUELE);

        apriElenco();
        apriDettaglio("PA-2027-0006");
        SoftAssertions verifica = new SoftAssertions();
        verificaDettaglio(verifica, "Via Ripa di Porta Ticinese 25", "Navigli", "Marco Rossi", "Guest",
                RISPOSTE_MARCO);
        clicca(ACCETTA);
        String messaggio = attendiMessaggio("Accettazione registrata");

        verifica.assertThat(messaggio).as("accettazione e risposta dell'altra parte ancora necessaria (RNF_U_2)")
                .containsIgnoringCase("altra parte");
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0006"))
                .as("esitoHost ACCETTATA, proposta ancora pendente (flusso 7.a)")
                .isEqualTo("IN_ATTESA_RISPOSTA|ACCETTATA|IN_ATTESA");
        verifica.assertThat(database.conta(CONVIVENZE_DELLA_PROPOSTA, "PA-2027-0006")).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0001")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_5_annullaIlRifiutoSenzaRispondere() {
        long convivenzeIniziali = database.conta(CONVIVENZE_TOTALI);
        accedi(EMAIL_LUCA);

        apriElenco();
        apriDettaglio("PA-2027-0005");
        clicca(RIFIUTA);
        attendiVisibile(By.xpath("//*[@role='dialog']//h2[normalize-space()='Conferma rifiuto proposta']"));
        clicca(By.xpath("//*[@role='dialog']//button[normalize-space()='Annulla']"));

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(entro(() -> !presente(By.cssSelector("[role='dialog']"))))
                .as("finestra di dialogo chiusa").isTrue();
        verifica.assertThat(presente(By.xpath("//h1[normalize-space()='" + TITOLO_DETTAGLIO + "']")))
                .as("resta sul dettaglio").isTrue();
        verificaPulsantiDiRisposta(verifica, true);
        verificaPropostaPA0005Invariata(verifica, convivenzeIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_6_tornaAllElencoSenzaRispondere() {
        long convivenzeIniziali = database.conta(CONVIVENZE_TOTALI);
        accedi(EMAIL_LUCA);

        apriElenco();
        apriDettaglio("PA-2027-0005");
        clicca(TORNA_ALL_ELENCO);
        attendiTitolo(TITOLO_ELENCO);

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(riga("PA-2027-0005")).as("stato «In attesa delle risposte» (flusso 5.c)")
                .contains("In attesa delle risposte");
        verificaPropostaPA0005Invariata(verifica, convivenzeIniziali);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_7_guestAccettaPerPrimo() {
        accedi(EMAIL_MARCO);

        apriElenco();
        apriDettaglio("PA-2027-0006");
        SoftAssertions verifica = new SoftAssertions();
        verificaDettaglio(verifica, "Via Ripa di Porta Ticinese 25", "Navigli", "Emanuele Russo", "Host",
                RISPOSTE_EMANUELE);
        clicca(ACCETTA);
        String messaggio = attendiMessaggio("Accettazione registrata");

        verifica.assertThat(messaggio).as("accettazione e risposta dell'altra parte mancante (flusso 7.a, RNF_U_2)")
                .containsIgnoringCase("altra parte");
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0006"))
                .isEqualTo("IN_ATTESA_RISPOSTA|IN_ATTESA|ACCETTATA");
        verifica.assertThat(database.conta(CONVIVENZE_DELLA_PROPOSTA, "PA-2027-0006")).isZero();
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0001")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_8_guestRifiutaPerPrimo() {
        accedi(EMAIL_MARCO);

        apriElenco();
        apriDettaglio("PA-2027-0006");
        confermaRifiuto();
        attendiTitolo(TITOLO_ELENCO);
        String messaggio = attendiMessaggio("rifiutata con successo");

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(messaggio).as("conferma del rifiuto (RNF_U_2)").isNotBlank();
        verifica.assertThat(riga("PA-2027-0006")).as("stato «Rifiutata» nell'elenco").contains("Rifiutata");
        verificaPulsantiDiRisposta(verifica, false);
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0006")).as("flusso 5.b")
                .isEqualTo("RIFIUTATA|IN_ATTESA|RIFIUTATA");
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0001")).isEqualTo("ATTIVA");
        verifica.assertThat(database.conta(CONVIVENZE_DELLA_PROPOSTA, "PA-2027-0006")).isZero();
        verifica.assertThat(database.conta(PROPOSTE_CON_CODICE, "PA-2027-0006")).as("RNF_A_3").isEqualTo(1);
        verifica.assertThat(database.conta(RICHIESTE_CON_CODICE, "RA-2027-0001")).as("RNF_A_3").isEqualTo(1);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_9_guestAccettaLaPropostaGiaAccettataDallHost() {
        accedi(EMAIL_LUCA);

        apriElenco();
        apriDettaglio("PA-2027-0005");
        SoftAssertions verifica = new SoftAssertions();
        verificaDettaglio(verifica, "Via Giovanni Pacini 14", "Città Studi", "Giulia Bianchi", "Host",
                RISPOSTE_GIULIA);
        clicca(ACCETTA);
        attendiMessaggio("accettata con successo");

        verifica.assertThat(messaggi()).as("messaggio di convivenza attivata (RNF_U_2)")
                .contains(MESSAGGIO_CONVIVENZA_ATTIVATA);
        verifica.assertThat(presente(By.cssSelector("section[aria-label='Riepilogo convivenza attivata']")))
                .as("riepilogo della convivenza").isTrue();
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0005"))
                .isEqualTo("ACCETTATA|ACCETTATA|ACCETTATA");
        String convivenza = database.valore(CONVIVENZA_ATTIVATA, "PA-2027-0005");
        verifica.assertThat(convivenza).as("convivenza Giulia Bianchi – Luca, AL-2026-0001, ATTIVA").isNotNull();
        verifica.assertThat(convivenza).as("formato CV-AAAA-NNNN").matches("CV-\\d{4}-\\d{4}");
        verifica.assertThat(CODICI_CONVIVENZE_DEL_DATASET).as("codice nuovo rispetto al dataset")
                .doesNotContain(convivenza);
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0004")).isEqualTo("ABBINATA");
        verifica.assertThat(database.conta(PROPOSTE_CON_CODICE, "PA-2027-0005")).as("RNF_A_3").isEqualTo(1);
        verifica.assertAll();
    }

    @Test
    void TC_GM_2_10_guestRifiutaLaPropostaGiaAccettataDallHost() {
        long convivenzeIniziali = database.conta(CONVIVENZE_TOTALI);
        accedi(EMAIL_LUCA);

        apriElenco();
        apriDettaglio("PA-2027-0005");
        confermaRifiuto();
        attendiTitolo(TITOLO_ELENCO);
        attendiMessaggio("rifiutata con successo");

        SoftAssertions verifica = new SoftAssertions();
        verifica.assertThat(messaggi()).as("messaggio di rifiuto del Guest").contains(MESSAGGIO_RIFIUTO_GUEST);
        verifica.assertThat(riga("PA-2027-0005")).as("stato «Rifiutata» nell'elenco").contains("Rifiutata");
        verificaPulsantiDiRisposta(verifica, false);
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0005"))
                .isEqualTo("RIFIUTATA|ACCETTATA|RIFIUTATA");
        verifica.assertThat(database.conta(CONVIVENZE_TOTALI)).as("nessuna convivenza").isEqualTo(convivenzeIniziali);

        selezionaVoceMenu("Le mie richieste");
        attendiTitolo("Le mie richieste abitative");
        verifica.assertThat(riga("RA-2027-0004")).as("richiesta di nuovo «Attiva» (passo 5)")
                .contains("Milano, Città Studi", "Attiva");
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0004")).isEqualTo("ATTIVA");
        verifica.assertAll();
    }

    private void apriElenco() {
        selezionaVoceMenu("Proposte di abbinamento");
        attendiTitolo(TITOLO_ELENCO);
        attendiFineCaricamento(ATTESA);
    }

    private void apriDettaglio(String codice) {
        cliccaInRiga(codice, "Visualizza dettaglio");
        attendiTitolo(TITOLO_DETTAGLIO);
        attendiVisibile(By.cssSelector("section[aria-label='Informazioni sulla proposta']"));
    }

    private void confermaRifiuto() {
        clicca(RIFIUTA);
        attendiVisibile(By.xpath("//*[@role='dialog']//h2[normalize-space()='Conferma rifiuto proposta']"));
        clicca(By.xpath("//*[@role='dialog']//button[normalize-space()='Conferma']"));
    }

    private void verificaPulsantiDiRisposta(SoftAssertions verifica, boolean attesi) {
        verifica.assertThat(comandoPresente(ACCETTA)).as("pulsante «Accetta proposta»").isEqualTo(attesi);
        verifica.assertThat(comandoPresente(RIFIUTA)).as("pulsante «Rifiuta proposta»").isEqualTo(attesi);
    }

    /** Contenuto del dettaglio richiesto da RF_GM_9: alloggio, periodo, controparte e risposte chiuse. */
    private void verificaDettaglio(SoftAssertions verifica, String indirizzo, String zona, String controparte,
            String ruolo, List<String> risposte) {
        String pagina = testoPagina();
        verifica.assertThat(pagina).as("alloggio").contains(indirizzo, "Milano", zona,
                "Stanza singola in appartamento condiviso");
        verifica.assertThat(pagina).as("periodo 01/02/2027 – 30/06/2027").contains("01/02/2027", "30/06/2027");
        verifica.assertThat(pagina).as("dati essenziali della controparte").contains(controparte, "Ruolo: " + ruolo);
        verifica.assertThat(pagina).as("risposte chiuse del questionario (TCS §2.5)").contains(risposte);
        verificaPulsantiDiRisposta(verifica, true);
        verifica.assertThat(comandoPresente(TORNA_ALL_ELENCO)).as("comando di ritorno all'elenco").isTrue();
    }

    private void verificaPropostaPA0005Invariata(SoftAssertions verifica, long convivenzeIniziali) {
        verifica.assertThat(database.valore(STATO_ED_ESITI, "PA-2027-0005")).as("PA-2027-0005 invariata")
                .isEqualTo(PA_0005_INIZIALE);
        verifica.assertThat(database.conta(CONVIVENZE_TOTALI)).as("nessuna convivenza creata")
                .isEqualTo(convivenzeIniziali);
        verifica.assertThat(database.valore(STATO_RICHIESTA, "RA-2027-0004")).isEqualTo("ATTIVA");
    }
}
