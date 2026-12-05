package com.healthtech.hospital.regras;

import com.healthtech.hospital.exception.InternacaoSimultaneaException;
import com.healthtech.hospital.exception.QuartoSemVagasException;
import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.SituacaoQuarto;
import com.healthtech.hospital.model.enums.TipoQuarto;
import com.healthtech.hospital.service.regras.RegrasInternacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Controle de internações e ocupação: vagas, capacidade máxima,
 * alta com atualização da disponibilidade e internações simultâneas.
 */
class RegrasInternacaoTest {

    private final RegrasInternacao regras = new RegrasInternacao();
    private final List<Internacao> internacoes = new ArrayList<>();
    private MedicoClinicoGeral medico;
    private Quarto apartamento;  // capacidade 2
    private Quarto uti;          // capacidade 1
    private long proximoId = 1;

    @BeforeEach
    void preparar() {
        medico = comId(new MedicoClinicoGeral(), 50L);
        medico.setNome("Dr. Paulo");
        apartamento = quarto(1L, "102", TipoQuarto.APARTAMENTO, 2);
        uti = quarto(2L, "201", TipoQuarto.UTI, 1);
    }

    // ---------------- Disponibilidade de vagas ----------------

    @Test
    @DisplayName("Quarto vazio tem vaga e a internação é aceita")
    void quartoComVaga() {
        Internacao nova = internacao(paciente("Ana"), apartamento);
        assertEquals(0, regras.calcularOcupacao(apartamento, internacoes));
        assertDoesNotThrow(() -> regras.validarInternacao(nova, internacoes));
    }

    @Test
    @DisplayName("Internar em quarto sem vagas lança QuartoSemVagasException")
    void quartoSemVagas() {
        internar(paciente("Ana"), uti);
        Internacao nova = internacao(paciente("Carlos"), uti);
        assertThrows(QuartoSemVagasException.class, () -> regras.validarInternacao(nova, internacoes));
    }

    // ---------------- Capacidade máxima ----------------

    @Test
    @DisplayName("Ocupação nunca ultrapassa a capacidade máxima do quarto")
    void capacidadeMaxima() {
        internar(paciente("Ana"), apartamento);
        assertEquals(SituacaoQuarto.DISPONIVEL, apartamento.getSituacao());

        internar(paciente("Carlos"), apartamento);
        assertEquals(2, regras.calcularOcupacao(apartamento, internacoes));
        assertEquals(SituacaoQuarto.OCUPADO, apartamento.getSituacao());

        Internacao terceira = internacao(paciente("Beatriz"), apartamento);
        assertThrows(QuartoSemVagasException.class, () -> regras.validarInternacao(terceira, internacoes));
        assertEquals(2, regras.calcularOcupacao(apartamento, internacoes));
    }

    @Test
    @DisplayName("A ocupação de um quarto não é afetada por internações de outros quartos")
    void ocupacaoPorQuarto() {
        internar(paciente("Ana"), uti);
        assertEquals(1, regras.calcularOcupacao(uti, internacoes));
        assertEquals(0, regras.calcularOcupacao(apartamento, internacoes));
    }

    // ---------------- Alta ----------------

    @Test
    @DisplayName("A alta libera o leito e atualiza a disponibilidade do quarto")
    void altaAtualizaDisponibilidade() {
        Internacao internacao = internar(paciente("Ana"), uti);
        assertEquals(SituacaoQuarto.OCUPADO, uti.getSituacao());

        internacao.registrarAlta(LocalDate.now());
        regras.atualizarSituacaoDoQuarto(uti, internacoes);

        assertFalse(internacao.isAtiva());
        assertEquals(0, regras.calcularOcupacao(uti, internacoes));
        assertEquals(SituacaoQuarto.DISPONIVEL, uti.getSituacao());
        assertDoesNotThrow(() -> regras.validarInternacao(internacao(paciente("Carlos"), uti), internacoes));
    }

    @Test
    @DisplayName("Internação com alta continua no histórico com entrada, saída e quarto")
    void historicoMantido() {
        Internacao internacao = internar(paciente("Ana"), apartamento);
        internacao.registrarAlta(LocalDate.now().plusDays(3));

        assertEquals(1, internacoes.size());
        assertEquals(LocalDate.now(), internacao.getDataEntrada());
        assertEquals(LocalDate.now().plusDays(3), internacao.getDataEfetivaAlta());
        assertSame(apartamento, internacao.getQuarto());
    }

    // ---------------- Internações simultâneas ----------------

    @Test
    @DisplayName("Paciente já internado não pode ser internado de novo (InternacaoSimultaneaException)")
    void internacaoSimultanea() {
        Paciente ana = paciente("Ana");
        internar(ana, apartamento);
        Internacao outra = internacao(ana, uti);
        assertThrows(InternacaoSimultaneaException.class, () -> regras.validarInternacao(outra, internacoes));
    }

    @Test
    @DisplayName("Depois da alta, o paciente pode ser internado novamente")
    void novaInternacaoAposAlta() {
        Paciente ana = paciente("Ana");
        internar(ana, apartamento).registrarAlta(LocalDate.now());
        assertDoesNotThrow(() -> regras.validarInternacao(internacao(ana, uti), internacoes));
    }

    @Test
    @DisplayName("Editar uma internação não conta o próprio leito como ocupado")
    void edicaoNaoContaPropriaVaga() {
        Internacao internacao = internar(paciente("Ana"), uti);
        internacao.setObservacoes("Atualizado");
        assertDoesNotThrow(() -> regras.validarInternacao(internacao, internacoes));
    }

    // ---------------- auxiliares ----------------

    private Internacao internar(Paciente paciente, Quarto quarto) {
        Internacao internacao = internacao(paciente, quarto);
        regras.validarInternacao(internacao, internacoes);
        internacoes.add(comId(internacao, proximoId++));
        regras.atualizarSituacaoDoQuarto(quarto, internacoes);
        return internacao;
    }

    private Internacao internacao(Paciente paciente, Quarto quarto) {
        Internacao i = new Internacao();
        i.setPaciente(paciente);
        i.setProfissional(medico);
        i.setQuarto(quarto);
        i.setDataEntrada(LocalDate.now());
        return i;
    }

    private Paciente paciente(String nome) {
        Paciente p = comId(new Paciente(), 100 + proximoId++);
        p.setNome(nome);
        p.setCpf("cpf-" + nome);
        return p;
    }

    private Quarto quarto(Long id, String numero, TipoQuarto tipo, int capacidade) {
        Quarto q = comId(new Quarto(), id);
        q.setNumero(numero);
        q.setAndar(1);
        q.setTipo(tipo);
        q.setCapacidadeMaxima(capacidade);
        return q;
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
                    // procura na superclasse
                }
            }
            throw new IllegalArgumentException("Campo id não encontrado");
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
