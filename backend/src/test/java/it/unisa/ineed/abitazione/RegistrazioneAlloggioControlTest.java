package it.unisa.ineed.abitazione;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

@WebMvcTest(RegistrazioneAlloggioControl.class)
@Import(SecurityConfig.class)
class RegistrazioneAlloggioControlTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticazioneService autenticazioneService;

    @MockitoBean
    private AlloggioService alloggioService;

    private UtenteRegistrato host;
    private UtenteRegistrato guest;

    @BeforeEach
    void configuraUtentiAutenticati() {
        host = utente("U-HOST-01", Ruolo.HOST);
        guest = utente("U-GUEST-01", Ruolo.GUEST);
        when(autenticazioneService.getUtenteAutenticato("token-host")).thenReturn(host);
        when(autenticazioneService.getUtenteAutenticato("token-guest")).thenReturn(guest);
        when(autenticazioneService.verificaRuolo(any(), any())).thenAnswer(invocazione ->
                ((UtenteRegistrato) invocazione.getArgument(0)).getRuolo() == invocazione.getArgument(1));
    }

    @Test
    void recuperaAlloggioHostSenzaRegistrazioneRestituisce204() throws Exception {
        when(alloggioService.recuperaAlloggio(host)).thenReturn(null);

        mockMvc.perform(get("/api/v1/abitazione").header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isNoContent());
    }

    @Test
    void endpointsProtettiRifiutanoUtentiAnonimi() throws Exception {
        mockMvc.perform(get("/api/v1/abitazione/aree")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/abitazione")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/abitazione").contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void guestNonPuoConsultareAreeONelRegistrareUnAlloggio() throws Exception {
        mockMvc.perform(get("/api/v1/abitazione/aree")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isForbidden());

        verify(alloggioService, never()).recuperaAree();
        verify(alloggioService, never()).registraAlloggio(any());
    }

    @Test
    void areeGeograficheSonoDisponibiliAllHost() throws Exception {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        when(alloggioService.recuperaAree()).thenReturn(List.of(area));

        mockMvc.perform(get("/api/v1/abitazione/aree")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idArea").value("AREA-MI-NAV"))
                .andExpect(jsonPath("$[0].citta").value("Milano"))
                .andExpect(jsonPath("$[0].zona").value("Navigli"));
    }

    private static String richiestaValida() {
        return """
                {
                  "idArea": "AREA-MI-NAV",
                  "indirizzo": "Via Ripa di Porta Ticinese 25",
                  "tipologia": "Stanza singola in appartamento condiviso",
                  "dataInizioDisponibilita": "2027-02-01",
                  "dataFineDisponibilita": "2027-06-30"
                }
                """;
    }

    private static UtenteRegistrato utente(String id, Ruolo ruolo) {
        UtenteRegistrato utente = new UtenteRegistrato();
        utente.setIdUtente(id);
        utente.setRuolo(ruolo);
        return utente;
    }
}
