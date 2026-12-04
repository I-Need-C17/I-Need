package it.unisa.ineed.richieste;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
import it.unisa.ineed.persistence.repository.DomandaRepository;
import it.unisa.ineed.persistence.repository.PropostaAbbinamentoRepository;
import it.unisa.ineed.persistence.repository.RichiestaAbitativaRepository;
import it.unisa.ineed.persistence.repository.RispostaRepository;

@ExtendWith(MockitoExtension.class)
class RichiestaAbitativaServiceTest {

    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    @Mock
    private AreaGeograficaRepository areaGeograficaRepository;
    @Mock
    private RichiestaAbitativaRepository richiestaAbitativaRepository;
    @Mock
    private PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    @Mock
    private ConvivenzaRepository convivenzaRepository;
    @Mock
    private RispostaRepository rispostaRepository;
    @Mock
    private DomandaRepository domandaRepository;

    private RichiestaAbitativaService service;
    private UtenteRegistrato guest;

    @BeforeEach
    void setUp() {
        service = new RichiestaAbitativaService(
                areaGeograficaRepository,
                richiestaAbitativaRepository,
                propostaAbbinamentoRepository,
                convivenzaRepository,
                rispostaRepository,
                domandaRepository);
        guest = new UtenteRegistrato();
        guest.setIdUtente("U-GUEST-01");
        guest.setRuolo(Ruolo.GUEST);
    }

    @Test
    void TC_GR_1_1_richiestaAttivaBloccaAncheSeEsisteUnaPropostaPendita() {
        preparaGuestSenzaBlocchi();
        when(richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)).thenReturn(true);

