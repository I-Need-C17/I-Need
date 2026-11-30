package it.unisa.ineed.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import it.unisa.ineed.persistence.entity.QuestionarioPreferenze;

public interface QuestionarioPreferenzeRepository extends JpaRepository<QuestionarioPreferenze, String> {
}
