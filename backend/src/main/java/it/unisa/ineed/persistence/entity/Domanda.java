package it.unisa.ineed.persistence.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "domanda")
public class Domanda {

    @Id
    @Column(name = "id_domanda")
    private String idDomanda;

    private String testo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String opzioni;

    @ManyToOne(optional = false)
    @JoinColumn(name = "questionario_id", nullable = false)
    private QuestionarioPreferenze questionario;

    public Domanda() {
    }

    public String getIdDomanda() {
        return idDomanda;
    }

    public void setIdDomanda(String idDomanda) {
        this.idDomanda = idDomanda;
    }

    public String getTesto() {
        return testo;
    }

    public void setTesto(String testo) {
        this.testo = testo;
    }

    public String getOpzioni() {
        return opzioni;
    }

    public void setOpzioni(String opzioni) {
        this.opzioni = opzioni;
    }

    public QuestionarioPreferenze getQuestionario() {
        return questionario;
    }

    public void setQuestionario(QuestionarioPreferenze questionario) {
        this.questionario = questionario;
    }
}
