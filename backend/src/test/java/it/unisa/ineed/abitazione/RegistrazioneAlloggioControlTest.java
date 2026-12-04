package it.unisa.ineed.abitazione;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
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
    void recuperaAlloggioHostRegistratoRestituisce200() throws Exception {
        Alloggio alloggio = nuovoAlloggio();
        when(alloggioService.recuperaAlloggio(host)).thenReturn(alloggio);

        mockMvc.perform(get("/api/v1/abitazione").header(HttpHeaders.AUTHORIZATION, "Bearer token-host"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codice").value("AL-2027-0001"))
                .andExpect(jsonPath("$.idArea").value("AREA-MI-NAV"));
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
        mockMvc.perform(get("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isForbidden());

        verify(alloggioService, never()).recuperaAree();
        verify(alloggioService, never()).creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(), any());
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

    @Test
    void TC_GA_1_7_hostRegistraUnAlloggioERiceve201() throws Exception {
        Alloggio alloggio = nuovoAlloggio();
        when(alloggioService.creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(alloggio);

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codice").value("AL-2027-0001"))
                .andExpect(jsonPath("$.stato").value("DISPONIBILE"))
                .andExpect(jsonPath("$.idArea").value("AREA-MI-NAV"))
                .andExpect(jsonPath("$.citta").value("Milano"))
                .andExpect(jsonPath("$.zona").value("Navigli"));

        verify(alloggioService).creaAlloggio(
                host, "AREA-MI-NAV", "Via Ripa di Porta Ticinese 25",
                "Stanza singola in appartamento condiviso",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30));
    }

    @Test
    void TC_GA_1_2_indirizzoMancanteVieneRifiutatoSenzaRegistrare() throws Exception {
        String richiestaSenzaIndirizzo = """
                {
                  "idArea": "AREA-MI-NAV",
                  "tipologia": "Stanza singola in appartamento condiviso",
                  "dataInizioDisponibilita": "2027-02-01",
                  "dataFineDisponibilita": "2027-06-30"
                }
                """;

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaSenzaIndirizzo))
                .andExpect(status().isBadRequest());

        verify(alloggioService, never()).creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void TC_GA_1_2_indirizzoVuotoRestituisceRispostaErroreDTO() throws Exception {
        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idArea": "AREA-MI-NAV",
                                  "indirizzo": " ",
                                  "tipologia": "Stanza singola in appartamento condiviso",
                                  "dataInizioDisponibilita": "2027-02-01",
                                  "dataFineDisponibilita": "2027-06-30"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.stato").value(400))
                .andExpect(jsonPath("$.errore").value("Bad Request"))
                .andExpect(jsonPath("$.messaggio").isNotEmpty())
                .andExpect(jsonPath("$.percorso").value("/api/v1/abitazione"))
                .andExpect(jsonPath("$.istante").isNotEmpty());

        verify(alloggioService, never()).creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void TC_GA_1_3_periodoNonValidoRestituisceRispostaErroreDTOSenzaRegistrare() throws Exception {
        when(alloggioService.creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new DatiAlloggioNonValidiException(List.of("Periodo di disponibilita non valido")));

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.stato").value(400))
                .andExpect(jsonPath("$.errore").value("Bad Request"))
                .andExpect(jsonPath("$.messaggio").value("Periodo di disponibilita non valido"))
                .andExpect(jsonPath("$.percorso").value("/api/v1/abitazione"))
                .andExpect(jsonPath("$.istante").isNotEmpty());

        verify(alloggioService).creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void TC_GA_1_4_dataDiFineUgualeAllaDataDiInizioRisponde400SenzaRegistrare() throws Exception {
        when(alloggioService.creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new DatiAlloggioNonValidiException(
                        List.of("La data di fine deve essere successiva alla data di inizio.")));

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida().replace("2027-06-30", "2027-02-01")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messaggio").value("La data di fine deve essere successiva alla data di inizio."));

        verify(alloggioService).creaAlloggio(
                any(), anyString(), anyString(), anyString(),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 2, 1)));
    }

    @Test
    void TC_GA_1_1_hostConAlloggioGiaRegistratoRiceve409() throws Exception {
        when(alloggioService.creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new AlloggioGiaRegistratoException("Alloggio gia registrato"));

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.stato").value(409))
                .andExpect(jsonPath("$.messaggio").isNotEmpty());
    }

    @Test
    void TC_GA_1_5_erroreTecnicoDuranteIlSalvataggioRiceve500() throws Exception {
        when(alloggioService.creaAlloggio(
                any(), anyString(), anyString(), anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        mockMvc.perform(post("/api/v1/abitazione")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer token-host")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(richiestaValida()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.stato").value(500))
                .andExpect(jsonPath("$.messaggio").isNotEmpty());

    }

    private static Alloggio nuovoAlloggio() {
        Alloggio alloggio = new Alloggio();
        alloggio.setCodice("AL-2027-0001");
        alloggio.setIndirizzo("Via Ripa di Porta Ticinese 25");
        alloggio.setTipologia("Stanza singola in appartamento condiviso");
        alloggio.setDataInizioDisponibilita(LocalDate.of(2027, 2, 1));
        alloggio.setDataFineDisponibilita(LocalDate.of(2027, 6, 30));
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        alloggio.setAreaGeografica(area);
        return alloggio;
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
