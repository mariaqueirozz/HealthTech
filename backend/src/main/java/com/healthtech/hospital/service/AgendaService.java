package com.healthtech.hospital.service;

import com.healthtech.hospital.exception.AtendimentoIndisponivelException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.funcional.Criterio;
import com.healthtech.hospital.funcional.CriteriosAtendimento;
import com.healthtech.hospital.funcional.Ordenacoes;
import com.healthtech.hospital.funcional.ProcessadorDeDados;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.ConsultaRotina;
import com.healthtech.hospital.model.Paciente;
import com.healthtech.hospital.model.Profissional;
import com.healthtech.hospital.repository.AtendimentoRepository;
import com.healthtech.hospital.repository.PacienteRepository;
import com.healthtech.hospital.repository.ProfissionalRepository;
import com.healthtech.hospital.service.regras.RegrasAgenda;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Controle de disponibilidade e agendamentos.
 * Antes de salvar qualquer consulta ou cirurgia, os controllers chamam
 * {@link #verificarDisponibilidade(Atendimento)}.
 */
@Service
public class AgendaService {

    private final AtendimentoRepository atendimentoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final RegrasAgenda regras = new RegrasAgenda();

    public AgendaService(AtendimentoRepository atendimentoRepository,
                         PacienteRepository pacienteRepository,
                         ProfissionalRepository profissionalRepository) {
        this.atendimentoRepository = atendimentoRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
    }

    /**
     * @throws AtendimentoIndisponivelException se o profissional, o paciente ou a sala
     *         já estiverem ocupados no período do atendimento.
     */
    public void verificarDisponibilidade(Atendimento atendimento) {
        regras.verificarDisponibilidade(atendimento, atendimentoRepository.findAll());
    }

    
    public List<Atendimento> agendaDoProfissional(Long profissionalId, LocalDate dia) {
        return agenda(CriteriosAtendimento.doProfissional(profissionalId), dia);
    }

    
    public List<Atendimento> agendaDoPaciente(Long pacienteId, LocalDate dia) {
        return agenda(CriteriosAtendimento.doPaciente(pacienteId), dia);
    }

    
    public Disponibilidade consultar(Long profissionalId, Long pacienteId, LocalDateTime dataHora,
                                     Integer duracaoMinutos, Long ignorarAtendimentoId) {
        if (profissionalId == null || dataHora == null) {
            throw new RegraDeNegocioException("Informe profissionalId e dataHora.");
        }
        Profissional profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(() -> new RegraDeNegocioException("Profissional não encontrado."));
        Paciente paciente = pacienteId == null ? null : pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new RegraDeNegocioException("Paciente não encontrado."));

        ConsultaRotina simulacao = new ConsultaRotina();
        simulacao.setProfissional(profissional);
        simulacao.setPaciente(paciente);
        simulacao.setDataHora(dataHora);
        simulacao.setDuracaoMinutos(duracaoMinutos);

        Criterio<Atendimento> outros = Criterio.se(ignorarAtendimentoId != null,
                a -> !ignorarAtendimentoId.equals(a.getId()));
        List<Atendimento> existentes = ProcessadorDeDados.filtrar(atendimentoRepository.findAll(), outros);
        try {
            regras.verificarDisponibilidade(simulacao, existentes);
            return new Disponibilidade(true, "Horário disponível.");
        } catch (AtendimentoIndisponivelException e) {
            return new Disponibilidade(false, e.getMessage());
        }
    }

    private List<Atendimento> agenda(Criterio<Atendimento> dono, LocalDate dia) {
        LocalDate data = dia == null ? LocalDate.now() : dia;
        Criterio<Atendimento> criterio = dono
                .e(CriteriosAtendimento.entreDias(data, data))
                .e(CriteriosAtendimento.emAberto());
        return ProcessadorDeDados.filtrarEOrdenar(atendimentoRepository.findAll(), criterio, Ordenacoes.porDataHora());
    }

    
    public record Disponibilidade(boolean disponivel, String mensagem) {}
}
