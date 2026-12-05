package com.healthtech.hospital.service.regras;

import com.healthtech.hospital.exception.InternacaoSimultaneaException;
import com.healthtech.hospital.exception.QuartoSemVagasException;
import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.model.Quarto;

import java.util.Collection;
import java.util.List;

/**
 * Regras de ocupação dos quartos e de internação. Não depende de banco de dados:
 * recebe o quarto e as internações já registradas e decide se a operação é permitida.
 */
public class RegrasInternacao {

    /** Quantidade de pacientes internados no quarto (internações ainda sem alta). */
    public long calcularOcupacao(Quarto quarto, Collection<Internacao> internacoes) {
        return internacoes.stream()
                .filter(Internacao::isAtiva)
                .filter(i -> mesmoQuarto(i.getQuarto(), quarto))
                .count();
    }

    /** Indica se o paciente da internação já está internado em outra internação ativa. */
    public boolean pacienteJaInternado(Internacao nova, Collection<Internacao> internacoes) {
        return internacoes.stream()
                .filter(Internacao::isAtiva)
                .filter(i -> !mesmaInternacao(i, nova))
                .anyMatch(i -> i.getPaciente() != null && i.getPaciente().mesmoPaciente(nova.getPaciente()));
    }

    /**
     * Valida uma nova internação:
     * dados obrigatórios, paciente sem outra internação ativa e quarto com vaga.
     *
     * @throws InternacaoSimultaneaException se o paciente já estiver internado.
     * @throws QuartoSemVagasException se o quarto estiver lotado.
     */
    public void validarInternacao(Internacao nova, Collection<Internacao> internacoes) {
        nova.validar();
        if (pacienteJaInternado(nova, internacoes)) {
            throw new InternacaoSimultaneaException("O paciente " + nova.getPaciente().getNome()
                    + " já possui uma internação ativa.");
        }
        Quarto quarto = nova.getQuarto();
        // Ao editar uma internação, ela própria não conta como ocupação do quarto.
        List<Internacao> outras = internacoes.stream().filter(i -> !mesmaInternacao(i, nova)).toList();
        quarto.verificarVaga(calcularOcupacao(quarto, outras));
    }

    /** Recalcula a situação (DISPONÍVEL/OCUPADO) do quarto a partir das internações. */
    public void atualizarSituacaoDoQuarto(Quarto quarto, Collection<Internacao> internacoes) {
        quarto.atualizarSituacao(calcularOcupacao(quarto, internacoes));
    }

    private boolean mesmaInternacao(Internacao a, Internacao b) {
        return a == b || (a.getId() != null && b.getId() != null && a.getId().equals(b.getId()));
    }

    private boolean mesmoQuarto(Quarto a, Quarto b) {
        return a != null && b != null && (a == b || (a.getId() != null && a.getId().equals(b.getId())));
    }
}
