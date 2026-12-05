package com.healthtech.hospital.regras;

import com.healthtech.hospital.exception.AtendimentoIndisponivelException;
import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.service.regras.RegrasAgenda;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Controle de disponibilidade e agendamentos:
 * disponibilidade do profissional, atendimentos simultâneos do paciente e reserva de sala cirúrgica.
 */
class RegrasAgendaTest {

    private static final LocalDateTime NOVE_HORAS = LocalDateTime.of(2030, 3, 10, 9, 0);

    private final RegrasAgenda regras = new RegrasAgenda();
    private Paciente ana;
    private Paciente carlos;
    private MedicoClinicoGeral drPaulo;
    private MedicoClinicoGeral draJulia;
    private Cirurgiao drMarcos;
    private Cirurgiao draFernanda;

    @BeforeEach
    void preparar() {
        ana = paciente(1L, "Ana");
        carlos = paciente(2L, "Carlos");
        drPaulo = comId(new MedicoClinicoGeral(), 10L);
        drPaulo.setNome("Dr. Paulo");
        draJulia = comId(new MedicoClinicoGeral(), 11L);
        draJulia.setNome("Dra. Júlia");
        drMarcos = comId(new Cirurgiao(), 12L);
        drMarcos.setNome("Dr. Marcos");
        drMarcos.setAreaCirurgica("Geral");
        draFernanda = comId(new Cirurgiao(), 13L);
        draFernanda.setNome("Dra. Fernanda");
        draFernanda.setAreaCirurgica("Geral");
    }

    // ---------------- Disponibilidade do profissional ----------------

    @Test
    @DisplayName("Profissional não pode ter dois atendimentos no mesmo horário")
    void profissionalOcupado() {
        ConsultaRotina existente = consulta(ana, drPaulo, NOVE_HORAS);
        ConsultaRotina nova = consulta(carlos, drPaulo, NOVE_HORAS.plusMinutes(15));

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(ex.getMessage().contains("Dr. Paulo"));
    }

