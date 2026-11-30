package it.unisa.ineed.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.Risposta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface RispostaRepository extends JpaRepository<Risposta, String> {

    List<Risposta> findByConvivente(UtenteRegistrato convivente);
}
