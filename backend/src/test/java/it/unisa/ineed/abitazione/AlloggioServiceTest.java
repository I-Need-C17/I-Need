package it.unisa.ineed.abitazione;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

class AlloggioServiceTest {

    private static final String TIPOLOGIA = "Stanza singola in appartamento condiviso";
    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    private UtenteRegistratoRepository utenteRepository;
    private AlloggioRepository alloggioRepository;
    private AreaGeograficaRepository areaRepository;
    private AlloggioService service;
    private AreaGeografica area;
    private UtenteRegistrato host;

    @BeforeEach
    void prepara() {
        utenteRepository = mock(UtenteRegistratoRepository.class);
        alloggioRepository = mock(AlloggioRepository.class);
        areaRepository = mock(AreaGeograficaRepository.class);
        service = new AlloggioService(utenteRepository, alloggioRepository, areaRepository);
        area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        host = new UtenteRegistrato();
        host.setIdUtente("U-HOST-01");
        host.setRuolo(Ruolo.HOST);
        when(utenteRepository.findById(host.getIdUtente())).thenReturn(Optional.of(host));
    }

    @Test
    void TC_GA_1_1_rifiutaLaRegistrazioneSeLHostHaGiaUnAlloggio() {
        host.setAlloggio(new Alloggio());
        Alloggio nuovo = nuovoAlloggio();
        nuovo.setHost(host);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.registraAlloggio(nuovo))
                .isInstanceOf(AlloggioGiaRegistratoException.class);

        verify(alloggioRepository, never()).save(any(Alloggio.class));
    }

    @Test
    void TC_GA_1_2_3_4_verificaCampiRichiestiTipologiaEPeriodo() {
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, INIZIO, FINE)).isEmpty();
        assertThat(service.verificaDatiAlloggio("", TIPOLOGIA, area, INIZIO, FINE)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, FINE, INIZIO)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, INIZIO, INIZIO)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", "Tipologia non ammessa", area, INIZIO, FINE)).isNotEmpty();
    }

    @Test
    void TC_GA_1_5_restituisceFalseSenzaAssociareUnAlloggioSeIlSalvataggioFallisce() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        when(alloggioRepository.findById(any())).thenReturn(Optional.empty());
        when(alloggioRepository.save(any(Alloggio.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setHost(host);

        assertThat(service.registraAlloggio(alloggio)).isFalse();
        assertThat(host.getAlloggio()).isNull();
    }

    @Test
    void TC_GA_1_7_registraAlloggioAssociatoAllHostEAllArea() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        when(alloggioRepository.findById(any())).thenReturn(Optional.empty());
        when(alloggioRepository.save(any(Alloggio.class))).thenAnswer(invocazione -> invocazione.getArgument(0));
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setHost(host);

        assertThat(service.registraAlloggio(alloggio)).isTrue();
        assertThat(alloggio.getCodice()).matches("AL-\\d{4}-\\d{4}");
        assertThat(alloggio.getStato()).isEqualTo(StatoAlloggio.DISPONIBILE);
        assertThat(alloggio.getHost()).isSameAs(host);
        assertThat(alloggio.getAreaGeografica()).isSameAs(area);
        assertThat(host.getAlloggio()).isSameAs(alloggio);
    }

    @Test
    void recuperaAreeDelegaAlRepository() {
        List<AreaGeografica> aree = List.of(area);
        when(areaRepository.findAll()).thenReturn(aree);

        assertThat(service.recuperaAree()).containsExactlyElementsOf(aree);
        verify(areaRepository).findAll();
    }

    @Test
    void recuperaAlloggioRestituisceQuelloAssociatoAllHost() {
        Alloggio alloggio = nuovoAlloggio();
        host.setAlloggio(alloggio);

        assertThat(service.recuperaAlloggio(host)).isSameAs(alloggio);
    }

    @Test
    void coprePeriodoIncludeGliEstremiEEscludePeriodiEsterni() {
        Alloggio alloggio = nuovoAlloggio();

        assertThat(service.coprePeriodo(alloggio, INIZIO, FINE)).isTrue();
        assertThat(service.coprePeriodo(alloggio, INIZIO.minusDays(1), FINE)).isFalse();
        assertThat(service.coprePeriodo(alloggio, INIZIO, FINE.plusDays(1))).isFalse();
    }

    private Alloggio nuovoAlloggio() {
        Alloggio alloggio = new Alloggio();
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo("Via Ripa di Porta Ticinese 25");
        alloggio.setTipologia(TIPOLOGIA);
        alloggio.setDataInizioDisponibilita(INIZIO);
        alloggio.setDataFineDisponibilita(FINE);
        return alloggio;
    }
}
