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
              and (:idHost is null or c.host.idUtente = :idHost)
              and (:idGuest is null or c.guest.idUtente = :idGuest)
            """)
    List<Convivenza> findByFiltri(
            @Param("stato") StatoConvivenza stato,
            @Param("inizioDa") LocalDate inizioDa,
            @Param("inizioA") LocalDate inizioA,
            @Param("fineDa") LocalDate fineDa,
            @Param("fineA") LocalDate fineA,
            @Param("idHost") String idHost,
            @Param("idGuest") String idGuest);

    boolean existsByHostAndStato(UtenteRegistrato host, StatoConvivenza stato);

    boolean existsByGuestAndStato(UtenteRegistrato guest, StatoConvivenza stato);

    Optional<Convivenza> findByProposta(it.unisa.ineed.persistence.entity.PropostaAbbinamento proposta);
}
