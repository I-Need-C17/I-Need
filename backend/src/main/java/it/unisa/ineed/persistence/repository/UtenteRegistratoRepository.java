package it.unisa.ineed.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface UtenteRegistratoRepository extends JpaRepository<UtenteRegistrato, String> {

    Optional<UtenteRegistrato> findByEmail(String email);

    List<UtenteRegistrato> findByRuolo(Ruolo ruolo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UtenteRegistrato u where u.idUtente = :idUtente")
    Optional<UtenteRegistrato> findByIdForUpdate(@Param("idUtente") String idUtente);
}
