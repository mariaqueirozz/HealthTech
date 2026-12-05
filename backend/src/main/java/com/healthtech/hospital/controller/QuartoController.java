package com.healthtech.hospital.controller;

import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.model.Quarto;
import com.healthtech.hospital.repository.InternacaoRepository;
import com.healthtech.hospital.repository.QuartoRepository;
import com.healthtech.hospital.service.InternacaoService;
import com.healthtech.hospital.service.InternacaoService.OcupacaoQuarto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/quartos")
public class QuartoController {
    private final QuartoRepository quartoRepository;
    private final InternacaoRepository internacaoRepository;
    private final InternacaoService internacaoService;

    public QuartoController(QuartoRepository quartoRepository, InternacaoRepository internacaoRepository,
                            InternacaoService internacaoService) {
        this.quartoRepository = quartoRepository;
        this.internacaoRepository = internacaoRepository;
        this.internacaoService = internacaoService;
    }

    @GetMapping
    public List<Quarto> listar() { return quartoRepository.findAll(); }

    /** Quartos com pelo menos uma vaga para internação. */
    @GetMapping("/disponiveis")
    public List<Quarto> disponiveis() { return internacaoService.quartosDisponiveis(); }

    /** Cada quarto com a ocupação atual e a quantidade de vagas. */
    @GetMapping("/ocupacao")
    public List<OcupacaoQuarto> ocupacao() { return internacaoService.ocupacaoDosQuartos(); }

    @GetMapping("/{id}")
    public ResponseEntity<Quarto> buscar(@PathVariable Long id) {
        return quartoRepository.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** Histórico de internações do quarto (mais recentes primeiro). */
    @GetMapping("/{id}/internacoes")
    public List<Internacao> historico(@PathVariable Long id) {
        return internacaoRepository.findByQuarto_IdOrderByDataEntradaDesc(id);
    }

    @PostMapping
    public ResponseEntity<Quarto> cadastrar(@Valid @RequestBody Quarto quarto) {
        quarto.validar();
        return ResponseEntity.status(HttpStatus.CREATED).body(quartoRepository.save(quarto));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Quarto> atualizar(@PathVariable Long id, @Valid @RequestBody Quarto dados) {
        return quartoRepository.buscarPorIdComBloqueio(id).map(quarto -> {
            long ocupacao = internacaoRepository.countByQuarto_IdAndDataEfetivaAltaIsNull(id);
            if (dados.getCapacidadeMaxima() < ocupacao) {
                throw new RegraDeNegocioException("O quarto possui " + ocupacao
                        + " paciente(s) internado(s); a capacidade máxima não pode ser menor que isso.");
            }
            quarto.setNumero(dados.getNumero());
            quarto.setAndar(dados.getAndar());
            quarto.setCapacidadeMaxima(dados.getCapacidadeMaxima());
            quarto.setTipo(dados.getTipo());
            quarto.atualizarSituacao(ocupacao);
            return ResponseEntity.ok(quartoRepository.save(quarto));
        }).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        if (!quartoRepository.existsById(id)) return ResponseEntity.notFound().build();
        if (!internacaoRepository.findByQuarto_IdOrderByDataEntradaDesc(id).isEmpty()) {
            throw new RegraDeNegocioException("O quarto possui histórico de internações e não pode ser excluído.");
        }
        quartoRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
