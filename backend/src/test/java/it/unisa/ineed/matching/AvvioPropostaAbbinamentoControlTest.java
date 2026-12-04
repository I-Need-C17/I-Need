package it.unisa.ineed.matching;

import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.GestoreEccezioniApi;
import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.EsitoRisposta;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.proposte.AlloggioSintesiDTO;
import it.unisa.ineed.proposte.DettaglioHostDTO;
import it.unisa.ineed.proposte.PreferenzaHostDTO;
import it.unisa.ineed.proposte.PropostaAbbinamentoService;
import it.unisa.ineed.richieste.RichiestaAbitativaService;

@WebMvcTest(AvvioPropostaAbbinamentoControl.class)
@Import({SecurityConfig.class, GestoreEccezioniApi.class, GestoreRisposteSicurezza.class})
class AvvioPropostaAbbinamentoControlTest {

    private static final String PERCORSO = "/api/v1/matching";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RichiestaAbitativaService richiestaAbitativaService;
    @MockitoBean
    private MatchingService matchingService;
    @MockitoBean
    private PropostaAbbinamentoService propostaAbbinamentoService;
    @MockitoBean
    private AutenticazioneService autenticazioneService;

    private UtenteRegistrato operator;

    @BeforeEach
    void registraAccountDiTest() {
        operator = utente("U-OP-01", Ruolo.OPERATOR);
        when(autenticazioneService.getUtenteAutenticato("token-operator")).thenReturn(operator);
        when(autenticazioneService.getUtenteAutenticato("token-host"))
                .thenReturn(utente("U-HOST-01", Ruolo.HOST));
        when(autenticazioneService.getUtenteAutenticato("token-guest"))
                .thenReturn(utente("U-GUEST-01", Ruolo.GUEST));
    }

