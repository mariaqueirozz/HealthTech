package com.healthtech.hospital.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.OptBoolean;
import com.healthtech.hospital.exception.ProfissionalIncompativelException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.model.enums.StatusCirurgia;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "tipo", requireTypeIdForSubtypes = OptBoolean.FALSE)
public class ProcedimentoCirurgico extends Atendimento {

    /** Duração usada quando a duração da cirurgia não é informada. */
    public static final int DURACAO_PADRAO_MINUTOS = 120;

    @Column(length = 2000)
    private String descricao;

    private String tipoCirurgia;

    /** Sala cirúrgica reservada para o procedimento (ex.: "Sala 1", "Centro Cirúrgico B"). */
    private String salaCirurgica;

    @Column(length = 2000)
    private String observacoesPreOperatorias;

    @Column(length = 2000)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private String observacoesPosOperatorias;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime dataHoraEfetiva;

    @Enumerated(EnumType.STRING)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StatusCirurgia status = StatusCirurgia.AGENDADO;

    @Override
    public void validar() {
        validarComum();
        if (descricao == null || descricao.isBlank()) {
            throw new RegraDeNegocioException("A descrição do procedimento é obrigatória.");
        }
        if (tipoCirurgia == null || tipoCirurgia.isBlank()) {
            throw new RegraDeNegocioException("O tipo de cirurgia é obrigatório.");
        }
        if (salaCirurgica == null || salaCirurgica.isBlank()) {
            throw new RegraDeNegocioException("A sala cirúrgica é obrigatória.");
        }
        if (!(getProfissional() instanceof Cirurgiao cirurgiao)) {
            throw new ProfissionalIncompativelException("O procedimento cirúrgico exige um cirurgião responsável.");
        }
        if (!cirurgiao.habilitadoPara(tipoCirurgia)) {
            throw new ProfissionalIncompativelException("O cirurgião " + cirurgiao.getNome()
                    + " (área: " + cirurgiao.getAreaCirurgica() + ") não é habilitado para cirurgias do tipo "
                    + tipoCirurgia + ".");
        }
    }

    @Override
    protected int duracaoPadraoMinutos() { return DURACAO_PADRAO_MINUTOS; }

    @Override
    public String getSituacao() { return status.name(); }

    /** Agendado ou em andamento: a sala, o cirurgião e o paciente estão reservados. */
    @Override
    public boolean isOcupaAgenda() {
        return status == StatusCirurgia.AGENDADO || status == StatusCirurgia.EM_ANDAMENTO;
    }

    /** Verifica se os dois procedimentos usam a mesma sala (sem diferenciar maiúsculas/espaços). */
    public boolean mesmaSala(ProcedimentoCirurgico outro) {
        return outro != null && salaCirurgica != null && outro.getSalaCirurgica() != null
                && salaCirurgica.trim().equalsIgnoreCase(outro.getSalaCirurgica().trim());
    }

    @Override
    public void iniciar() {
        if (status != StatusCirurgia.AGENDADO) {
            throw new RegraDeNegocioException("Só é possível iniciar um procedimento agendado.");
        }
        dataHoraEfetiva = LocalDateTime.now();
        status = StatusCirurgia.EM_ANDAMENTO;
    }

    @Override
    public void concluir() {
        if (status != StatusCirurgia.EM_ANDAMENTO) {
            throw new RegraDeNegocioException("Não é permitido concluir um procedimento que não foi iniciado.");
        }
        status = StatusCirurgia.CONCLUIDO;
    }

    @Override
    public void cancelar() {
        if (status == StatusCirurgia.CONCLUIDO || status == StatusCirurgia.CANCELADO) {
            throw new RegraDeNegocioException("Um procedimento " + status + " não pode ser cancelado.");
        }
        status = StatusCirurgia.CANCELADO;
    }

    @Override
    public void registrarObservacoes(String observacoes) {
        if (status != StatusCirurgia.EM_ANDAMENTO && status != StatusCirurgia.CONCLUIDO) {
            throw new RegraDeNegocioException("As observações pós-operatórias só podem ser registradas após o início do procedimento.");
        }
        this.observacoesPosOperatorias = observacoes;
    }

    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getTipoCirurgia() { return tipoCirurgia; }
    public void setTipoCirurgia(String tipoCirurgia) { this.tipoCirurgia = tipoCirurgia; }
    public String getSalaCirurgica() { return salaCirurgica; }
    public void setSalaCirurgica(String salaCirurgica) { this.salaCirurgica = salaCirurgica; }
    public String getObservacoesPreOperatorias() { return observacoesPreOperatorias; }
    public void setObservacoesPreOperatorias(String o) { this.observacoesPreOperatorias = o; }
    public String getObservacoesPosOperatorias() { return observacoesPosOperatorias; }
    public LocalDateTime getDataHoraEfetiva() { return dataHoraEfetiva; }
    public StatusCirurgia getStatus() { return status; }
}
