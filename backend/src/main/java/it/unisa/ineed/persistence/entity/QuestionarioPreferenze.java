package it.unisa.ineed.persistence.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "questionario_preferenze")
public class QuestionarioPreferenze {

    @Id
    private String idQuestionario;

    @OneToMany(mappedBy = "questionario")
    private List<Domanda> domande = new ArrayList<>();

    public QuestionarioPreferenze() {
    }

    public String getIdQuestionario() {
        return idQuestionario;
    }

    public void setIdQuestionario(String idQuestionario) {
        this.idQuestionario = idQuestionario;
    }

    public List<Domanda> getDomande() {
        return domande;
    }

    public void setDomande(List<Domanda> domande) {
        this.domande = domande;
    }
}