    @Test
    void tuttiGliEndpointRichiedonoAutenticazioneEIlRuoloOperator() throws Exception {
        mockMvc.perform(get(PERCORSO + "/richieste")).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-01"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(PERCORSO + "/proposte").contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isUnauthorized());

        for (String token : List.of("token-host", "token-guest")) {
            mockMvc.perform(get(PERCORSO + "/richieste")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-01")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post(PERCORSO + "/proposte")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(bodyProposta()))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(richiestaAbitativaService, matchingService, propostaAbbinamentoService);
    }

    @Test
    void TC_GM_1_2_ricercaSenzaAlloggiCompatibiliRestituisce200ConListaVuota() throws Exception {
        verificaRicercaVuotaRestituisce200ConListaVuota();
    }

    @Test
    void TC_GM_1_3_ricercaConHostTuttiImpegnatiRestituisce200ConListaVuota() throws Exception {
        verificaRicercaVuotaRestituisce200ConListaVuota();
    }

    private void verificaRicercaVuotaRestituisce200ConListaVuota() throws Exception {
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        when(richiestaAbitativaService.recuperaRichiesta("RA-2027-0001")).thenReturn(richiesta);
        when(matchingService.avviaRicercaHost(richiesta)).thenReturn(Map.of());

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.richiesta.codice").value("RA-2027-0001"))
                .andExpect(jsonPath("$.richiesta.stato").value("ATTIVA"))
                .andExpect(jsonPath("$.hostIdonei").isArray())
                .andExpect(jsonPath("$.hostIdonei").isEmpty());
    }

    @Test
    void operatoreConsultaElencoEDettaglioHost() throws Exception {
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        when(richiestaAbitativaService.recuperaRichiesteAttive()).thenReturn(List.of(richiesta));
        when(propostaAbbinamentoService.recuperaDettaglioHostIdoneo("RA-2027-0001", "U-HOST-01"))
                .thenReturn(new DettaglioHostDTO(
                        "U-HOST-01", "Emanuele", "Russo", "emanuele@example.test",
                        LocalDate.of(1990, 5, 14),
                        new AlloggioSintesiDTO("AL-2027-0001", "Via Ripa 25", "Stanza",
                                "AREA-MI-NAV", "Milano", "Navigli", LocalDate.of(2027, 2, 1),
                                LocalDate.of(2027, 6, 30), "DISPONIBILE"),
                        List.of(new PreferenzaHostDTO("D-01", "Abitudine al fumo", "Non fumatore"))));

        mockMvc.perform(get(PERCORSO + "/richieste")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codice").value("RA-2027-0001"))
                .andExpect(jsonPath("$[0].stato").value("ATTIVA"));
        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idHost").value("U-HOST-01"))
                .andExpect(jsonPath("$.preferenze[0].idDomanda").value("D-01"));
    }

    @Test
    void TC_GM_1_9_inviaPropostaConStatiInizialiEIdentitaDerivataDalPrincipal() throws Exception {
        UtenteRegistrato host = utente("U-HOST-01", Ruolo.HOST);
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        PropostaAbbinamento proposta = new PropostaAbbinamento(host, richiesta, operator);
        proposta.setCodice("PA-2027-0006");
        proposta.setStato(StatoProposta.IN_ATTESA_RISPOSTA);
        proposta.setEsitoHost(EsitoRisposta.IN_ATTESA);
        proposta.setEsitoGuest(EsitoRisposta.IN_ATTESA);
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-01", operator))
                .thenReturn(proposta);

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codice").value("PA-2027-0006"))
                .andExpect(jsonPath("$.stato").value("IN_ATTESA_RISPOSTA"))
                .andExpect(jsonPath("$.esitoHost").value("IN_ATTESA"))
                .andExpect(jsonPath("$.esitoGuest").value("IN_ATTESA"))
                .andExpect(jsonPath("$.idOperator").value("U-OP-01"));
        verify(propostaAbbinamentoService).avviaProposta("RA-2027-0001", "U-HOST-01", operator);
    }

    @Test
    void TC_GM_1_10_graduatoriaOrdinataEInvioAlPrimoHost() throws Exception {
        verificaGraduatoriaConDueHostOrdinati();

        inviaPropostaA("U-HOST-01");

        verify(propostaAbbinamentoService).avviaProposta("RA-2027-0001", "U-HOST-01", operator);
        verify(propostaAbbinamentoService, never()).avviaProposta("RA-2027-0001", "U-HOST-05", operator);
    }

    @Test
    void TC_GM_1_11_consultazioneDiPiuDettagliEInvioAlSecondoHost() throws Exception {
        verificaGraduatoriaConDueHostOrdinati();
        for (String idHost : List.of("U-HOST-01", "U-HOST-05")) {
            when(propostaAbbinamentoService.recuperaDettaglioHostIdoneo("RA-2027-0001", idHost))
                    .thenReturn(new DettaglioHostDTO(idHost, "Test", "Account", idHost + "@example.test",
                            LocalDate.of(1990, 5, 14), null, List.of()));
            mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/" + idHost)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.idHost").value(idHost));
        }

        inviaPropostaA("U-HOST-05");

        verify(propostaAbbinamentoService).avviaProposta("RA-2027-0001", "U-HOST-05", operator);
        verify(propostaAbbinamentoService, never()).avviaProposta("RA-2027-0001", "U-HOST-01", operator);
    }

    /** Graduatoria HI4 con risposte controllate: Emanuele Russo (0,87) prima di Paolo Ferri (0,72). */
    private void verificaGraduatoriaConDueHostOrdinati() throws Exception {
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        when(richiestaAbitativaService.recuperaRichiesta("RA-2027-0001")).thenReturn(richiesta);
        Map<UtenteRegistrato, Double> graduatoria = new LinkedHashMap<>();
        graduatoria.put(utente("U-HOST-01", Ruolo.HOST), 0.87);
        graduatoria.put(utente("U-HOST-05", Ruolo.HOST), 0.72);
        when(matchingService.avviaRicercaHost(richiesta)).thenReturn(graduatoria);

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hostIdonei.length()").value(2))
                .andExpect(jsonPath("$.hostIdonei[0].idHost").value("U-HOST-01"))
                .andExpect(jsonPath("$.hostIdonei[0].punteggio").value(0.87))
                .andExpect(jsonPath("$.hostIdonei[1].idHost").value("U-HOST-05"))
                .andExpect(jsonPath("$.hostIdonei[1].punteggio").value(0.72));
    }

    private void inviaPropostaA(String idHost) throws Exception {
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        PropostaAbbinamento proposta = new PropostaAbbinamento(utente(idHost, Ruolo.HOST), richiesta, operator);
        proposta.setCodice("PA-2027-0006");
        proposta.setStato(StatoProposta.IN_ATTESA_RISPOSTA);
        proposta.setEsitoHost(EsitoRisposta.IN_ATTESA);
        proposta.setEsitoGuest(EsitoRisposta.IN_ATTESA);
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", idHost, operator)).thenReturn(proposta);

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codiceRichiesta\":\"RA-2027-0001\",\"idHost\":\"" + idHost + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stato").value("IN_ATTESA_RISPOSTA"))
                .andExpect(jsonPath("$.idHost").value(idHost));
    }

    @Test
    void bodyNonValidoRestituisce400NelFormatoComune() throws Exception {
        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codiceRichiesta\":\"\",\"idHost\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.stato").value(400))
                .andExpect(jsonPath("$.errore").value("Bad Request"))
                .andExpect(jsonPath("$.messaggio").isNotEmpty())
                .andExpect(jsonPath("$.percorso").value(PERCORSO + "/proposte"));
    }

    @Test
    void TC_GM_1_1_richiestaNonAttivaRestituisce409() throws Exception {
        when(richiestaAbitativaService.recuperaRichiesta("RA-2027-0001"))
                .thenReturn(richiesta(StatoRichiesta.ABBINATA));

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.stato").value(409))
                .andExpect(jsonPath("$.messaggio").isNotEmpty());
    }

    @Test
    void richiestaInesistenteRestituisce404() throws Exception {
        when(richiestaAbitativaService.recuperaRichiesta("RA-2027-9999")).thenReturn(null);

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-9999/host-idonei")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.stato").value(404))
                .andExpect(jsonPath("$.messaggio").isNotEmpty());
    }

    @Test
    void dettaglioHostInesistenteRestituisce404NelFormatoComune() throws Exception {
        when(propostaAbbinamentoService.recuperaDettaglioHostIdoneo("RA-2027-0001", "U-HOST-404"))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Host non trovato"));

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-404")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.stato").value(404))
                .andExpect(jsonPath("$.errore").value("Not Found"))
                .andExpect(jsonPath("$.messaggio").value("Host non trovato"))
                .andExpect(jsonPath("$.percorso").value(
                        PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-404"));
    }

    @Test
    void dettaglioHostNonIdoneoRestituisce409NelFormatoComune() throws Exception {
        when(propostaAbbinamentoService.recuperaDettaglioHostIdoneo("RA-2027-0001", "U-HOST-02"))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Host non idoneo"));

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host/U-HOST-02")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.stato").value(409))
                .andExpect(jsonPath("$.errore").value("Conflict"))
                .andExpect(jsonPath("$.messaggio").value("Host non idoneo"));
    }

    @Test
    void TC_GM_1_6_erroreDelModuloAiRestituisce503() throws Exception {
        RichiestaAbitativa richiesta = richiesta(StatoRichiesta.ATTIVA);
        when(richiestaAbitativaService.recuperaRichiesta("RA-2027-0001")).thenReturn(richiesta);
        when(matchingService.avviaRicercaHost(richiesta))
                .thenThrow(new ModuloAIException("Servizio AI non disponibile"));

        mockMvc.perform(get(PERCORSO + "/richieste/RA-2027-0001/host-idonei")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.stato").value(503))
                .andExpect(jsonPath("$.messaggio").value(matchesPattern("(?i).*riprova.*")));
    }

    @Test
    void TC_GM_1_4_hostNonPiuDisponibileRestituisce409() throws Exception {
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-01", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Host non disponibile"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messaggio").value("Host non disponibile"));
    }

    @Test
    void TC_GM_1_5_guestNonPiuDisponibileRestituisce409() throws Exception {
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-01", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Guest non disponibile"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.messaggio").value("Guest non disponibile"));
    }

    @Test
    void invioRifiutaRichiestaNonAttivaEHostInesistente() throws Exception {
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-01", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Richiesta non attiva"));
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-404", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Host non trovato"));
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-02", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Host non idoneo"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.stato").value(409))
                .andExpect(jsonPath("$.messaggio").value("Richiesta non attiva"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codiceRichiesta\":\"RA-2027-0001\",\"idHost\":\"U-HOST-404\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.stato").value(404))
                .andExpect(jsonPath("$.messaggio").value("Host non trovato"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codiceRichiesta\":\"RA-2027-0001\",\"idHost\":\"U-HOST-02\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.stato").value(409))
                .andExpect(jsonPath("$.messaggio").value("Host non idoneo"));
    }

    @Test
    void TC_GM_1_7_erroreDiPersistenzaRestituisce500NelFormatoComune() throws Exception {
        when(propostaAbbinamentoService.avviaProposta("RA-2027-0001", "U-HOST-01", operator))
                .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Errore tecnico durante il salvataggio"));

        mockMvc.perform(post(PERCORSO + "/proposte")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-operator")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bodyProposta()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.stato").value(500))
                .andExpect(jsonPath("$.messaggio").value("Errore tecnico durante il salvataggio"));
    }

    private static String bodyProposta() {
        return "{\"codiceRichiesta\":\"RA-2027-0001\",\"idHost\":\"U-HOST-01\"}";
    }

    private static RichiestaAbitativa richiesta(StatoRichiesta stato) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        UtenteRegistrato guest = utente("U-GUEST-01", Ruolo.GUEST);
        guest.setNome("Marco");
        guest.setCognome("Rossi");
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        richiesta.setCodice("RA-2027-0001");
        richiesta.setStato(stato);
        return richiesta;
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        utente.setNome("Test");
        utente.setCognome("Account");
        return utente;
    }
}
