package com.healthtech.hospital.exception;
/**
 * Lançada quando se tenta internar um paciente que já possui uma internação ativa
 * (sem data efetiva de alta). Um paciente só pode ocupar um leito por vez.
 */
public class InternacaoSimultaneaException extends RegraDeNegocioException {
 public InternacaoSimultaneaException(String mensagem) { super(mensagem); }
}