        String motivoRichiesta = service.motivoBloccoPresentazione(guest);
        when(richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)).thenReturn(false);
        when(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                guest, StatoProposta.IN_ATTESA_RISPOSTA)).thenReturn(true);
        String motivoProposta = service.motivoBloccoPresentazione(guest);

        assertThat(motivoRichiesta).isNotBlank().isNotEqualTo(motivoProposta);
        assertThat(service.puoPresentareRichiesta(guest)).isFalse();
    }

    @Test
    void TC_GR_1_2_convivenzaAttivaBloccaLaPresentazione() {
        preparaGuestSenzaBlocchi();
        when(convivenzaRepository.existsByGuestAndStato(guest, StatoConvivenza.ATTIVA)).thenReturn(true);

        assertThat(service.puoPresentareRichiesta(guest)).isFalse();
        assertThat(service.motivoBloccoPresentazione(guest)).isNotBlank();
    }

    @Test
    void questionarioNonCompilatoBloccaEdHaPrioritaSulleAltreCondizioni() {
        List<Domanda> domande = configuraDomandeQuestionario();
        when(richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)).thenReturn(true);
        when(rispostaRepository.findByConvivente(guest)).thenReturn(List.of());

        String motivoQuestionario = service.motivoBloccoPresentazione(guest);
        when(rispostaRepository.findByConvivente(guest)).thenReturn(risposte(domande));

        assertThat(motivoQuestionario).isNotBlank();
        assertThat(service.motivoBloccoPresentazione(guest))
                .isNotBlank()
                .isNotEqualTo(motivoQuestionario)
                .containsIgnoringCase("richiesta");
        assertThat(service.puoPresentareRichiesta(guest)).isFalse();
    }

    @Test
    void questionarioParzialeBloccaMaTutteLeRisposteConsentonoLaPresentazione() {
        List<Domanda> domande = configuraDomandeQuestionario();
        when(rispostaRepository.findByConvivente(guest)).thenReturn(List.of(risposta(domande.get(0))));

        assertThat(service.puoPresentareRichiesta(guest)).isFalse();

        when(rispostaRepository.findByConvivente(guest)).thenReturn(risposte(domande));

        assertThat(service.puoPresentareRichiesta(guest)).isTrue();
        assertThat(service.motivoBloccoPresentazione(guest)).isNull();
    }

    @Test
    void questionarioSenzaDomandeNonEConsideratoCompilato() {
        Domanda domandaConRisposta = new Domanda();
        domandaConRisposta.setIdDomanda("D-01");
        when(domandaRepository.findByQuestionario(any(QuestionarioPreferenze.class))).thenReturn(List.of());
        when(rispostaRepository.findByConvivente(guest))
                .thenReturn(List.of(risposta(domandaConRisposta)));

        assertThat(service.puoPresentareRichiesta(guest)).isFalse();
    }

    @Test
    void prioritaDeiBlocchiRichiestaPoiPropostaPoiConvivenza() {
        preparaGuestSenzaBlocchi();
        when(richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)).thenReturn(true);
        when(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                guest, StatoProposta.IN_ATTESA_RISPOSTA)).thenReturn(true);
        when(convivenzaRepository.existsByGuestAndStato(guest, StatoConvivenza.ATTIVA)).thenReturn(true);

        String motivoRichiesta = service.motivoBloccoPresentazione(guest);
        when(richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)).thenReturn(false);
        String motivoProposta = service.motivoBloccoPresentazione(guest);
        when(propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                guest, StatoProposta.IN_ATTESA_RISPOSTA)).thenReturn(false);
        String motivoConvivenza = service.motivoBloccoPresentazione(guest);

        assertThat(motivoRichiesta).isNotBlank().isNotEqualTo(motivoProposta);
        assertThat(motivoProposta).isNotBlank().isNotEqualTo(motivoConvivenza);
        assertThat(motivoConvivenza).isNotBlank();
    }

    @Test
    void puoPresentareRichiestaQuandoNonCiSonoBlocchi() {
        preparaGuestSenzaBlocchi();

        assertThat(service.puoPresentareRichiesta(guest)).isTrue();
        assertThat(service.motivoBloccoPresentazione(guest)).isNull();
    }

    @Test
    void elencaLeAreeDisponibili() {
        AreaGeografica area = area("Milano", "Navigli");
        when(areaGeograficaRepository.findAll()).thenReturn(List.of(area));

        assertThat(service.elencaAree()).containsExactly(area);
    }

    @Test
    void TC_GR_1_3_verificaDatiRifiutaZonaMancante() {
        AreaGeografica senzaZona = area("Milano", "");
        senzaZona.setIdArea("AREA-MI-EMPTY");

        assertThat(service.verificaDati(senzaZona, INIZIO, FINE)).isNotEmpty();
    }

    @Test
    void TC_GR_1_4_verificaDatiRifiutaDateInvertite() {
        AreaGeografica valida = area("Milano", "Navigli");
        preparaArea(valida);

        assertThat(service.verificaDati(valida, FINE, INIZIO))
                .anyMatch(messaggio -> messaggio.toLowerCase()
                        .contains("la data di fine deve essere successiva alla data di inizio"));
    }

    @Test
    void TC_GR_1_5_verificaDatiRifiutaDataDiFineUgualeAllaDataDiInizio() {
        AreaGeografica valida = area("Milano", "Navigli");
        preparaArea(valida);

        assertThat(service.verificaDati(valida, INIZIO, INIZIO))
                .anyMatch(messaggio -> messaggio.toLowerCase()
                        .contains("la data di fine deve essere successiva alla data di inizio"));
    }

    @Test
    void verificaDatiAccettaAreaCompletaEPeriodoCoerente() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaArea(area);

        assertThat(service.verificaDati(area, INIZIO, FINE)).isEmpty();
    }

    @Test
    void TC_GR_1_8_registraUnaRichiestaAttiva() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        preparaArea(area);
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.empty());
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));

        RichiestaAbitativa richiesta = service.creaRichiesta(guest, area, INIZIO, FINE);

        ArgumentCaptor<RichiestaAbitativa> captor = ArgumentCaptor.forClass(RichiestaAbitativa.class);
        verify(richiestaAbitativaRepository).save(captor.capture());
        assertThat(richiesta).isSameAs(captor.getValue());
        assertThat(captor.getValue().getGuest()).isSameAs(guest);
        assertThat(captor.getValue().getAreaGeografica()).isSameAs(area);
        assertThat(captor.getValue().getDataInizioPermanenza()).isEqualTo(INIZIO);
        assertThat(captor.getValue().getDataFinePermanenza()).isEqualTo(FINE);
        assertThat(captor.getValue().getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        assertThat(captor.getValue().getCodice()).matches("RA-\\d{4}-\\d{4}");
    }

    @Test
    void creaRichiestaPropagaIlFallimentoTecnicoDellaPersistenza() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        preparaArea(area);
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.empty());
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThatThrownBy(() -> service.creaRichiesta(guest, area, INIZIO, FINE))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void TC_GR_1_6_erroreDiPersistenzaPropagaLeccezioneSenzaConferma() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        preparaArea(area);
        when(richiestaAbitativaRepository.findFirstByCodiceStartingWithOrderByCodiceDesc(anyString()))
                .thenReturn(Optional.empty());
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThatThrownBy(() -> service.creaRichiesta(guest, area, INIZIO, FINE))
                .isInstanceOf(DataAccessResourceFailureException.class);
        verify(richiestaAbitativaRepository).save(any(RichiestaAbitativa.class));
    }

    @Test
    void registraRestituisceFalseQuandoLaPersistenzaGeneraDataAccessException() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        preparaArea(area);
        RichiestaAbitativa richiesta = new RichiestaAbitativa(
                guest, area, INIZIO, FINE);
        when(richiestaAbitativaRepository.save(richiesta))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThat(service.registra(richiesta)).isFalse();
        verify(richiestaAbitativaRepository).save(richiesta);
    }

    @Test
    void recuperaRichiesteAttiveEImpostaLoStatoDopoAbbinamento() {
        RichiestaAbitativa attiva = new RichiestaAbitativa(guest, area("Milano", "Navigli"), INIZIO, FINE);
        attiva.setCodice("RA-2027-0001");
        when(richiestaAbitativaRepository.findByStato(StatoRichiesta.ATTIVA)).thenReturn(List.of(attiva));
        when(richiestaAbitativaRepository.findById(attiva.getCodice())).thenReturn(java.util.Optional.of(attiva));

        assertThat(service.recuperaRichiesteAttive()).containsExactly(attiva);
        service.segnaAbbinata(attiva);

        assertThat(attiva.getStato()).isEqualTo(StatoRichiesta.ABBINATA);
        verify(richiestaAbitativaRepository).save(attiva);
    }

    @Test
    void recuperaRichiestaPerCodiceRestituisceLaRichiestaOSegnalaAssenza() {
        RichiestaAbitativa richiesta = new RichiestaAbitativa(
                guest, area("Milano", "Navigli"), INIZIO, FINE);
        richiesta.setCodice("RA-2027-0001");
        when(richiestaAbitativaRepository.findById(richiesta.getCodice()))
                .thenReturn(Optional.of(richiesta));

        assertThat(service.recuperaRichiesta(richiesta.getCodice())).isSameAs(richiesta);
        assertThat(service.recuperaRichiesta("RA-2027-9999")).isNull();
        assertThat(service.recuperaRichiesta(null)).isNull();
    }

    @Test
    void recuperaLeRichiesteDelGuestAutenticato() {
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area("Milano", "Navigli"), INIZIO, FINE);
        when(richiestaAbitativaRepository.findByGuest(guest)).thenReturn(List.of(richiesta));

        assertThat(service.recuperaRichieste(guest)).containsExactly(richiesta);
    }

    @Test
    void segnaAnnullataAggiornaLaRichiestaSenzaModificareAltreOperazioni() {
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area("Milano", "Navigli"), INIZIO, FINE);
        richiesta.setCodice("RA-2027-0001");
        when(richiestaAbitativaRepository.findById(richiesta.getCodice()))
                .thenReturn(java.util.Optional.of(richiesta));

        service.segnaAnnullata(richiesta);

        assertThat(richiesta.getStato()).isEqualTo(StatoRichiesta.ANNULLATA);
        verify(richiestaAbitativaRepository).save(richiesta);
    }

    private void preparaGuestSenzaBlocchi() {
        List<Domanda> domande = configuraDomandeQuestionario();
        when(rispostaRepository.findByConvivente(guest)).thenReturn(risposte(domande));
    }

    private List<Domanda> configuraDomandeQuestionario() {
        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        List<Domanda> domande = new ArrayList<>();
        for (int indice = 1; indice <= 5; indice++) {
            Domanda domanda = new Domanda();
            domanda.setIdDomanda("D-0" + indice);
            domanda.setQuestionario(questionario);
            domande.add(domanda);
        }
        when(domandaRepository.findByQuestionario(any(QuestionarioPreferenze.class))).thenReturn(domande);
        return domande;
    }

    private List<Risposta> risposte(List<Domanda> domande) {
        return domande.stream().map(this::risposta).toList();
    }

    private Risposta risposta(Domanda domanda) {
        Risposta risposta = new Risposta();
        risposta.setConvivente(guest);
        risposta.setDomanda(domanda);
        return risposta;
    }

    private void preparaArea(AreaGeografica area) {
        when(areaGeograficaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
    }

    private static AreaGeografica area(String citta, String zona) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta(citta);
        area.setZona(zona);
        return area;
    }
}
