package it.unisa.ineed.persistence.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.AreaGeografica;

public interface AreaGeograficaRepository extends JpaRepository<AreaGeografica, String> {

    Optional<AreaGeografica> findByCittaAndZona(String citta, String zona);
}
