
package com.healthtech.hospital.service;

import com.healthtech.hospital.exception.RecursoNaoEncontradoException;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.model.Paciente;
import com.healthtech.hospital.repository.AtendimentoRepository;
import com.healthtech.hospital.repository.InternacaoRepository;
import com.healthtech.hospital.repository.PacienteRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.Collection;

@Service
public class HistoricoService {

    private final PacienteRepository pacienteRepository;
    private final AtendimentoRepository atendimentoRepository;
    private final InternacaoRepository internacaoRepository;

    public HistoricoService(
            PacienteRepository pacienteRepository,
            AtendimentoRepository atendimentoRepository,
            InternacaoRepository internacaoRepository) {
        this.pacienteRepository = pacienteRepository;
        this.atendimentoRepository = atendimentoRepository;
        this.internacaoRepository = internacaoRepository;
    }

    public HistoricoPaciente buscar(Long pacienteId) {
        Paciente paciente = pacienteRepository.findById(pacienteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado."));

        List<Atendimento> atendimentos = atendimentoRepository.findAll().stream()
                .filter(a -> a.getPaciente() != null
                        && Objects.equals(a.getPaciente().getId(), pacienteId))
                .sorted(Comparator.comparing(
                        Atendimento::getDataHora,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<Internacao> internacoes = internacaoRepository.findAll().stream()
                .filter(i -> i.getPaciente() != null
                        && Objects.equals(i.getPaciente().getId(), pacienteId))
                .sorted(Comparator.comparing(
                        Internacao::getDataEntrada,
                        Comparator.nullsLast(Comparator.<LocalDate>reverseOrder())))
                .toList();

        List<Atendimento> consultas = atendimentos.stream()
                .filter(a -> a.getModalidade().equals("CONSULTA_ROTINA")
                        || a.getModalidade().equals("CONSULTA_ESPECIALIZADA"))
                .toList();

        List<Atendimento> emergencias = atendimentos.stream()
                .filter(a -> a.getModalidade().equals("EMERGENCIA"))
                .toList();

        List<Atendimento> cirurgias = atendimentos.stream()
                .filter(a -> a.getModalidade().equals("CIRURGIA"))
                .toList();

        Map<String, Long> totalPorModalidade = atendimentos.stream()
                .collect(Collectors.groupingBy(
                        Atendimento::getModalidade,
                        Collectors.counting()));

        return new HistoricoPaciente(
                paciente,
                consultas,
                emergencias,
                cirurgias,
                internacoes,
                totalPorModalidade
        );
    }

    public static HistoricoPaciente montar(
            Paciente paciente,
            Collection<Atendimento> atendimentos,
            Collection<Internacao> internacoes) {

        List<Atendimento> doPaciente = atendimentos.stream()
                .filter(a -> a.getPaciente() != null
                        && Objects.equals(a.getPaciente().getId(), paciente.getId()))
                .sorted(Comparator.comparing(
                        Atendimento::getDataHora,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<Internacao> internacoesPaciente = internacoes.stream()
                .filter(i -> i.getPaciente() != null
                        && Objects.equals(i.getPaciente().getId(), paciente.getId()))
                .sorted(Comparator.comparing(
                        Internacao::getDataEntrada,
                        Comparator.nullsLast(Comparator.<LocalDate>reverseOrder())))
                .toList();

        List<Atendimento> consultas = doPaciente.stream()
                .filter(a -> "CONSULTA_ROTINA".equals(a.getModalidade())
                        || "CONSULTA_ESPECIALIZADA".equals(a.getModalidade()))
                .toList();

        List<Atendimento> emergencias = doPaciente.stream()
                .filter(a -> "EMERGENCIA".equals(a.getModalidade()))
                .toList();

        List<Atendimento> cirurgias = doPaciente.stream()
                .filter(a -> "CIRURGIA".equals(a.getModalidade()))
                .toList();

        Map<String, Long> totalPorModalidade = doPaciente.stream()
                .collect(Collectors.groupingBy(
                        Atendimento::getModalidade,
                        Collectors.counting()));

        return new HistoricoPaciente(
                paciente,
                consultas,
                emergencias,
                cirurgias,
                internacoesPaciente,
                totalPorModalidade
        );
    }

    public record HistoricoPaciente(
            Paciente paciente,
            List<Atendimento> consultas,
            List<Atendimento> emergencias,
            List<Atendimento> cirurgias,
            List<Internacao> internacoes,
            Map<String, Long> totalPorModalidade) {
    }
}
