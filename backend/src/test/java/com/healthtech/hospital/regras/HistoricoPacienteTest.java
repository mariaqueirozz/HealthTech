package com.healthtech.hospital.regras;

import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.model.enums.TipoQuarto;
import com.healthtech.hospital.service.HistoricoService;
import com.healthtech.hospital.service.HistoricoService.HistoricoPaciente;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoricoPacienteTest {

    @Test
    @DisplayName("Histórico reúne consultas, emergências, cirurgias e internações do paciente")
    void montaHistoricoCompleto() {
        Paciente ana = paciente(1L, "Ana");
        Paciente carlos = paciente(2L, "Carlos");
        MedicoClinicoGeral medico = comId(new MedicoClinicoGeral(), 10L);
        Cirurgiao cirurgiao = comId(new Cirurgiao(), 11L);
        cirurgiao.setAreaCirurgica("Geral");

        ConsultaRotina antiga = consulta(ana, medico, LocalDateTime.of(2030, 1, 10, 9, 0));
        ConsultaRotina recente = consulta(ana, medico, LocalDateTime.of(2030, 2, 10, 9, 0));
        ConsultaRotina deOutro = consulta(carlos, medico, LocalDateTime.of(2030, 2, 11, 9, 0));

        AtendimentoEmergencia emergencia = new AtendimentoEmergencia();
        emergencia.setPaciente(ana);
        emergencia.setProfissional(medico);
        emergencia.setPrioridade(PrioridadeEmergencia.ALTA);
        emergencia.setDataHora(LocalDateTime.of(2030, 1, 20, 22, 0));

        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico();
        cirurgia.setPaciente(ana);
        cirurgia.setProfissional(cirurgiao);
        cirurgia.setDataHora(LocalDateTime.of(2030, 1, 21, 8, 0));

        Quarto quarto = comId(new Quarto(), 5L);
        quarto.setNumero("101");
        quarto.setTipo(TipoQuarto.ENFERMARIA);
        quarto.setCapacidadeMaxima(4);

        Internacao internacaoAna = internacao(ana, medico, quarto, LocalDate.of(2030, 1, 20));
        Internacao internacaoCarlos = internacao(carlos, medico, quarto, LocalDate.of(2030, 1, 22));

        HistoricoPaciente historico = HistoricoService.montar(
                ana,
                List.of(antiga, deOutro, emergencia, recente, cirurgia),
                List.of(internacaoCarlos, internacaoAna)
        );

        assertSame(ana, historico.paciente());
        assertEquals(List.of(recente, antiga), historico.consultas());
        assertEquals(List.of(emergencia), historico.emergencias());
        assertEquals(List.of(cirurgia), historico.cirurgias());
        assertEquals(List.of(internacaoAna), historico.internacoes());
        assertEquals(2L, historico.totalPorModalidade().get("CONSULTA_ROTINA"));
        assertEquals(1L, historico.totalPorModalidade().get("EMERGENCIA"));
        assertEquals(1L, historico.totalPorModalidade().get("CIRURGIA"));
    }

    @Test
    @DisplayName("Paciente sem atendimentos tem histórico vazio")
    void historicoVazio() {
        HistoricoPaciente historico = HistoricoService.montar(
                paciente(3L, "Beatriz"),
                List.of(),
                List.of()
        );

        assertTrue(historico.consultas().isEmpty());
        assertTrue(historico.internacoes().isEmpty());
        assertTrue(historico.totalPorModalidade().isEmpty());
    }

    private ConsultaRotina consulta(Paciente paciente, Profissional profissional, LocalDateTime dataHora) {
        ConsultaRotina c = new ConsultaRotina();
        c.setPaciente(paciente);
        c.setProfissional(profissional);
        c.setDataHora(dataHora);
        c.setMotivo("Rotina");
        return c;
    }

    private Internacao internacao(Paciente paciente, Profissional medico, Quarto quarto, LocalDate entrada) {
        Internacao i = new Internacao();
        i.setPaciente(paciente);
        i.setProfissional(medico);
        i.setQuarto(quarto);
        i.setDataEntrada(entrada);
        return i;
    }

    private Paciente paciente(Long id, String nome) {
        Paciente p = comId(new Paciente(), id);
        p.setNome(nome);
        return p;
    }

    private static <T> T comId(T entidade, Long id) {
        try {
            for (Class<?> c = entidade.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    Field campo = c.getDeclaredField("id");
                    campo.setAccessible(true);
                    campo.set(entidade, id);
                    return entidade;
                } catch (NoSuchFieldException ignorado) {
                }
            }
            throw new IllegalArgumentException("Campo id não encontrado");
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}