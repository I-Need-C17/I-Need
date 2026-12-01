package it.unisa.ineed.richieste;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import it.unisa.ineed.autenticazione.AutenticazioneService;
import it.unisa.ineed.config.GestoreEccezioniApi;
import it.unisa.ineed.config.GestoreRisposteSicurezza;
import it.unisa.ineed.config.SecurityConfig;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.DomandaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RichiestaAbitativaRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;

@WebMvcTest(PresentazioneRichiestaAbitativaControl.class)
@Import({RichiestaAbitativaService.class, SecurityConfig.class,
        GestoreEccezioniApi.class, GestoreRisposteSicurezza.class})
class PresentazioneRichiestaAbitativaServiceIntegrationTest {

    private static final String PERCORSO = "/api/v1/richieste-abitative";
    private static final String AREA_ID = "AREA-MI-NAV";
    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AutenticazioneService autenticazioneService;
    @MockitoBean
    private AreaGeograficaRepository areaGeograficaRepository;
    @MockitoBean
    private RichiestaAbitativaRepository richiestaAbitativaRepository;
    @MockitoBean
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    @MockitoBean
    private ConvivenzaRepository convivenzaRepository;
    @MockitoBean
    private RispostaRepository rispostaRepository;
    @MockitoBean
    private DomandaRepository domandaRepository;

    private UtenteRegistrato guest;
    private AreaGeografica area;

    @BeforeEach
    void preparaRichiestaValida() {
        guest = new UtenteRegistrato();
        guest.setIdUtente("U-GUEST-01");
        guest.setRuolo(Ruolo.GUEST);
        when(autenticazioneService.getUtenteAutenticato("token-guest")).thenReturn(guest);

        area = new AreaGeografica();
        area.setIdArea(AREA_ID);
        area.setCitta("Milano");
        area.setZona("Navigli");
        when(areaGeograficaRepository.findById(AREA_ID)).thenReturn(Optional.of(area));

        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        List<Domanda> domande = new ArrayList<>();
        List<Risposta> risposte = new ArrayList<>();
        for (int indice = 1; indice <= 5; indice++) {
            Domanda domanda = new Domanda();
            domanda.setIdDomanda("D-0" + indice);
            domanda.setQuestionario(questionario);
            domande.add(domanda);

            Risposta risposta = new Risposta();
            risposta.setConvivente(guest);
            risposta.setDomanda(domanda);
            risposte.add(risposta);
        }
        when(domandaRepository.findByQuestionario(any(QuestionarioPreferenze.class))).thenReturn(domande);
        when(rispostaRepository.findByConvivente(any(UtenteRegistrato.class))).thenReturn(risposte);
    }

    @Test
    void TC_GR_1_8_postConIlSoloAreaIdCaricaAreaCompletaERegistra() throws Exception {
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.empty());
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.area.id").value(AREA_ID))
                .andExpect(jsonPath("$.area.citta").value("Milano"))
                .andExpect(jsonPath("$.area.zona").value("Navigli"))
                .andExpect(jsonPath("$.dataInizio").value(INIZIO.toString()))
                .andExpect(jsonPath("$.dataFine").value(FINE.toString()))
                .andExpect(jsonPath("$.stato").value("ATTIVA"));

        ArgumentCaptor<RichiestaAbitativa> richiesta = ArgumentCaptor.forClass(RichiestaAbitativa.class);
        verify(areaGeograficaRepository).findById(AREA_ID);
        verify(richiestaAbitativaRepository).save(richiesta.capture());
        assertThat(richiesta.getValue().getAreaGeografica()).isSameAs(area);
        assertThat(richiesta.getValue().getDataInizioPermanenza()).isEqualTo(INIZIO);
        assertThat(richiesta.getValue().getDataFinePermanenza()).isEqualTo(FINE);
    }

    @Test
    void areaInesistenteRisponde400SenzaRegistrareLaRichiesta() throws Exception {
        when(areaGeograficaRepository.findById(AREA_ID)).thenReturn(Optional.empty());

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload()))
                .andExpect(status().isBadRequest());

        verify(richiestaAbitativaRepository, never()).save(any(RichiestaAbitativa.class));
    }

    @Test
    void erroreTecnicoNelProgressivoRisponde5xxNon409() throws Exception {
        RichiestaAbitativa conCodiceNonValido = new RichiestaAbitativa();
        conCodiceNonValido.setCodice("codice-non-valido");
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.of(conCodiceNonValido));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload()))
                .andExpect(status().is5xxServerError());

        verify(richiestaAbitativaRepository, never()).save(any(RichiestaAbitativa.class));
    }

    @Test
    void bloccoDiPresentabilitaRisponde409SenzaRegistrareLaRichiesta() throws Exception {
        when(richiestaAbitativaRepository.existsByGuestAndStato(eq(guest), eq(StatoRichiesta.ATTIVA)))
                .thenReturn(true);

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload()))
                .andExpect(status().isConflict());

        verify(richiestaAbitativaRepository, never()).save(any(RichiestaAbitativa.class));
    }

    @Test
    void TC_GR_1_6_erroreTecnicoSulSalvataggioRisponde5xxSenzaRegistrazione() throws Exception {
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.empty());
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        mockMvc.perform(post(PERCORSO).header(HttpHeaders.AUTHORIZATION, "Bearer token-guest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload()))
                .andExpect(status().is5xxServerError());

        verify(richiestaAbitativaRepository).save(any(RichiestaAbitativa.class));
    }

    private static String payload() {
        return "{\"areaId\":\"" + AREA_ID + "\",\"dataInizio\":\"" + INIZIO
                + "\",\"dataFine\":\"" + FINE + "\"}";
    }
}
