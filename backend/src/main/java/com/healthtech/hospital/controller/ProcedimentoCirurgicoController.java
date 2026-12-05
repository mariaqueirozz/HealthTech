package com.healthtech.hospital.controller;

import com.healthtech.hospital.exception.RecursoNaoEncontradoException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.StatusCirurgia;
import com.healthtech.hospital.repository.*;
import com.healthtech.hospital.service.AgendaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.function.Consumer;

@RestController
@RequestMapping("/procedimentos-cirurgicos")
public class ProcedimentoCirurgicoController {
    private final ProcedimentoCirurgicoRepository procedimentoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final AgendaService agendaService;

    public ProcedimentoCirurgicoController(ProcedimentoCirurgicoRepository procedimentoRepository,
                                           PacienteRepository pacienteRepository,
                                           ProfissionalRepository profissionalRepository,
                                           AgendaService agendaService) {
        this.procedimentoRepository = procedimentoRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.agendaService = agendaService;
    }

    /** Filtros opcionais: ?cirurgiaoId=1 e ?status=AGENDADO */
    @GetMapping
    public List<ProcedimentoCirurgico> listar(@RequestParam(required = false) Long cirurgiaoId,
                                              @RequestParam(required = false) StatusCirurgia status) {
        List<ProcedimentoCirurgico> lista;
        if (cirurgiaoId == null) {
            lista = procedimentoRepository.findAll();
        } else {
            Profissional profissional = profissionalRepository.findById(cirurgiaoId)
                    .orElseThrow(() -> new RegraDeNegocioException("Cirurgião não encontrado."));
            if (!(profissional instanceof Cirurgiao)) throw new RegraDeNegocioException("O profissional informado não é um cirurgião.");
            lista = procedimentoRepository.findByProfissional_Id(cirurgiaoId);
        }
        if (status != null) {
            lista = lista.stream().filter(p -> p.getStatus() == status).toList();
        }
        return lista;
    }

    @GetMapping("/cirurgiao/{cirurgiaoId}")
    public List<ProcedimentoCirurgico> listarPorCirurgiao(@PathVariable Long cirurgiaoId) {
        return listar(cirurgiaoId, null);
    }

    @GetMapping("/{id}")
    public ProcedimentoCirurgico buscarPorId(@PathVariable Long id) {
        return buscar(id);
    }

    /**
     * Agenda um procedimento. Regras verificadas:
     * cirurgião habilitado para o tipo de cirurgia (ProfissionalIncompativelException),
     * cirurgião, paciente e sala cirúrgica livres no período (AtendimentoIndisponivelException).
     */
    @PostMapping
    public ResponseEntity<ProcedimentoCirurgico> cadastrar(@Valid @RequestBody ProcedimentoCirurgico procedimento) {
        associar(procedimento, procedimento);
        procedimento.validar();
        agendaService.verificarDisponibilidade(procedimento);
        return ResponseEntity.status(HttpStatus.CREATED).body(procedimentoRepository.save(procedimento));
    }

    /** Reagenda/edita um procedimento que ainda não começou. */
    @PutMapping("/{id}")
    public ResponseEntity<ProcedimentoCirurgico> atualizar(@PathVariable Long id,
                                                           @Valid @RequestBody ProcedimentoCirurgico dados) {
        ProcedimentoCirurgico procedimento = buscar(id);
        if (procedimento.getStatus() != StatusCirurgia.AGENDADO) {
            throw new RegraDeNegocioException("Só é possível editar procedimentos agendados (situação atual: "
                    + procedimento.getStatus() + ").");
        }
        associar(procedimento, dados);
        procedimento.setDataHora(dados.getDataHora());
        procedimento.setDuracaoMinutos(dados.getDuracaoMinutos());
        procedimento.setDescricao(dados.getDescricao());
        procedimento.setTipoCirurgia(dados.getTipoCirurgia());
        procedimento.setSalaCirurgica(dados.getSalaCirurgica());
        procedimento.setObservacoesPreOperatorias(dados.getObservacoesPreOperatorias());
        procedimento.validar();
        agendaService.verificarDisponibilidade(procedimento);
        return ResponseEntity.ok(procedimentoRepository.save(procedimento));
    }

    // ---------- Situação do procedimento ----------

    @PatchMapping("/{id}/iniciar")
    public ResponseEntity<ProcedimentoCirurgico> iniciar(@PathVariable Long id) {
        return executar(id, ProcedimentoCirurgico::iniciar);
    }

    @PatchMapping("/{id}/concluir")
    public ResponseEntity<ProcedimentoCirurgico> concluir(@PathVariable Long id) {
        return executar(id, ProcedimentoCirurgico::concluir);
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<ProcedimentoCirurgico> cancelar(@PathVariable Long id) {
        return executar(id, ProcedimentoCirurgico::cancelar);
    }

    /** Body: {"observacoes": "..."} — observações pós-operatórias (só após o início). */
    @PatchMapping("/{id}/observacoes")
    public ResponseEntity<ProcedimentoCirurgico> registrarObservacoes(@PathVariable Long id,
                                                                      @RequestBody ObservacoesRequest dados) {
        if (dados == null || dados.observacoes() == null || dados.observacoes().isBlank()) {
            throw new RegraDeNegocioException("As observações não podem ser vazias.");
        }
        return executar(id, p -> p.registrarObservacoes(dados.observacoes()));
    }

    private ResponseEntity<ProcedimentoCirurgico> executar(Long id, Consumer<ProcedimentoCirurgico> acao) {
        ProcedimentoCirurgico procedimento = buscar(id);
        acao.accept(procedimento);
        return ResponseEntity.ok(procedimentoRepository.save(procedimento));
    }

    private void associar(ProcedimentoCirurgico destino, ProcedimentoCirurgico dados) {
        if (dados.getPacienteId() == null || dados.getProfissionalId() == null) {
            throw new RegraDeNegocioException("Informe pacienteId e profissionalId.");
        }
        Paciente paciente = pacienteRepository.findById(dados.getPacienteId())
                .orElseThrow(() -> new RegraDeNegocioException("Paciente não encontrado."));
        Profissional profissional = profissionalRepository.findById(dados.getProfissionalId())
                .orElseThrow(() -> new RegraDeNegocioException("Profissional não encontrado."));
        destino.setPaciente(paciente);
        destino.setProfissional(profissional);
    }

    private ProcedimentoCirurgico buscar(Long id) {
        return procedimentoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Procedimento cirúrgico não encontrado."));
    }

    public record ObservacoesRequest(String observacoes) {}
}
