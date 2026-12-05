package com.healthtech.hospital.controller;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.funcional.Criterio;
import com.healthtech.hospital.funcional.Ordenacoes;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.service.AtendimentoService;

@RestController
@RequestMapping("/atendimentos")
public class AtendimentoController {
    private final AtendimentoService atendimentoService;

    public AtendimentoController(AtendimentoService atendimentoService) {
        this.atendimentoService = atendimentoService;
    }

    @GetMapping
    public List<Atendimento> buscar(
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long profissionalId,
            @RequestParam(required = false) String situacao,
            @RequestParam(required = false) String modalidade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(defaultValue = "data") String ordem) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("A data final não pode ser anterior à data inicial.");
        }
        Criterio<Atendimento> criterio = atendimentoService.montarCriterio(
                pacienteId, profissionalId, situacao, modalidade, inicio, fim);
        Comparator<Atendimento> comparador = Ordenacoes.porNome(ordem)
                .orElseThrow(() -> new RegraDeNegocioException(
                        "Ordenação inválida. Use: data, data_desc, paciente, profissional ou prioridade."));
        return atendimentoService.buscar(criterio, comparador);
    }
}