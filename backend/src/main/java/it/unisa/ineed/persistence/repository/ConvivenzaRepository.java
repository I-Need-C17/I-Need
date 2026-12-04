package it.unisa.ineed.persistence.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import it.unisa.ineed.persistence.entity.Convivenza;
import it.unisa.ineed.persistence.entity.StatoConvivenza;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface ConvivenzaRepository extends JpaRepository<Convivenza, String> {

    @Query("""
            select c from Convivenza c
            where (:stato is null or c.stato = :stato)
              and (cast(:inizioDa as LocalDate) is null or c.dataInizio >= :inizioDa)
              and (cast(:inizioA as LocalDate) is null or c.dataInizio <= :inizioA)
              and (cast(:fineDa as LocalDate) is null or c.dataFinePrevista >= :fineDa)
              and (cast(:fineA as LocalDate) is null or c.dataFinePrevista <= :fineA)
              and (cast(:nominativoHost as String) is null or
                   lower(trim(concat(c.host.nome,
                       case when c.host.cognome is null or trim(c.host.cognome) = ''
                            then '' else concat(' ', trim(c.host.cognome)) end))) =
                   lower(cast(:nominativoHost as String)))
              and (cast(:nominativoGuest as String) is null or
                   lower(trim(concat(c.guest.nome,
                       case when c.guest.cognome is null or trim(c.guest.cognome) = ''
                            then '' else concat(' ', trim(c.guest.cognome)) end))) =
                   lower(cast(:nominativoGuest as String)))
            order by c.dataInizio desc, c.codice asc
            """)
    List<Convivenza> findByFiltri(
            @Param("stato") StatoConvivenza stato,
            @Param("inizioDa") LocalDate inizioDa,
            @Param("inizioA") LocalDate inizioA,
            @Param("fineDa") LocalDate fineDa,
            @Param("fineA") LocalDate fineA,
            @Param("nominativoHost") String nominativoHost,
            @Param("nominativoGuest") String nominativoGuest);

    boolean existsByHostAndStato(UtenteRegistrato host, StatoConvivenza stato);

    boolean existsByGuestAndStato(UtenteRegistrato guest, StatoConvivenza stato);

    Optional<Convivenza> findByProposta(it.unisa.ineed.persistence.entity.PropostaAbbinamento proposta);
}
