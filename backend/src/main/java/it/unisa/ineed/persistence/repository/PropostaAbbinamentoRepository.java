package it.unisa.ineed.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.PropostaAbbinamento;
import it.unisa.ineed.persistence.entity.StatoProposta;
import it.unisa.ineed.persistence.entity.UtenteRegistrato;

public interface PropostaAbbinamentoRepository extends JpaRepository<PropostaAbbinamento, String> {

    List<PropostaAbbinamento> findByHostOrRichiestaGuest(
            UtenteRegistrato host, UtenteRegistrato guest);

    boolean existsByHostAndStato(UtenteRegistrato host, StatoProposta stato);

    boolean existsByRichiestaGuestAndStato(UtenteRegistrato guest, StatoProposta stato);
}
