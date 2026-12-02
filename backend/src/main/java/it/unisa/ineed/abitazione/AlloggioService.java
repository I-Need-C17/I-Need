package it.unisa.ineed.abitazione;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public AlloggioService(AlloggioRepository alloggioRepository,
            AreaGeograficaRepository areaGeograficaRepository) {
        this.alloggioRepository = Objects.requireNonNull(alloggioRepository);
        this.areaGeograficaRepository = Objects.requireNonNull(areaGeograficaRepository);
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

    public Alloggio creaAlloggio(UtenteRegistrato host, String areaId, String indirizzo,
            String tipologia, LocalDate dataInizio, LocalDate dataFine) {
        AreaGeografica area = null;
        if (areaId != null && !areaId.isBlank()) {
            area = areaGeograficaRepository.findById(areaId.trim()).orElse(null);
        }

        List<String> errori = verificaDatiAlloggio(indirizzo, tipologia, area, dataInizio, dataFine);
        if (!errori.isEmpty()) {
            throw new DatiAlloggioNonValidiException(errori);
        }

        Alloggio alloggio = new Alloggio();
        alloggio.setHost(host);
        alloggio.setAreaGeografica(area);
        alloggio.setIndirizzo(indirizzo.trim());
        alloggio.setTipologia(tipologia.trim());
        alloggio.setDataInizioDisponibilita(dataInizio);
        alloggio.setDataFineDisponibilita(dataFine);
        return alloggio;
    }

    @Transactional
    public Boolean registraAlloggio(Alloggio a) {
        Objects.requireNonNull(a, "alloggio");
        UtenteRegistrato host = a.getHost();
        if (host == null || host.getRuolo() != Ruolo.HOST) {
            throw new org.springframework.security.access.AccessDeniedException("Accesso consentito solo agli Host.");
        }
        List<String> errori = verificaDatiAlloggio(a.getIndirizzo(), a.getTipologia(),
                a.getAreaGeografica(), a.getDataInizioDisponibilita(), a.getDataFineDisponibilita());
        if (!errori.isEmpty()) {
            throw new DatiAlloggioNonValidiException(errori);
        }

        String idArea = a.getAreaGeografica().getIdArea();
        try {
            if (alloggioRepository.findByHost(host).isPresent()) {
                throw new AlloggioGiaRegistratoException("L'Host possiede gia un alloggio registrato.");
            }
            AreaGeografica area = areaGeograficaRepository.findById(idArea.trim())
                    .orElseThrow(() -> new DatiAlloggioNonValidiException(
                            List.of("Selezionare un'area geografica valida.")));
            a.setAreaGeografica(area);
            a.setIndirizzo(a.getIndirizzo().trim());
            a.setTipologia(a.getTipologia().trim());
            a.setStato(StatoAlloggio.DISPONIBILE);
            a.setCodice(generaCodice(LocalDate.now().getYear()));
            alloggioRepository.save(a);
        } catch (DataAccessException e) {
            return Boolean.FALSE;
        }
        host.setAlloggio(a);
        return Boolean.TRUE;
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
