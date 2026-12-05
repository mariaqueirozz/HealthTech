package com.healthtech.hospital.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.healthtech.hospital.funcional.Criterio;
import com.healthtech.hospital.funcional.CriteriosAtendimento;
import com.healthtech.hospital.funcional.Ordenacoes;
import com.healthtech.hospital.funcional.ProcessadorDeDados;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.AtendimentoEmergencia;
import com.healthtech.hospital.repository.AtendimentoEmergenciaRepository;
import com.healthtech.hospital.repository.AtendimentoRepository;

@Service
public class AtendimentoService {
    private final AtendimentoRepository atendimentoRepository;
    private final AtendimentoEmergenciaRepository emergenciaRepository;

    public AtendimentoService(AtendimentoRepository atendimentoRepository,
                              AtendimentoEmergenciaRepository emergenciaRepository) {
        this.atendimentoRepository = atendimentoRepository;
        this.emergenciaRepository = emergenciaRepository;
    }

    public List<Atendimento> buscar(Criterio<Atendimento> criterio, Comparator<Atendimento> ordem) {
        return ProcessadorDeDados.filtrarEOrdenar(atendimentoRepository.findAll(), criterio, ordem);
    }

    public Criterio<Atendimento> montarCriterio(Long pacienteId, Long profissionalId, String situacao,
                                                String modalidade, LocalDate inicio, LocalDate fim) {
        return Criterio.<Atendimento>todos()
                .e(Criterio.se(pacienteId != null, CriteriosAtendimento.doPaciente(pacienteId)))
                .e(Criterio.se(profissionalId != null, CriteriosAtendimento.doProfissional(profissionalId)))
                .e(Criterio.se(temTexto(situacao), CriteriosAtendimento.comSituacao(situacao)))
                .e(Criterio.se(temTexto(modalidade), CriteriosAtendimento.daModalidade(modalidade)))
                .e(Criterio.se(inicio != null || fim != null, CriteriosAtendimento.entreDias(inicio, fim)));
    }

    public List<AtendimentoEmergencia> filaDeEmergencia() {
        Criterio<AtendimentoEmergencia> naoConcluidos = AtendimentoEmergencia::isOcupaAgenda;
        return ProcessadorDeDados.filtrarEOrdenar(emergenciaRepository.findAll(), naoConcluidos,
                Ordenacoes.porPrioridade());
    }

    public List<AtendimentoEmergencia> emergenciasPorPrioridade() {
        return ProcessadorDeDados.filtrarEOrdenar(emergenciaRepository.findAll(), Criterio.todos(),
                Ordenacoes.porPrioridade());
    }

    private static boolean temTexto(String s) {
        return s != null && !s.isBlank();
    }
}