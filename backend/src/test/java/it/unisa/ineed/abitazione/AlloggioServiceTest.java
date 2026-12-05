package it.unisa.ineed.abitazione;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessResourceFailureException;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;

class AlloggioServiceTest {

    private static final String TIPOLOGIA = "Stanza singola in appartamento condiviso";
    private static final List<String> TIPOLOGIE = List.of(
            TIPOLOGIA,
            "Stanza doppia in appartamento condiviso",
            "Appartamento intero");
    private static final LocalDate INIZIO = LocalDate.of(2027, 2, 1);
    private static final LocalDate FINE = LocalDate.of(2027, 6, 30);

    private AlloggioRepository alloggioRepository;
    private AreaGeograficaRepository areaRepository;
    private AlloggioService service;
    private AreaGeografica area;
    private UtenteRegistrato host;

    @BeforeEach
    void prepara() {
        alloggioRepository = mock(AlloggioRepository.class);
        areaRepository = mock(AreaGeograficaRepository.class);
        service = new AlloggioService(alloggioRepository, areaRepository);
        area = new AreaGeografica();
        area.setIdArea("AREA-MI-NAV");
        area.setCitta("Milano");
        area.setZona("Navigli");
        host = new UtenteRegistrato();
        host.setIdUtente("U-HOST-01");
        host.setRuolo(Ruolo.HOST);
    }

    @Test
    void TC_GA_1_1_rifiutaLaRegistrazioneSeLHostHaGiaUnAlloggio() {
        Alloggio esistente = new Alloggio();
        esistente.setHost(host);
        host.setAlloggio(esistente);
        when(alloggioRepository.findByHost(host)).thenReturn(Optional.of(esistente));
        Alloggio nuovo = nuovoAlloggio();
        nuovo.setHost(host);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.registraAlloggio(nuovo))
                .isInstanceOf(AlloggioGiaRegistratoException.class);

