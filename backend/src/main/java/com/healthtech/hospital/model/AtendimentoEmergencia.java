package com.healthtech.hospital.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.OptBoolean;
import com.healthtech.hospital.exception.ProfissionalIncompativelException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.model.enums.StatusEmergencia;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "tipo", requireTypeIdForSubtypes = OptBoolean.FALSE)
public class AtendimentoEmergencia extends Atendimento {

    /** Tempo de referência que um atendimento de emergência ocupa o médico. */
    public static final int DURACAO_PADRAO_MINUTOS = 60;

    @Enumerated(EnumType.STRING)
    private PrioridadeEmergencia prioridade;

    @Enumerated(EnumType.STRING)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StatusEmergencia status = StatusEmergencia.AGUARDANDO;

    @Override
    public void validar() {
        if (getDataHora() == null) setDataHora(LocalDateTime.now());
        validarComum();
        if (prioridade == null) {
            throw new RegraDeNegocioException("A prioridade do atendimento de emergência é obrigatória.");
        }
        if (!(getProfissional() instanceof Medico)) {
            throw new ProfissionalIncompativelException("O atendimento de emergência exige um médico responsável.");
        }
    }

    @Override
    protected int duracaoPadraoMinutos() { return DURACAO_PADRAO_MINUTOS; }

    @Override
    public String getSituacao() { return status.name(); }

    /** Enquanto aguarda ou está em andamento, a emergência ocupa o médico e o paciente. */
    @Override
    public boolean isOcupaAgenda() { return status != StatusEmergencia.CONCLUIDO; }

    /** Emergências não são agendadas: entram direto na fila por prioridade. */
    @Override
    @JsonIgnore
    public boolean isAgendavel() { return false; }

    @Override
    public void iniciar() {
        if (status != StatusEmergencia.AGUARDANDO) {
            throw new RegraDeNegocioException("Só é possível iniciar um atendimento que está aguardando avaliação.");
        }
        status = StatusEmergencia.INICIADO;
    }

    @Override
    public void concluir() {
        if (status != StatusEmergencia.INICIADO) {
            throw new RegraDeNegocioException("Só é possível concluir um atendimento que já foi iniciado.");
        }
        status = StatusEmergencia.CONCLUIDO;
    }

    public PrioridadeEmergencia getPrioridade() { return prioridade; }
    public void setPrioridade(PrioridadeEmergencia prioridade) { this.prioridade = prioridade; }
    public StatusEmergencia getStatus() { return status; }
}
