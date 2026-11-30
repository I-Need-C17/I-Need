package it.unisa.ineed.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.Ruolo;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface UtenteRegistratoRepository extends JpaRepository<UtenteRegistrato, String> {

    Optional<UtenteRegistrato> findByEmail(String email);

    List<UtenteRegistrato> findByRuolo(Ruolo ruolo);
}
