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
import it.unisa.ineed.persistence.repository.UtenteRegistratoRepository;

@Service
@Transactional(readOnly = true)
public class AlloggioService {

    private static final Set<String> TIPOLOGIE = Set.of(
            "Stanza singola",
            "Stanza singola in appartamento condiviso",
            "Stanza singola con bagno privato",
            "Monolocale",
            "Appartamento");

    private final UtenteRegistratoRepository utenteRegistratoRepository;
    private final AlloggioRepository alloggioRepository;
    private final AreaGeograficaRepository areaGeograficaRepository;

    public AlloggioService(UtenteRegistratoRepository utenteRegistratoRepository,
            AlloggioRepository alloggioRepository,
            AreaGeograficaRepository areaGeograficaRepository) {
        this.utenteRegistratoRepository = Objects.requireNonNull(utenteRegistratoRepository);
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
    public Boolean registraAlloggio(Alloggio a) {
        Objects.requireNonNull(a, "alloggio");
        UtenteRegistrato host = a.getHost();
        if (host == null || host.getRuolo() != Ruolo.HOST) {
            throw new org.springframework.security.access.AccessDeniedException("Accesso consentito solo agli Host.");
        }
        List<String> errori = verificaDatiAlloggio(a.getIndirizzo(), a.getTipologia(),
                a.getAreaGeografica(), a.getDataInizioDisponibilita(), a.getDataFineDisponibilita());
        if (!errori.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errori));
        }

        String idArea = a.getAreaGeografica().getIdArea();
        if (idArea == null || idArea.isBlank()) {
            throw new IllegalArgumentException("Selezionare un'area geografica valida.");
        }

        try {
            if (host.getAlloggio() != null || alloggioRepository.findByHost(host).isPresent()) {
                throw new AlloggioGiaRegistratoException("L'Host possiede gia un alloggio registrato.");
            }
            AreaGeografica area = areaGeograficaRepository.findById(idArea.trim())
                    .orElseThrow(() -> new IllegalArgumentException("Selezionare un'area geografica valida."));
            a.setAreaGeografica(area);
            a.setIndirizzo(a.getIndirizzo().trim());
            a.setTipologia(a.getTipologia().trim());
            a.setStato(StatoAlloggio.DISPONIBILE);
            a.setCodice(generaCodice(a.getDataInizioDisponibilita().getYear()));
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
        return alloggioRepository.findByHost(host).orElse(host.getAlloggio());
    }

    public Boolean coprePeriodo(Alloggio a, LocalDate inizio, LocalDate fine) {
        if (a == null || inizio == null || fine == null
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
