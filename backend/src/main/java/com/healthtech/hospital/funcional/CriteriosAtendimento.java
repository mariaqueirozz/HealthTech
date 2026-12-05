package com.healthtech.hospital.funcional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.AtendimentoEmergencia;
import com.healthtech.hospital.model.Consulta;
import com.healthtech.hospital.model.ProcedimentoCirurgico;

public final class CriteriosAtendimento {
    private CriteriosAtendimento() {}

    public static Criterio<Atendimento> doPaciente(Long pacienteId) {
        return a -> a.getPaciente() != null && a.getPaciente().getId() != null
                && a.getPaciente().getId().equals(pacienteId);
    }

    public static Criterio<Atendimento> doProfissional(Long profissionalId) {
        return a -> a.getProfissional() != null && a.getProfissional().getId() != null
                && a.getProfissional().getId().equals(profissionalId);
    }

    public static Criterio<Atendimento> comSituacao(String situacao) {
        return a -> a.getSituacao() != null && a.getSituacao().equalsIgnoreCase(situacao);
    }

    public static Criterio<Atendimento> daModalidade(String modalidade) {
        return a -> a.getModalidade().equalsIgnoreCase(modalidade);
    }

    public static Criterio<Atendimento> noPeriodo(LocalDateTime inicio, LocalDateTime fim) {
        return a -> a.getDataHora() != null
                && (inicio == null || !a.getDataHora().isBefore(inicio))
                && (fim == null || !a.getDataHora().isAfter(fim));
    }

    public static Criterio<Atendimento> entreDias(LocalDate inicio, LocalDate fim) {
        return noPeriodo(inicio == null ? null : inicio.atStartOfDay(),
                fim == null ? null : fim.atTime(23, 59, 59));
    }

    public static Criterio<Atendimento> consultas() {
        return a -> a instanceof Consulta;
    }

    public static Criterio<Atendimento> emergencias() {
        return a -> a instanceof AtendimentoEmergencia;
    }

    public static Criterio<Atendimento> cirurgias() {
        return a -> a instanceof ProcedimentoCirurgico;
    }

    public static Criterio<Atendimento> emAberto() {
        return Atendimento::isOcupaAgenda;
    }
}