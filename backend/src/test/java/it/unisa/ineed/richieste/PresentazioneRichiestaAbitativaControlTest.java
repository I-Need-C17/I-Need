package it.unisa.ineed.richieste;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
    void TC_GR_1_controlSenzaTokenRisponde401() throws Exception {
        mockMvc.perform(get(PERCORSO + "/aree"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void TC_GR_1_controlRifiutaUnRuoloDiversoDalGuest() throws Exception {
        mockMvc.perform(get(PERCORSO + "/aree").header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isForbidden());

        verify(richiestaAbitativaService, never()).elencaAree();
    }

    @Test
    void TC_GR_1_utenteGuestConsultaAreeEProprieRichieste() throws Exception {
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
        when(richiestaAbitativaService.puoPresentareRichiesta(any(UtenteRegistrato.class))).thenReturn(true);
        when(richiestaAbitativaService.elencaAree()).thenReturn(List.of(area()));
        when(richiestaAbitativaService.verificaDati(any(AreaGeografica.class), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());
        doAnswer(invocation -> {
            RichiestaAbitativa richiesta = invocation.getArgument(0);
            richiesta.setCodice("RA-2027-0001");
            richiesta.setAreaGeografica(area());
            richiesta.setDataInizioPermanenza(LocalDate.of(2027, 2, 1));
            richiesta.setDataFinePermanenza(LocalDate.of(2027, 6, 30));
            richiesta.setStato(StatoRichiesta.ATTIVA);
            return true;
        }).when(richiestaAbitativaService).registra(any());

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"AREA-MI-NAV\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.codice").value("RA-2027-0001"))
                .andExpect(jsonPath("$.area.id").value("AREA-MI-NAV"))
                .andExpect(jsonPath("$.dataInizio").value("2027-02-01"))
                .andExpect(jsonPath("$.dataFine").value("2027-06-30"))
                .andExpect(jsonPath("$.stato").value("ATTIVA"));
        verify(richiestaAbitativaService).registra(
                argThat(richiesta -> "U-GUEST-01".equals(richiesta.getGuest().getIdUtente())));
    }

    @Test
    void datiRichiestaNonValidiRispondono400SenzaChiamareIlService() throws Exception {
        when(richiestaAbitativaService.puoPresentareRichiesta(any(UtenteRegistrato.class))).thenReturn(true);
        when(richiestaAbitativaService.verificaDati(any(AreaGeografica.class), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of("Selezionare un'area geografica valida."));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"areaId\":\"\",\"dataInizio\":\"2027-02-01\",\"dataFine\":\"2027-06-30\"}"))
                .andExpect(status().isBadRequest());

        verify(richiestaAbitativaService, never()).registra(any());
    }

    @Test
    void erroreTecnicoDelServiceRisponde5xx() throws Exception {
        when(richiestaAbitativaService.elencaAree()).thenThrow(new IllegalStateException("errore tecnico"));

        mockMvc.perform(get(PERCORSO + "/aree").header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().is5xxServerError());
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
