package it.unisa.ineed.richieste;

import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;
import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.Risposta;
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

/** Façade del sottosistema Gestione richieste abitative. */
@Service
@Transactional(readOnly = true)
public class RichiestaAbitativaService {

    private final AreaGeograficaRepository areaGeograficaRepository;
    private final RichiestaAbitativaRepository richiestaAbitativaRepository;
    private final PropostaAbbinamentoRepository propostaAbbinamentoRepository;
    private final ConvivenzaRepository convivenzaRepository;
    private final RispostaRepository rispostaRepository;
    private final DomandaRepository domandaRepository;

    public RichiestaAbitativaService(AreaGeograficaRepository areaGeograficaRepository,
            RichiestaAbitativaRepository richiestaAbitativaRepository,
            PropostaAbbinamentoRepository propostaAbbinamentoRepository,
            ConvivenzaRepository convivenzaRepository,
            RispostaRepository rispostaRepository) {
        this(areaGeograficaRepository, richiestaAbitativaRepository, propostaAbbinamentoRepository,
                convivenzaRepository, rispostaRepository, null);
    }

    @Autowired
    public RichiestaAbitativaService(AreaGeograficaRepository areaGeograficaRepository,
            RichiestaAbitativaRepository richiestaAbitativaRepository,
            PropostaAbbinamentoRepository propostaAbbinamentoRepository,
            ConvivenzaRepository convivenzaRepository,
            RispostaRepository rispostaRepository,
            DomandaRepository domandaRepository) {
        this.areaGeograficaRepository = Objects.requireNonNull(areaGeograficaRepository);
        this.richiestaAbitativaRepository = Objects.requireNonNull(richiestaAbitativaRepository);
        this.propostaAbbinamentoRepository = Objects.requireNonNull(propostaAbbinamentoRepository);
        this.convivenzaRepository = Objects.requireNonNull(convivenzaRepository);
        this.rispostaRepository = Objects.requireNonNull(rispostaRepository);
        this.domandaRepository = domandaRepository;
    }

    public List<AreaGeografica> elencaAree() {
        return areaGeograficaRepository.findAll().stream()
                .sorted(Comparator.comparing(AreaGeografica::getCitta)
                        .thenComparing(AreaGeografica::getZona))
                .toList();
    }

    public Boolean puoPresentareRichiesta(UtenteRegistrato guest) {
        return motivoBloccoPresentazione(guest) == null;
    }

    public String motivoBloccoPresentazione(UtenteRegistrato guest) {
        richiediGuest(guest);
        if (!questionarioCompletato(guest)) {
            return "Completa il questionario prima di presentare una richiesta.";
        }
        if (richiestaAbitativaRepository.existsByGuestAndStato(guest, StatoRichiesta.ATTIVA)) {
            return "Hai già una richiesta abitativa attiva.";
        }
        if (propostaAbbinamentoRepository.existsByRichiestaGuestAndStato(
                guest, StatoProposta.IN_ATTESA_RISPOSTA)) {
            return "Hai una proposta di abbinamento in attesa di risposta.";
        }
        if (convivenzaRepository.existsByGuestAndStato(guest, StatoConvivenza.ATTIVA)) {
            return "Hai già una convivenza attiva.";
        }
        return null;
    }

    private boolean questionarioCompletato(UtenteRegistrato guest) {
        List<Risposta> risposte = rispostaRepository.findByConvivente(guest);
        if (risposte == null || risposte.isEmpty()) {
            return false;
        }
        DomandaRepository repository = Objects.requireNonNull(domandaRepository,
                "DomandaRepository è obbligatorio per verificare il questionario.");
        QuestionarioPreferenze questionario = new QuestionarioPreferenze();
        questionario.setIdQuestionario("QP-01");
        List<Domanda> domande = repository.findByQuestionario(questionario);
        if (domande == null || domande.isEmpty()) {
            return false;
        }

        Set<String> idDomande = new HashSet<>();
        for (Domanda domanda : domande) {
            if (domanda == null || domanda.getIdDomanda() == null) {
                return false;
            }
            idDomande.add(domanda.getIdDomanda());
        }

        Set<String> idDomandeRisposte = new HashSet<>();
        for (Risposta risposta : risposte) {
            if (risposta != null && risposta.getDomanda() != null
                    && risposta.getDomanda().getIdDomanda() != null) {
                idDomandeRisposte.add(risposta.getDomanda().getIdDomanda());
            }
        }
        return idDomandeRisposte.containsAll(idDomande);
    }

    public List<String> verificaDati(AreaGeografica area, LocalDate dataInizio, LocalDate dataFine) {
        String areaId = area == null ? null : area.getIdArea();
        return verificaDati(areaPersistita(areaId), areaId, dataInizio, dataFine);
    }

    private List<String> verificaDati(AreaGeografica areaPersistita, String areaId,
            LocalDate dataInizio, LocalDate dataFine) {
        List<String> campiErrati = new ArrayList<>();
        if (areaId == null || areaId.isBlank() || areaPersistita == null
                || areaPersistita.getCitta() == null || areaPersistita.getCitta().isBlank()
                || areaPersistita.getZona() == null || areaPersistita.getZona().isBlank()) {
            campiErrati.add("Selezionare un'area geografica valida.");
        }
        if (dataInizio == null) {
            campiErrati.add("Inserire la data di inizio.");
        }
        if (dataFine == null) {
            campiErrati.add("Inserire la data di fine.");
        }
        if (dataInizio != null && dataFine != null && !dataFine.isAfter(dataInizio)) {
            campiErrati.add("La data di fine deve essere successiva alla data di inizio.");
        }
        return campiErrati;
    }