        verify(alloggioRepository, never()).saveAndFlush(any(Alloggio.class));
    }

    @Test
    void TC_GA_1_2_rifiutaIndirizzoVuoto() {
        assertThat(service.verificaDatiAlloggio("", TIPOLOGIA, area, INIZIO, FINE)).isNotEmpty();
    }

    @Test
    void TC_GA_1_3_rifiutaDateInvertite() {
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, FINE, INIZIO)).isNotEmpty();
    }

    @Test
    void TC_GA_1_4_rifiutaDataDiFineUgualeAllaDataDiInizio() {
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, INIZIO, INIZIO)).isNotEmpty();
    }

    @Test
    void verificaDatiAlloggioAccettaDatiCoerentiERifiutaCampiMancantiOTipologiaNonAmmessa() {
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, INIZIO, FINE)).isEmpty();
        TIPOLOGIE.forEach(tipologia -> assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", tipologia, area, INIZIO, FINE)).isEmpty());
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", "", area, INIZIO, FINE)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, null, INIZIO, FINE)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, null, FINE)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", TIPOLOGIA, area, INIZIO, null)).isNotEmpty();
        assertThat(service.verificaDatiAlloggio(
                "Via Ripa di Porta Ticinese 25", "Tipologia non ammessa", area, INIZIO, FINE)).isNotEmpty();
    }

    @Test
    void creaAlloggioUsaAreaEsistenteEAssociaHostEDatiRicevuti() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        when(alloggioRepository.findById(any())).thenReturn(Optional.empty());
        when(alloggioRepository.saveAndFlush(any(Alloggio.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));

        Alloggio creato = service.creaAlloggio(
                host, area.getIdArea(), "Via Ripa di Porta Ticinese 25", TIPOLOGIA, INIZIO, FINE);

        assertThat(creato.getCodice()).matches("AL-\\d{4}-\\d{4}");
        assertThat(creato.getStato()).isEqualTo(StatoAlloggio.DISPONIBILE);
        assertThat(creato.getHost()).isSameAs(host);
        assertThat(creato.getAreaGeografica()).isSameAs(area);
        assertThat(creato.getIndirizzo()).isEqualTo("Via Ripa di Porta Ticinese 25");
        assertThat(creato.getTipologia()).isEqualTo(TIPOLOGIA);
        assertThat(creato.getDataInizioDisponibilita()).isEqualTo(INIZIO);
        assertThat(creato.getDataFineDisponibilita()).isEqualTo(FINE);
        assertThat(host.getAlloggio()).isSameAs(creato);
        verify(areaRepository).findById(area.getIdArea());
        verify(alloggioRepository).saveAndFlush(creato);
    }

    @Test
    void creaAlloggioPropagaIlFallimentoDiPersistenzaSenzaAssociareHost() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        when(alloggioRepository.findById(any())).thenReturn(Optional.empty());
        when(alloggioRepository.saveAndFlush(any(Alloggio.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.creaAlloggio(
                        host, area.getIdArea(), "Via Ripa di Porta Ticinese 25", TIPOLOGIA, INIZIO, FINE))
                .isInstanceOf(DataAccessResourceFailureException.class);

        assertThat(host.getAlloggio()).isNull();
        verify(alloggioRepository).saveAndFlush(any(Alloggio.class));
    }

    @Test
    void creaAlloggioRifiutaAreaInesistenteSenzaSalvare() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.creaAlloggio(
                        host, area.getIdArea(), "Via Ripa di Porta Ticinese 25", TIPOLOGIA, INIZIO, FINE))
                .isInstanceOf(DatiAlloggioNonValidiException.class);

        verify(alloggioRepository, never()).saveAndFlush(any(Alloggio.class));
    }

    @Test
    void TC_GA_1_5_restituisceFalseSenzaAssociareUnAlloggioSeIlSalvataggioFallisce() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        when(alloggioRepository.findById(any())).thenReturn(Optional.empty());
        when(alloggioRepository.saveAndFlush(any(Alloggio.class)))
                .thenThrow(new DataAccessResourceFailureException("database non disponibile"));
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setHost(host);

        assertThat(service.registraAlloggio(alloggio)).isFalse();
        assertThat(host.getAlloggio()).isNull();
        verify(alloggioRepository).saveAndFlush(alloggio);
    }

    @Test
    void TC_GA_1_7_registraAlloggioAssociatoAllHostEAllArea() {
        when(areaRepository.findById(area.getIdArea())).thenReturn(Optional.of(area));
        int anno = Year.now().getValue();
        String codiceEsistente = "AL-" + anno + "-0001";
        when(alloggioRepository.findById(any())).thenAnswer(invocazione ->
                codiceEsistente.equals(invocazione.getArgument(0))
                        ? Optional.of(new Alloggio())
                        : Optional.empty());
        when(alloggioRepository.saveAndFlush(any(Alloggio.class)))
                .thenAnswer(invocazione -> invocazione.getArgument(0));
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setHost(host);

        assertThat(service.registraAlloggio(alloggio)).isTrue();
        assertThat(alloggio.getCodice()).isEqualTo("AL-" + anno + "-0002")
                .matches("AL-\\d{4}-\\d{4}");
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
        when(alloggioRepository.findByHost(host)).thenReturn(Optional.of(alloggio));

        assertThat(service.recuperaAlloggio(host)).isSameAs(alloggio);
        verify(alloggioRepository).findByHost(host);
    }

    @Test
    void recuperaAlloggioNonUsaIlDatoAssociatoAllHostQuandoIlRepositoryNonTrovaRecord() {
        host.setAlloggio(nuovoAlloggio());
        when(alloggioRepository.findByHost(host)).thenReturn(Optional.empty());

        assertThat(service.recuperaAlloggio(host)).isNull();
        verify(alloggioRepository).findByHost(host);
    }

    @Test
    void coprePeriodoIncludeGliEstremiEEscludePeriodiEsterni() {
        Alloggio alloggio = nuovoAlloggio();

        assertThat(service.coprePeriodo(alloggio, INIZIO, FINE)).isTrue();
        assertThat(service.coprePeriodo(alloggio, INIZIO, INIZIO)).isTrue();
        assertThat(service.coprePeriodo(alloggio, FINE, FINE)).isTrue();
        assertThat(service.coprePeriodo(alloggio, INIZIO.minusDays(1), FINE)).isFalse();
        assertThat(service.coprePeriodo(alloggio, INIZIO, FINE.plusDays(1))).isFalse();
        assertThat(service.coprePeriodo(alloggio, FINE, INIZIO)).isFalse();
    }

    static Stream<AreaGeografica> areeConIdentificativoNonValido() {
        AreaGeografica conIdNull = new AreaGeografica();
        // idArea rimane null
        AreaGeografica conIdVuoto = new AreaGeografica();
        conIdVuoto.setIdArea("");
        AreaGeografica conIdSpazi = new AreaGeografica();
        conIdSpazi.setIdArea("   ");
        return Stream.of(conIdNull, conIdVuoto, conIdSpazi);
    }

    @Test
    void registraAlloggioRifiutaAreaGeograficaAssente() {
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setAreaGeografica(null);
        alloggio.setHost(host);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.registraAlloggio(alloggio))
                .isInstanceOf(DatiAlloggioNonValidiException.class)
                .hasMessage("Selezionare un'area geografica.");

        assertThat(host.getAlloggio()).isNull();
        verify(areaRepository, never()).findById(any());
        verify(alloggioRepository, never()).saveAndFlush(any(Alloggio.class));
    }

    @ParameterizedTest
    @MethodSource("areeConIdentificativoNonValido")
    void registraAlloggioRifiutaAreaConIdentificativoNonValido(AreaGeografica areaConIdNonValido) {
        Alloggio alloggio = nuovoAlloggio();
        alloggio.setAreaGeografica(areaConIdNonValido);
        alloggio.setHost(host);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.registraAlloggio(alloggio))
                .isInstanceOf(DatiAlloggioNonValidiException.class)
                .hasMessage("Selezionare un'area geografica valida.");

        assertThat(host.getAlloggio()).isNull();
        verify(areaRepository, never()).findById(any());
        verify(alloggioRepository, never()).saveAndFlush(any(Alloggio.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void creaAlloggioRifiutaAreaIdAssenteONonValida(String areaId) {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.creaAlloggio(
                        host, areaId, "Via Ripa di Porta Ticinese 25", TIPOLOGIA, INIZIO, FINE))
                .isInstanceOf(DatiAlloggioNonValidiException.class);

        verify(areaRepository, never()).findById(any());
        verify(alloggioRepository, never()).saveAndFlush(any(Alloggio.class));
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
