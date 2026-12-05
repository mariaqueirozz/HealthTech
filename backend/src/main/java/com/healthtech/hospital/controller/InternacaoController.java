package com.healthtech.hospital.controller;

import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.service.InternacaoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Internações. As regras ficam no {@link InternacaoService}; o controller só recebe e devolve dados.
 * <pre>
 * GET   /internacoes?pacienteId=1&quartoId=2&ativas=true   (filtros opcionais = histórico)
 * POST  /internacoes                                       (QuartoSemVagasException / InternacaoSimultaneaException)
 * PUT   /internacoes/{id}                                  (editar / transferir de quarto)
 * PATCH /internacoes/{id}/alta?data=2026-12-10             (alta: libera o leito)
 * </pre>
 */
@RestController
@RequestMapping("/internacoes")
public class InternacaoController {

    private final InternacaoService internacaoService;

    public InternacaoController(InternacaoService internacaoService) {
        this.internacaoService = internacaoService;
    }

    @GetMapping
    public List<Internacao> listar(@RequestParam(required = false) Long pacienteId,
                                   @RequestParam(required = false) Long quartoId,
                                   @RequestParam(required = false) Boolean ativas) {
        return internacaoService.listar(pacienteId, quartoId, ativas);
    }

    @GetMapping("/{id}")
    public Internacao buscar(@PathVariable Long id) {
        return internacaoService.buscar(id);
    }

    @PostMapping
    public ResponseEntity<Internacao> cadastrar(@RequestBody Internacao internacao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(internacaoService.internar(internacao));
    }

    @PutMapping("/{id}")
    public Internacao atualizar(@PathVariable Long id, @RequestBody Internacao dados) {
        return internacaoService.atualizar(id, dados);
    }

    @PatchMapping("/{id}/alta")
    public Internacao registrarAlta(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return internacaoService.registrarAlta(id, data);
    }
}
