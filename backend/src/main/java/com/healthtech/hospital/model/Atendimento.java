package com.healthtech.hospital.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "tipo")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ConsultaRotina.class, name = "CONSULTA_ROTINA"),
        @JsonSubTypes.Type(value = ConsultaEspecializada.class, name = "CONSULTA_ESPECIALIZADA"),
        @JsonSubTypes.Type(value = AtendimentoEmergencia.class, name = "EMERGENCIA"),
        @JsonSubTypes.Type(value = ProcedimentoCirurgico.class, name = "CIRURGIA")
})
public abstract class Atendimento {

    public static final int DURACAO_MINIMA_MINUTOS = 5;
    public static final int DURACAO_MAXIMA_MINUTOS = 12 * 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Paciente paciente;

    @ManyToOne
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Profissional profissional;

    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long pacienteId;

    @Transient
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long profissionalId;

    private LocalDateTime dataHora;

    /** Duração prevista em minutos. Se não for informada, vale a duração padrão da modalidade. */
    private Integer duracaoMinutos;

    public abstract void validar();

    /** Duração usada quando o usuário não informa uma. */
    protected abstract int duracaoPadraoMinutos();

    /** Situação atual do atendimento (AGENDADA, CONCLUIDO, AGUARDANDO...), comum a todas as modalidades. */
    public abstract String getSituacao();

    /**
     * Indica se o atendimento ainda reserva o horário do profissional, do paciente e da sala.
     * Atendimentos cancelados, concluídos ou com não comparecimento liberam a agenda.
     */
    @JsonIgnore
    public abstract boolean isOcupaAgenda();

    /**
     * Indica se o atendimento é marcado com antecedência (consultas e cirurgias).
     * Emergências não são agendadas: entram na fila por prioridade.
     */
    @JsonIgnore
    public boolean isAgendavel() { return true; }

    /** Modalidade do atendimento, igual ao valor do campo "tipo" no JSON. */
    public String getModalidade() {
        JsonSubTypes.Type[] tipos = Atendimento.class.getAnnotation(JsonSubTypes.class).value();
        for (JsonSubTypes.Type tipo : tipos) {
            if (tipo.value().isInstance(this)) return tipo.name();
        }
        return getClass().getSimpleName();
    }

    protected void validarComum() {
        if (paciente == null) throw new RegraDeNegocioException("Paciente é obrigatório.");
        if (dataHora == null) throw new RegraDeNegocioException("Data e horário são obrigatórios.");
        if (duracaoMinutos != null
                && (duracaoMinutos < DURACAO_MINIMA_MINUTOS || duracaoMinutos > DURACAO_MAXIMA_MINUTOS)) {
            throw new RegraDeNegocioException("A duração deve estar entre " + DURACAO_MINIMA_MINUTOS
                    + " e " + DURACAO_MAXIMA_MINUTOS + " minutos.");
        }
    }

    /** Horário previsto de término (início + duração). */
    public LocalDateTime getHorarioTermino() {
        return dataHora == null ? null : dataHora.plusMinutes(getDuracaoMinutos());
    }

    /**
     * Verifica se os períodos [início, término) dos dois atendimentos se sobrepõem.
     * Um atendimento que começa exatamente quando o outro termina não é conflito.
     */
    public boolean sobrepoe(Atendimento outro) {
        if (outro == null || dataHora == null || outro.getDataHora() == null) return false;
        return dataHora.isBefore(outro.getHorarioTermino()) && outro.getDataHora().isBefore(getHorarioTermino());
    }

    /** Compara pela identidade do objeto ou, se já persistidos, pelo id. */
    public boolean mesmoAtendimento(Atendimento outro) {
        return outro != null && (this == outro || (id != null && id.equals(outro.getId())));
    }

    public void confirmar() { throw naoSuportada("confirmar"); }
    public void iniciar() { throw naoSuportada("iniciar"); }
    public void concluir() { throw naoSuportada("concluir"); }
    public void cancelar() { throw naoSuportada("cancelar"); }
    public void marcarNaoComparecimento() { throw naoSuportada("marcar não comparecimento"); }
    public void registrarObservacoes(String observacoes) { throw naoSuportada("registrar observações"); }
    private RegraDeNegocioException naoSuportada(String acao) {
        return new RegraDeNegocioException("A operação '" + acao + "' não se aplica a este tipo de atendimento.");
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public void setPaciente(Paciente paciente) { this.paciente = paciente; }
    public Profissional getProfissional() { return profissional; }
    public void setProfissional(Profissional profissional) { this.profissional = profissional; }
    public Long getPacienteId() { return pacienteId; }
    public void setPacienteId(Long pacienteId) { this.pacienteId = pacienteId; }
    public Long getProfissionalId() { return profissionalId; }
    public void setProfissionalId(Long profissionalId) { this.profissionalId = profissionalId; }
    public LocalDateTime getDataHora() { return dataHora; }
    public void setDataHora(LocalDateTime dataHora) { this.dataHora = dataHora; }
    public int getDuracaoMinutos() { return duracaoMinutos != null ? duracaoMinutos : duracaoPadraoMinutos(); }
    public void setDuracaoMinutos(Integer duracaoMinutos) { this.duracaoMinutos = duracaoMinutos; }
}