    @Test
    @DisplayName("Profissional livre: horários consecutivos não conflitam")
    void horariosConsecutivos() {
        ConsultaRotina existente = consulta(ana, drPaulo, NOVE_HORAS);              // 09:00 - 09:30
        ConsultaRotina nova = consulta(carlos, drPaulo, NOVE_HORAS.plusMinutes(30)); // 09:30 - 10:00
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(nova, List.of(existente)));
    }

    @Test
    @DisplayName("Profissionais diferentes podem atender no mesmo horário")
    void profissionaisDiferentes() {
        ConsultaRotina existente = consulta(ana, drPaulo, NOVE_HORAS);
        ConsultaRotina nova = consulta(carlos, draJulia, NOVE_HORAS);
        assertTrue(regras.estaDisponivel(nova, List.of(existente)));
    }

    @Test
    @DisplayName("Consulta cancelada libera o horário do profissional")
    void canceladaLiberaHorario() {
        ConsultaRotina cancelada = consulta(ana, drPaulo, NOVE_HORAS);
        cancelada.cancelar();
        ConsultaRotina nova = consulta(carlos, drPaulo, NOVE_HORAS);
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(nova, List.of(cancelada)));
    }

    @Test
    @DisplayName("Duração informada é respeitada no cálculo do conflito")
    void duracaoInformada() {
        ConsultaRotina longa = consulta(ana, drPaulo, NOVE_HORAS);
        longa.setDuracaoMinutos(90);                                              // 09:00 - 10:30
        ConsultaRotina nova = consulta(carlos, drPaulo, NOVE_HORAS.plusHours(1)); // 10:00 - 10:30
        assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(nova, List.of(longa)));
    }

    @Test
    @DisplayName("Ao editar, o atendimento não conflita com ele mesmo")
    void edicaoNaoConflitaConsigoMesma() {
        ConsultaRotina consulta = comId(consulta(ana, drPaulo, NOVE_HORAS), 100L);
        ConsultaRotina mesmaDoBanco = comId(consulta(ana, drPaulo, NOVE_HORAS), 100L);
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(consulta, List.of(mesmaDoBanco)));
    }

    // ---------------- Atendimentos simultâneos do paciente ----------------

    @Test
    @DisplayName("Paciente não pode ter dois atendimentos simultâneos")
    void pacienteSimultaneo() {
        ConsultaRotina existente = consulta(ana, drPaulo, NOVE_HORAS);
        ConsultaRotina nova = consulta(ana, draJulia, NOVE_HORAS.plusMinutes(10));

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(ex.getMessage().contains("Ana"));
    }

    @Test
    @DisplayName("Paciente em cirurgia não pode ter consulta no mesmo período")
    void pacienteEmCirurgia() {
        ProcedimentoCirurgico cirurgia = cirurgia(ana, drMarcos, "Sala 1", NOVE_HORAS); // 09:00 - 11:00
        ConsultaRotina consulta = consulta(ana, drPaulo, NOVE_HORAS.plusHours(1));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(consulta, List.of(cirurgia)));
    }

    @Test
    @DisplayName("Emergência em andamento ocupa o paciente, mas uma nova emergência nunca é bloqueada")
    void emergencias() {
        AtendimentoEmergencia emergencia = new AtendimentoEmergencia();
        emergencia.setPaciente(ana);
        emergencia.setProfissional(drPaulo);
        emergencia.setPrioridade(PrioridadeEmergencia.ALTA);
        emergencia.setDataHora(NOVE_HORAS);

        ConsultaRotina consulta = consulta(ana, draJulia, NOVE_HORAS.plusMinutes(20));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(consulta, List.of(emergencia)));
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(emergencia, List.of(consulta)));
    }

    // ---------------- Sala cirúrgica ----------------

    @Test
    @DisplayName("Sala cirúrgica não pode ser reservada para dois procedimentos no mesmo período")
    void salaReservada() {
        ProcedimentoCirurgico existente = cirurgia(ana, drMarcos, "Sala 1", NOVE_HORAS);
        ProcedimentoCirurgico nova = cirurgia(carlos, draFernanda, "sala 1", NOVE_HORAS.plusHours(1));

        AtendimentoIndisponivelException ex = assertThrows(AtendimentoIndisponivelException.class,
                () -> regras.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(ex.getMessage().toLowerCase().contains("sala"));
    }

    @Test
    @DisplayName("Salas diferentes podem ser usadas no mesmo horário")
    void salasDiferentes() {
        ProcedimentoCirurgico existente = cirurgia(ana, drMarcos, "Sala 1", NOVE_HORAS);
        ProcedimentoCirurgico nova = cirurgia(carlos, draFernanda, "Sala 2", NOVE_HORAS);
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(nova, List.of(existente)));
    }

    @Test
    @DisplayName("Sala é liberada quando a cirurgia é cancelada")
    void salaLiberadaAposCancelamento() {
        ProcedimentoCirurgico cancelada = cirurgia(ana, drMarcos, "Sala 1", NOVE_HORAS);
        cancelada.cancelar();
        ProcedimentoCirurgico nova = cirurgia(carlos, draFernanda, "Sala 1", NOVE_HORAS);
        assertDoesNotThrow(() -> regras.verificarDisponibilidade(nova, List.of(cancelada)));
    }

    // ---------------- auxiliares ----------------

    private ConsultaRotina consulta(Paciente paciente, Profissional profissional, LocalDateTime dataHora) {
        ConsultaRotina c = new ConsultaRotina();
        c.setPaciente(paciente);
        c.setProfissional(profissional);
        c.setDataHora(dataHora);
        c.setMotivo("Rotina");
        return c;
    }

    private ProcedimentoCirurgico cirurgia(Paciente paciente, Cirurgiao cirurgiao, String sala, LocalDateTime dataHora) {
        ProcedimentoCirurgico p = new ProcedimentoCirurgico();
        p.setPaciente(paciente);
        p.setProfissional(cirurgiao);
        p.setDataHora(dataHora);
        p.setDescricao("Cirurgia");
        p.setTipoCirurgia("Geral");
        p.setSalaCirurgica(sala);
        return p;
    }

    private Paciente paciente(Long id, String nome) {
        Paciente p = comId(new Paciente(), id);
        p.setNome(nome);
        p.setCpf("000000000" + id);
        return p;
    }

    /** As entidades não têm setId (o id é gerado pelo banco); nos testes ele é definido por reflexão. */
    static <T> T comId(T entidade, Long id) {
        try {
            Class<?> classe = entidade.getClass();
            while (classe != null) {
                try {
                    Field campo = classe.getDeclaredField("id");
                    campo.setAccessible(true);
                    campo.set(entidade, id);
                    return entidade;
                } catch (NoSuchFieldException e) {
                    classe = classe.getSuperclass();
                }
            }
            throw new IllegalArgumentException("Campo id não encontrado");
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
