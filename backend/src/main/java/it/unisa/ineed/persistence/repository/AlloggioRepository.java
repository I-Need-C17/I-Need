package it.unisa.ineed.persistence.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.Alloggio;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface AlloggioRepository extends JpaRepository<Alloggio, String> {

    Optional<Alloggio> findByHost(UtenteRegistrato host);
}
