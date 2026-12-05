package com.healthtech.hospital.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.stereotype.Service;

import com.healthtech.hospital.funcional.Criterio;
import com.healthtech.hospital.funcional.CriteriosAtendimento;
import com.healthtech.hospital.funcional.CriteriosQuarto;
import com.healthtech.hospital.funcional.ProcessadorDeDados;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.model.Quarto;
import com.healthtech.hospital.model.enums.StatusConsulta;
import com.healthtech.hospital.repository.AtendimentoRepository;
import com.healthtech.hospital.repository.InternacaoRepository;
import com.healthtech.hospital.repository.QuartoRepository;

@Service
public class IndicadorService {
    public static final Function<Atendimento, String> POR_MODALIDADE = Atendimento::getModalidade;

    public static final Function<Atendimento, String> POR_PROFISSIONAL =
            a -> a.getProfissional() == null ? "Sem profissional" : a.getProfissional().getNome();

    private final AtendimentoRepository atendimentoRepository;
    private final QuartoRepository quartoRepository;
    private final InternacaoRepository internacaoRepository;

    public IndicadorService(AtendimentoRepository atendimentoRepository, QuartoRepository quartoRepository,
                            InternacaoRepository internacaoRepository) {
        this.atendimentoRepository = atendimentoRepository;
        this.quartoRepository = quartoRepository;
        this.internacaoRepository = internacaoRepository;
    }

    public Indicadores calcular(LocalDate inicio, LocalDate fim) {
        Criterio<Atendimento> periodo = Criterio.se(inicio != null || fim != null,
                CriteriosAtendimento.entreDias(inicio, fim));
        List<Atendimento> atendimentos = ProcessadorDeDados.filtrar(atendimentoRepository.findAll(), periodo);
        List<Quarto> quartos = quartoRepository.findAll();
        List<Internacao> internacoes = internacaoRepository.findAll();

        return new Indicadores(
                inicio, fim,
                consultasRealizadas(atendimentos),
                ProcessadorDeDados.contarPor(atendimentos, POR_MODALIDADE),
                ProcessadorDeDados.contarPor(atendimentos, POR_PROFISSIONAL),
                ProcessadorDeDados.contar(quartos, CriteriosQuarto.disponivel()),
                ProcessadorDeDados.contar(quartos, CriteriosQuarto.ocupado()),
                ProcessadorDeDados.contar(internacoes, Internacao::isAtiva),
                atendimentos.size());
    }

    public static long consultasRealizadas(List<Atendimento> atendimentos) {
        return ProcessadorDeDados.contar(atendimentos, CriteriosAtendimento.consultas()
                .e(CriteriosAtendimento.comSituacao(StatusConsulta.CONCLUIDA.name())));
    }

    public record Indicadores(
            LocalDate inicio,
            LocalDate fim,
            long consultasRealizadas,
            Map<String, Long> atendimentosPorModalidade,
            Map<String, Long> atendimentosPorProfissional,
            long quartosDisponiveis,
            long quartosOcupados,
            long pacientesInternados,
            long totalAtendimentos) {}
}