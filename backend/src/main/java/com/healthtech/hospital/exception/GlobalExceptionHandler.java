
package com.healthtech.hospital.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converte as exceções da aplicação em respostas JSON padronizadas:
 * { timestamp, status, erro, tipo, mensagem }.
 * O campo "tipo" traz o nome da exceção, o que permite ao front-end
 * identificar exatamente qual regra de negócio foi violada.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Horário do profissional/paciente/sala já ocupado = 409 (conflito de agenda). */
    @ExceptionHandler(AtendimentoIndisponivelException.class)
    public ResponseEntity<Map<String, Object>> atendimentoIndisponivel(AtendimentoIndisponivelException ex) {
        return resposta(HttpStatus.CONFLICT, ex);
    }

    /** Quarto lotado = 409 (conflito de ocupação). */
    @ExceptionHandler(QuartoSemVagasException.class)
    public ResponseEntity<Map<String, Object>> quartoSemVagas(QuartoSemVagasException ex) {
        return resposta(HttpStatus.CONFLICT, ex);
    }

    /** Paciente já internado = 409. */
    @ExceptionHandler(InternacaoSimultaneaException.class)
    public ResponseEntity<Map<String, Object>> internacaoSimultanea(InternacaoSimultaneaException ex) {
        return resposta(HttpStatus.CONFLICT, ex);
    }

    /** Profissional sem a especialidade/área exigida = 422. */
    @ExceptionHandler(ProfissionalIncompativelException.class)
    public ResponseEntity<Map<String, Object>> profissionalIncompativel(ProfissionalIncompativelException ex) {
        return resposta(HttpStatusCode.valueOf(422), ex);
    }

    /** Demais regras de negócio = 422. Mensagens "... não encontrado(a)." viram 404. */
    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<Map<String, Object>> regraDeNegocio(RegraDeNegocioException ex) {
        String msg = ex.getMessage() == null ? "" : ex.getMessage();
        HttpStatusCode status = msg.toLowerCase().contains("não encontrad")
                ? HttpStatus.NOT_FOUND
                : HttpStatusCode.valueOf(422);
        return resposta(status, ex);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return resposta(HttpStatus.NOT_FOUND, ex);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException ex) {
        String mensagem = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return resposta(HttpStatus.BAD_REQUEST, "ValidacaoException", mensagem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "JsonInvalidoException",
                "Corpo da requisição inválido (JSON malformado, valor de enum inválido ou campo \"tipo\" ausente).");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> parametroInvalido(MethodArgumentTypeMismatchException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "ParametroInvalidoException",
                "Valor inválido para o parâmetro '" + ex.getName() + "'.");
    }

    /** Ex.: pacienteId / profissionalId / quartoId ausentes no JSON. */
    @ExceptionHandler(InvalidDataAccessApiUsageException.class)
    public ResponseEntity<Map<String, Object>> idAusente(InvalidDataAccessApiUsageException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "IdentificadorAusenteException",
                "Informe os identificadores obrigatórios (pacienteId, profissionalId, quartoId...).");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridade(DataIntegrityViolationException ex) {
        return resposta(HttpStatus.CONFLICT, "IntegridadeException",
                "Operação não permitida: registro duplicado (CPF, registro profissional ou número do quarto) ou em uso por outro registro.");
    }

    private ResponseEntity<Map<String, Object>> resposta(HttpStatusCode status, RuntimeException ex) {
        return resposta(status, ex.getClass().getSimpleName(), ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> resposta(HttpStatusCode status, String tipo, String mensagem) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", LocalDateTime.now().toString());
        corpo.put("status", status.value());
        corpo.put("erro", HttpStatus.valueOf(status.value()).getReasonPhrase());
        corpo.put("tipo", tipo);
        corpo.put("mensagem", mensagem);
        return ResponseEntity.status(status).body(corpo);
    }
}
