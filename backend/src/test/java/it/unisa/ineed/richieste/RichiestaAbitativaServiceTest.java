package it.unisa.ineed.richieste;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.ConvivenzaRepository;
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

    private RichiestaAbitativaService service;
    private UtenteRegistrato guest;

    @BeforeEach
    void setUp() {
        service = new RichiestaAbitativaService(
                areaGeograficaRepository,
                richiestaAbitativaRepository,
                propostaAbbinamentoRepository,
                convivenzaRepository,
                rispostaRepository);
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
        when(rispostaRepository.findByConvivente(guest)).thenReturn(List.of());

        String motivoQuestionario = service.motivoBloccoPresentazione(guest);
        when(rispostaRepository.findByConvivente(guest)).thenReturn(List.of(new Risposta()));

        assertThat(motivoQuestionario).isNotBlank();
        assertThat(service.motivoBloccoPresentazione(guest)).isNotEqualTo(motivoQuestionario);
        assertThat(service.puoPresentareRichiesta(guest)).isTrue();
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
    void verificaDatiRifiutaZonaMancanteEDateInvertiteEOguali() {
        AreaGeografica senzaZona = area("Milano", "");

        assertThat(service.verificaDati(senzaZona, INIZIO, FINE)).isNotEmpty();
        assertThat(service.verificaDati(area("Milano", "Navigli"), FINE, INIZIO)).isNotEmpty();
        assertThat(service.verificaDati(area("Milano", "Navigli"), INIZIO, INIZIO)).isNotEmpty();
    }

    @Test
    void verificaDatiAccettaAreaCompletaEPeriodoCoerente() {
        AreaGeografica area = area("Milano", "Navigli");
        when(areaGeograficaRepository.findById(area.getIdArea())).thenReturn(java.util.Optional.of(area));

        assertThat(service.verificaDati(area, INIZIO, FINE)).isEmpty();
    }

    @Test
    void TC_GR_1_8_registraUnaRichiestaAttiva() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        when(areaGeograficaRepository.findById(area.getIdArea())).thenReturn(java.util.Optional.of(area));
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        RichiestaAbitativa richiesta = new RichiestaAbitativa(guest, area, INIZIO, FINE);

        assertThat(service.registra(richiesta)).isTrue();

        ArgumentCaptor<RichiestaAbitativa> captor = ArgumentCaptor.forClass(RichiestaAbitativa.class);
        verify(richiestaAbitativaRepository).save(captor.capture());
        assertThat(captor.getValue().getGuest()).isSameAs(guest);
        assertThat(captor.getValue().getStato()).isEqualTo(StatoRichiesta.ATTIVA);
        assertThat(captor.getValue().getCodice()).matches("RA-\\d{4}-\\d{4}");
    }

    @Test
    void TC_GR_1_6_erroreDiPersistenzaNonConfermaLaRegistrazione() {
        AreaGeografica area = area("Milano", "Navigli");
        preparaGuestSenzaBlocchi();
        when(areaGeograficaRepository.findById(area.getIdArea())).thenReturn(java.util.Optional.of(area));
        when(richiestaAbitativaRepository.save(any(RichiestaAbitativa.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        assertThat(service.registra(new RichiestaAbitativa(guest, area, INIZIO, FINE)))
                .isFalse();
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
        when(rispostaRepository.findByConvivente(guest)).thenReturn(List.of(new Risposta()));
    }

    private static AreaGeografica area(String citta, String zona) {
        AreaGeografica area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta(citta);
        area.setZona(zona);
        return area;
    }
}