    private AreaGeografica areaPersistita(String areaId) {
        if (areaId == null || areaId.isBlank()) {
            return null;
        }
        return areaGeograficaRepository.findById(areaId).orElse(null);
    }

    @Transactional
    public RichiestaAbitativa creaRichiesta(UtenteRegistrato guest, String areaId,
            LocalDate dataInizio, LocalDate dataFine) {
        richiediGuest(guest);
        String motivo = motivoBloccoPresentazione(guest);
        if (motivo != null) {
            throw new BloccoPresentazioneException(motivo);
        }
        AreaGeografica area = areaPersistita(areaId);
        List<String> campiErrati = verificaDati(area, areaId, dataInizio, dataFine);
        if (!campiErrati.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", campiErrati));
        }
        RichiestaAbitativa richiesta = new RichiestaAbitativa(
                guest, area, dataInizio, dataFine);
        richiesta.setCodice(generaCodice());
        richiesta.setStato(StatoRichiesta.ATTIVA);
        return richiestaAbitativaRepository.save(richiesta);
    }

    @Transactional
    public RichiestaAbitativa creaRichiesta(UtenteRegistrato guest, AreaGeografica area,
            LocalDate dataInizio, LocalDate dataFine) {
        return creaRichiesta(guest, area == null ? null : area.getIdArea(), dataInizio, dataFine);
    }

    @Transactional
    public Boolean registra(RichiestaAbitativa richiesta) {
        if (richiesta == null || richiesta.getGuest() == null) {
            throw new IllegalArgumentException("La richiesta e il Guest sono obbligatori.");
        }
        richiediGuest(richiesta.getGuest());
        try {
            if (!Boolean.TRUE.equals(puoPresentareRichiesta(richiesta.getGuest()))) {
                return false;
            }
            if (!verificaDati(richiesta.getAreaGeografica(), richiesta.getDataInizioPermanenza(),
                    richiesta.getDataFinePermanenza()).isEmpty()) {
                return false;
            }
            AreaGeografica area = areaGeograficaRepository.findById(
                    richiesta.getAreaGeografica().getIdArea()).orElse(null);
            if (area == null) {
                return false;
            }
            richiesta.setAreaGeografica(area);
            richiesta.setCodice(generaCodice());
            richiesta.setStato(StatoRichiesta.ATTIVA);
            richiestaAbitativaRepository.save(richiesta);
            return true;
        } catch (DataAccessException errorePersistenza) {
            return false;
        }
    }

    private String generaCodice() {
        String prefisso = String.format(Locale.ROOT, "RA-%04d-", Year.now().getValue());
        int ultimoProgressivo = richiestaAbitativaRepository
                .findFirstByCodiceStartingWithOrderByCodiceDesc(prefisso)
                .map(ultimaRichiesta -> {
                    String progressivo = ultimaRichiesta.getCodice().substring(prefisso.length());
                    if (!progressivo.matches("[0-9]{4}")) {
                        throw new IllegalStateException("Codice richiesta abitativa non valido.");
                    }
                    return Integer.parseInt(progressivo);
                })
                .orElse(0);
        if (ultimoProgressivo >= 9999) {
            throw new IllegalStateException("Progressivo richieste abitative esaurito per l'anno corrente.");
        }
        return String.format(Locale.ROOT, "%s%04d", prefisso, ultimoProgressivo + 1);
    }

    public List<RichiestaAbitativa> recuperaRichieste(UtenteRegistrato guest) {
        richiediGuest(guest);
        return richiestaAbitativaRepository.findByGuest(guest);
    }

    public List<RichiestaAbitativa> recuperaRichiesteAttive() {
        return richiestaAbitativaRepository.findByStato(StatoRichiesta.ATTIVA).stream()
                .sorted(Comparator.comparing(RichiestaAbitativa::getCodice))
                .toList();
    }

    public RichiestaAbitativa recuperaRichiesta(String codice) {
        return codice == null ? null : richiestaAbitativaRepository.findById(codice).orElse(null);
    }

    @Transactional
    public void segnaAbbinata(RichiestaAbitativa richiesta) {
        aggiornaStato(richiesta, StatoRichiesta.ABBINATA);
    }

    @Transactional
    public void segnaAnnullata(RichiestaAbitativa richiesta) {
        aggiornaStato(richiesta, StatoRichiesta.ANNULLATA);
    }

    private void aggiornaStato(RichiestaAbitativa richiesta, StatoRichiesta stato) {
        if (richiesta == null || richiesta.getCodice() == null) {
            throw new IllegalArgumentException("La richiesta deve essere persistita.");
        }
        RichiestaAbitativa persistita = richiestaAbitativaRepository.findById(richiesta.getCodice())
                .orElseThrow(() -> new IllegalArgumentException("Richiesta abitativa non trovata."));
        persistita.setStato(stato);
        richiestaAbitativaRepository.save(persistita);
    }

    private static void richiediGuest(UtenteRegistrato guest) {
        if (guest == null || guest.getRuolo() != Ruolo.GUEST) {
            throw new AccessDeniedException("L'operazione è riservata al Guest.");
        }
    }
}
