package it.unisa.ineed.abitazione;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.AreaGeografica;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.StatoAlloggio;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;
import it.unisa.ineed.persistence.repository.AlloggioRepository;
import it.unisa.ineed.persistence.repository.AreaGeograficaRepository;

@Service
@Transactional(readOnly = true)
public class AlloggioService {

    private static final Set<String> TIPOLOGIE = Set.of(
            "Stanza singola in appartamento condiviso",
            "Stanza doppia in appartamento condiviso",
            "Appartamento intero");

    private final AlloggioRepository alloggioRepository;
    private final AreaGeograficaRepository areaGeograficaRepository;
    private final TransactionTemplate transactionTemplate;

    public AlloggioService(AlloggioRepository alloggioRepository,
            AreaGeograficaRepository areaGeograficaRepository) {
        this(alloggioRepository, areaGeograficaRepository, null);
    }

    @Autowired
    public AlloggioService(AlloggioRepository alloggioRepository,
            AreaGeograficaRepository areaGeograficaRepository,
            PlatformTransactionManager transactionManager) {
        this.alloggioRepository = Objects.requireNonNull(alloggioRepository);
        this.areaGeograficaRepository = Objects.requireNonNull(areaGeograficaRepository);
        if (transactionManager == null) {
            this.transactionTemplate = null;
        } else {
            this.transactionTemplate = new TransactionTemplate(transactionManager);
            this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        }
    }

    public List<AreaGeografica> recuperaAree() {
        return areaGeograficaRepository.findAll();
    }

    public List<String> verificaDatiAlloggio(String indirizzo, String tipologia, AreaGeografica area,
            LocalDate dataInizio, LocalDate dataFine) {
        List<String> errori = new ArrayList<>();
        if (indirizzo == null || indirizzo.isBlank()) {
            errori.add("Inserire l'indirizzo.");
        }
        if (tipologia == null || !TIPOLOGIE.contains(tipologia.trim())) {
            errori.add("Selezionare una tipologia valida.");
        }
        if (area == null) {
            errori.add("Selezionare un'area geografica.");
        } else if (area.getIdArea() == null || area.getIdArea().isBlank()) {
            errori.add("Selezionare un'area geografica valida.");
        }
        if (dataInizio == null) {
            errori.add("Inserire la data di inizio.");
        }
        if (dataFine == null) {
            errori.add("Inserire la data di fine.");
        }
        if (dataInizio != null && dataFine != null) {
            if (!dataFine.isAfter(dataInizio)) {
                errori.add("La data di fine deve essere successiva alla data di inizio.");
            }
        }
        return errori;
    }

    @Transactional
    public Alloggio creaAlloggio(UtenteRegistrato host, String areaId, String indirizzo,
            String tipologia, LocalDate dataInizio, LocalDate dataFine) {
        Alloggio alloggio = new Alloggio();
        alloggio.setHost(host);
        if (areaId != null && !areaId.isBlank()) {
            AreaGeografica area = new AreaGeografica();
            area.setIdArea(areaId.trim());
            alloggio.setAreaGeografica(area);
        }
        alloggio.setIndirizzo(indirizzo);
        alloggio.setTipologia(tipologia);
        alloggio.setDataInizioDisponibilita(dataInizio);
        alloggio.setDataFineDisponibilita(dataFine);
        return persistiAlloggio(alloggio);
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Boolean registraAlloggio(Alloggio a) {
        Objects.requireNonNull(a, "alloggio");
        UtenteRegistrato host = a.getHost();
        Alloggio associazionePrecedente = host == null ? null : host.getAlloggio();
        try {
            if (transactionTemplate == null) {
                persistiAlloggio(a);
            } else {
                transactionTemplate.execute(status -> persistiAlloggio(a));
            }
            return Boolean.TRUE;
        } catch (DataAccessException e) {
            if (host != null) {
                host.setAlloggio(associazionePrecedente);
            }
            return Boolean.FALSE;
        }
    }

    public Alloggio recuperaAlloggio(UtenteRegistrato host) {
        if (host == null) {
            return null;
        }
        return alloggioRepository.findByHost(host).orElse(null);
    }

    public Boolean coprePeriodo(Alloggio a, LocalDate inizio, LocalDate fine) {
        if (a == null || inizio == null || fine == null || fine.isBefore(inizio)
                || a.getDataInizioDisponibilita() == null
                || a.getDataFineDisponibilita() == null) {
            return Boolean.FALSE;
        }
        return !inizio.isBefore(a.getDataInizioDisponibilita())
                && !fine.isAfter(a.getDataFineDisponibilita());
    }

    private Alloggio persistiAlloggio(Alloggio alloggio) {
        UtenteRegistrato host = alloggio.getHost();
        if (host == null || host.getRuolo() != Ruolo.HOST) {
            throw new org.springframework.security.access.AccessDeniedException("Accesso consentito solo agli Host.");
        }

        List<String> errori = verificaDatiAlloggio(alloggio.getIndirizzo(), alloggio.getTipologia(),
                alloggio.getAreaGeografica(), alloggio.getDataInizioDisponibilita(),
                alloggio.getDataFineDisponibilita());
        if (!errori.isEmpty()) {
            throw new DatiAlloggioNonValidiException(errori);
        }

        if (alloggioRepository.findByHost(host).isPresent()) {
            throw new AlloggioGiaRegistratoException("L'Host possiede gia un alloggio registrato.");
        }

        AreaGeografica areaInput = alloggio.getAreaGeografica();
        if (areaInput == null || areaInput.getIdArea() == null || areaInput.getIdArea().isBlank()) {
            throw new DatiAlloggioNonValidiException(List.of("Selezionare un'area geografica valida."));
        }
        String idArea = areaInput.getIdArea();
        AreaGeografica area = areaGeograficaRepository.findById(idArea.trim())
                .orElseThrow(() -> new DatiAlloggioNonValidiException(
                        List.of("Selezionare un'area geografica valida.")));
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo(alloggio.getIndirizzo().trim());
        alloggio.setTipologia(alloggio.getTipologia().trim());
        alloggio.setStato(StatoAlloggio.DISPONIBILE);
        alloggio.setCodice(generaCodice(LocalDate.now().getYear()));
        Alloggio salvato = alloggioRepository.saveAndFlush(alloggio);
        host.setAlloggio(salvato);
        return salvato;
    }

    private String generaCodice(int anno) {
        for (int progressivo = 1; progressivo <= 9999; progressivo++) {
            String codice = "AL-" + anno + "-" + String.format("%04d", progressivo);
            if (alloggioRepository.findById(codice).isEmpty()) {
                return codice;
            }
        }
        throw new IllegalStateException("Impossibile generare un codice alloggio univoco.");
    }
}
