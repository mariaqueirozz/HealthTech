package com.healthtech.hospital.exception;

/**
 * Lançada quando um atendimento não pode ser agendado porque o horário já está ocupado:
 * o profissional já tem outro atendimento no período, o paciente já tem um atendimento
 * simultâneo ou a sala cirúrgica já está reservada.
 */
public class AtendimentoIndisponivelException extends RegraDeNegocioException {
    public AtendimentoIndisponivelException(String mensagem) { super(mensagem); }
}