package com.healthtech.hospital.exception;
/**
 * Lançada quando se tenta internar um paciente em um quarto que já atingiu
 * a sua capacidade máxima de ocupação.
 */
public class QuartoSemVagasException extends RegraDeNegocioException {
 public QuartoSemVagasException(String mensagem) { super(mensagem); }
}
