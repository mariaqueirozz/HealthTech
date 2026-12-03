package com.healthtech.hospital.exception;

/**
 * Lançada quando o profissional não é compatível com a modalidade do atendimento:
 * especialista de outra área numa consulta especializada, cirurgião não habilitado
 * para o tipo de cirurgia ou profissional que não é médico.
 */
public class ProfissionalIncompativelException extends RegraDeNegocioException {
    public ProfissionalIncompativelException(String mensagem) { super(mensagem); }
}