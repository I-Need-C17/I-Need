package it.unisa.ineed.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.RichiestaAbitativa;
import it.unisa.ineed.persistence.entity.StatoRichiesta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface RichiestaAbitativaRepository extends JpaRepository<RichiestaAbitativa, String> {

    List<RichiestaAbitativa> findByGuest(UtenteRegistrato guest);

    List<RichiestaAbitativa> findByStato(StatoRichiesta stato);

    boolean existsByGuestAndStato(UtenteRegistrato guest, StatoRichiesta stato);

    Optional<RichiestaAbitativa> findFirstByCodiceStartingWithOrderByCodiceDesc(String prefisso);
}
