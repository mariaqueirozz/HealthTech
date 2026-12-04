package com.healthtech.hospital.regras;

import com.healthtech.hospital.exception.*;
import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.model.enums.TipoQuarto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica se as exceções personalizadas são lançadas nas situações previstas
 * (validação da compatibilidade entre profissional e modalidade de atendimento).
 */
class ExcecoesPersonalizadasTest {

    private Paciente paciente() {
        Paciente p = new Paciente();
        p.setNome("Paciente Teste");
        p.setCpf("12345678900");
        return p;
    }

    private Cirurgiao cirurgiao(String area) {
        Cirurgiao c = new Cirurgiao();
        c.setNome("Dr. Cirurgião");
        c.setAreaCirurgica(area);
        return c;
    }

    private ProcedimentoCirurgico cirurgia(Profissional profissional, String tipo) {
        ProcedimentoCirurgico p = new ProcedimentoCirurgico();
        p.setPaciente(paciente());
        p.setProfissional(profissional);
        p.setDataHora(LocalDateTime.now().plusDays(1));
        p.setDescricao("Procedimento de teste");
        p.setTipoCirurgia(tipo);
        p.setSalaCirurgica("Sala 1");
        return p;
    }

    @Test
    @DisplayName("Exceções personalizadas são regras de negócio (herdam de RegraDeNegocioException)")
    void hierarquiaDasExcecoes() {
        assertInstanceOf(RegraDeNegocioException.class, new AtendimentoIndisponivelException("x"));
        assertInstanceOf(RegraDeNegocioException.class, new ProfissionalIncompativelException("x"));
        assertInstanceOf(RegraDeNegocioException.class, new QuartoSemVagasException("x"));
        assertInstanceOf(RegraDeNegocioException.class, new InternacaoSimultaneaException("x"));
    }

    @Test
    @DisplayName("Consulta especializada com especialista de outra área lança ProfissionalIncompativelException")
    void especialistaDeOutraArea() {
        MedicoEspecialista neurologista = new MedicoEspecialista();
        neurologista.setEspecialidade("Neurologia");

        ConsultaEspecializada consulta = new ConsultaEspecializada();
        consulta.setPaciente(paciente());
        consulta.setProfissional(neurologista);
        consulta.setDataHora(LocalDateTime.now().plusDays(1));
        consulta.setEspecialidade("Cardiologia");

        ProfissionalIncompativelException ex =
                assertThrows(ProfissionalIncompativelException.class, consulta::validar);
        assertTrue(ex.getMessage().contains("Cardiologia"));
    }

    @Test
    @DisplayName("Consulta especializada com clínico geral lança ProfissionalIncompativelException")
    void consultaEspecializadaComClinicoGeral() {
        ConsultaEspecializada consulta = new ConsultaEspecializada();
        consulta.setPaciente(paciente());
        consulta.setProfissional(new MedicoClinicoGeral());
        consulta.setDataHora(LocalDateTime.now().plusDays(1));
        consulta.setEspecialidade("Cardiologia");
        assertThrows(ProfissionalIncompativelException.class, consulta::validar);
    }

    @Test
    @DisplayName("Especialista da área correta é aceito (sem diferenciar maiúsculas)")
    void especialistaCompativel() {
        MedicoEspecialista cardiologista = new MedicoEspecialista();
        cardiologista.setEspecialidade("Cardiologia");

        ConsultaEspecializada consulta = new ConsultaEspecializada();
        consulta.setPaciente(paciente());
        consulta.setProfissional(cardiologista);
        consulta.setDataHora(LocalDateTime.now().plusDays(1));
        consulta.setEspecialidade("cardiologia");
        assertDoesNotThrow(consulta::validar);
    }

    @Test
    @DisplayName("Cirurgião não habilitado para o tipo de cirurgia lança ProfissionalIncompativelException")
    void cirurgiaoNaoHabilitado() {
        ProcedimentoCirurgico procedimento = cirurgia(cirurgiao("Ortopedia"), "Cardíaca");
        assertThrows(ProfissionalIncompativelException.class, procedimento::validar);
    }

    @Test
    @DisplayName("Cirurgião habilitado na área (ou cirurgião geral) pode operar")
    void cirurgiaoHabilitado() {
        assertDoesNotThrow(cirurgia(cirurgiao("Ortopedia"), "ortopedia")::validar);
        assertDoesNotThrow(cirurgia(cirurgiao("Geral"), "Cardíaca")::validar);
    }

    @Test
    @DisplayName("Procedimento cirúrgico com médico que não é cirurgião lança ProfissionalIncompativelException")
    void procedimentoSemCirurgiao() {
        MedicoEspecialista especialista = new MedicoEspecialista();
        especialista.setEspecialidade("Ortopedia");
        assertThrows(ProfissionalIncompativelException.class, cirurgia(especialista, "Ortopedia")::validar);
    }

    @Test
    @DisplayName("Procedimento cirúrgico exige sala cirúrgica")
    void procedimentoSemSala() {
        ProcedimentoCirurgico procedimento = cirurgia(cirurgiao("Geral"), "Geral");
        procedimento.setSalaCirurgica(" ");
        RegraDeNegocioException ex = assertThrows(RegraDeNegocioException.class, procedimento::validar);
        assertTrue(ex.getMessage().contains("sala"));
    }

    @Test
    @DisplayName("Emergência sem médico responsável lança ProfissionalIncompativelException")
    void emergenciaSemMedico() {
        AtendimentoEmergencia emergencia = new AtendimentoEmergencia();
        emergencia.setPaciente(paciente());
        emergencia.setPrioridade(PrioridadeEmergencia.ALTA);
        assertThrows(ProfissionalIncompativelException.class, emergencia::validar);
    }

    @Test
    @DisplayName("Quarto lotado lança QuartoSemVagasException")
    void quartoSemVagas() {
        Quarto quarto = new Quarto();
        quarto.setNumero("201");
        quarto.setAndar(2);
        quarto.setTipo(TipoQuarto.APARTAMENTO);
        quarto.setCapacidadeMaxima(2);

        assertDoesNotThrow(() -> quarto.verificarVaga(1));
        QuartoSemVagasException ex = assertThrows(QuartoSemVagasException.class, () -> quarto.verificarVaga(2));
        assertTrue(ex.getMessage().contains("201"));
        assertThrows(QuartoSemVagasException.class, () -> quarto.atualizarSituacao(3));
    }
}