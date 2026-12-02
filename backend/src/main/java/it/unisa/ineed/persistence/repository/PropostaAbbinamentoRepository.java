package it.unisa.ineed.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface PropostaAbbinamentoRepository extends JpaRepository<PropostaAbbinamento, String> {

    List<PropostaAbbinamento> findByHostOrRichiestaGuest(
            UtenteRegistrato host, UtenteRegistrato guest);

    boolean existsByHostAndStato(UtenteRegistrato host, StatoProposta stato);

    boolean existsByRichiestaGuestAndStato(UtenteRegistrato guest, StatoProposta stato);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PropostaAbbinamento p where p.codice = :codice")
    Optional<PropostaAbbinamento> findByIdForUpdate(@Param("codice") String codice);
}
