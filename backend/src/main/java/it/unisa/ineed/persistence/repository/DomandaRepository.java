package it.unisa.ineed.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.Domanda;
import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;

public interface DomandaRepository extends JpaRepository<Domanda, String> {

    List<Domanda> findByQuestionario(QuestionarioPreferenze questionario);
}
