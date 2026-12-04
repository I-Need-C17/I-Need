package it.unisa.ineed.richieste;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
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
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

@WebMvcTest(PresentazioneRichiestaAbitativaControl.class)
@Import({SecurityConfig.class, GestoreEccezioniApi.class, GestoreRisposteSicurezza.class})
class PresentazioneRichiestaAbitativaControlTest {

    private static final String EMAIL_GUEST = "marco.rossi@test.ineed.example";
    private static final String PERCORSO = "/api/v1/richieste-abitative";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RichiestaAbitativaService richiestaAbitativaService;

    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @BeforeEach
    void registraAccountDiTest() {
        when(autenticazioneService.getUtenteAutenticato("token-guest")).thenReturn(utente(Ruolo.GUEST));
        when(autenticazioneService.getUtenteAutenticato("token-host")).thenReturn(utente(Ruolo.HOST));
    }

    @Test
    void controlSenzaTokenRisponde401() throws Exception {
        mockMvc.perform(get(PERCORSO + "/aree"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO + "/presentabilita"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(PERCORSO))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(PERCORSO).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void controlRifiutaUnRuoloDiversoDalGuest() throws Exception {
        mockMvc.perform(get(PERCORSO + "/aree").header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(PERCORSO + "/presentabilita")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(richiestaAbitativaService);
    }

    @Test
    void utenteGuestConsultaAreeEProprieRichieste() throws Exception {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area));
        when(richiestaAbitativaService.recuperaRichieste(any(UtenteRegistrato.class))).thenReturn(List.of());

        mockMvc.perform(get(PERCORSO + "/aree").header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("AREA-MI-NAV"))
                .andExpect(jsonPath("$[0].citta").value("Milano"))
                .andExpect(jsonPath("$[0].zona").value("Navigli"));
        mockMvc.perform(get(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        verify(richiestaAbitativaService).recuperaRichieste(
                argThat(guest -> "U-GUEST-01".equals(guest.getIdUtente())));
    }

    @Test
    void presentabilitaRestituisceIlMotivoDelBlocco() throws Exception {
        when(richiestaAbitativaService.motivoBloccoPresentazione(any(UtenteRegistrato.class)))
                .thenReturn("Richiesta attiva");
        when(richiestaAbitativaService.puoPresentareRichiesta(any(UtenteRegistrato.class))).thenReturn(false);

        mockMvc.perform(get(PERCORSO + "/presentabilita")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentita").value(false))
                .andExpect(jsonPath("$.motivo").value("Richiesta attiva"));
    }

    @Test
    void TC_GR_1_8_guestRegistraUnaRichiestaValida() throws Exception {
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area()));
        RichiestaAbitativa richiesta = new RichiestaAbitativa(
                utente(Ruolo.GUEST), area(), LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
        richiesta.setCodice("RA-2027-0001");
        richiesta.setStato(StatoRichiesta.ATTIVA);
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(richiesta);

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codice").value("RA-2027-0001"))
                .andExpect(jsonPath("$.area.id").value("AREA-MI-NAV"))
                .andExpect(jsonPath("$.dataInizio").value("2027-02-01"))
                .andExpect(jsonPath("$.dataFine").value("2027-06-30"))
                .andExpect(jsonPath("$.stato").value("ATTIVA"));
        verify(richiestaAbitativaService).creaRichiesta(
                argThat(guest -> "U-GUEST-01".equals(guest.getIdUtente())),
                org.mockito.ArgumentMatchers.eq("AREA-MI-NAV"),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 6, 30)));
    }

    @Test
    void TC_GR_1_4_dateInvertiteRispondono400DopoLaDelegaAlService() throws Exception {
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area()));
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(),
                any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new IllegalArgumentException("La data di fine deve essere successiva alla data di inizio."));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-06-30\",\"dataFine\":\"2027-02-01\"}"))
                .andExpect(status().isBadRequest());

        verify(richiestaAbitativaService).creaRichiesta(
                any(UtenteRegistrato.class), anyString(),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 6, 30)),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)));
    }

    @Test
    void TC_GR_1_6_erroreTecnicoDuranteLaRegistrazioneRisponde5xxSulPost() throws Exception {
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area()));
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().is5xxServerError());
        verify(richiestaAbitativaService).creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void bloccoDiPresentabilitaRisponde409SulPost() throws Exception {
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area()));
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "richiesta non consentita"));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void TC_GR_1_1_richiestaGiaAttivaBloccaLaPresentazione() throws Exception {
        verificaBloccoDiPresentazione("Hai già una richiesta abitativa attiva.");
    }

    @Test
    void TC_GR_1_2_convivenzaAttivaBloccaLaPresentazione() throws Exception {
        verificaBloccoDiPresentazione("Hai già una convivenza attiva.");
    }

    @Test
    void TC_GR_1_3_areaNonSelezionataRisponde400SenzaDelegareAlService() throws Exception {
        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messaggio").value("Selezionare un'area geografica."));

        verify(richiestaAbitativaService, never()).creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void TC_GR_1_5_dataDiFineUgualeAllaDataDiInizioRisponde400() throws Exception {
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new IllegalArgumentException("La data di fine deve essere successiva alla data di inizio."));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-02-01\"}"))
                .andExpect(status().isBadRequest());

        verify(richiestaAbitativaService).creaRichiesta(
                argThat(guest -> "U-GUEST-01".equals(guest.getIdUtente())),
                org.mockito.ArgumentMatchers.eq("AREA-MI-NAV"),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)));
    }

    /**
     * Frame SG2 e SG3 al livello Control: la presentabilità restituisce il motivo
     * del blocco e la registrazione è rifiutata con 409 (TCS §2.3, verifica
     * eseguita all'avvio della presentazione).
     */
    private void verificaBloccoDiPresentazione(String motivo) throws Exception {
        when(richiestaAbitativaService.motivoBloccoPresentazione(any(UtenteRegistrato.class))).thenReturn(motivo);
        when(richiestaAbitativaService.creaRichiesta(
                any(UtenteRegistrato.class), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new BloccoPresentazioneException(motivo));

        mockMvc.perform(get(PERCORSO + "/presentabilita")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentita").value(false))
                .andExpect(jsonPath("$.motivo").value(motivo));
        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isConflict());
    }

    private static AreaGeografica area() {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        return area;
    }

    private static UtenteRegistrato utente(Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente("U-" + ruolo.name() + "-01");
        utente.setNome("Marco");
        utente.setCognome("Rossi");
        utente.setEmail(EMAIL_GUEST);
        utente.setPassword("$2a$10$hash-non-esposto");
        utente.setRuolo(ruolo);
        return utente;
    }
}
