package com.healthtech.hospital.controller;

import java.util.List;
import java.util.function.Consumer;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.healthtech.hospital.exception.RecursoNaoEncontradoException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.model.AtendimentoEmergencia;
import com.healthtech.hospital.model.Paciente;
import com.healthtech.hospital.model.Profissional;
import com.healthtech.hospital.model.enums.StatusEmergencia;
import com.healthtech.hospital.repository.AtendimentoEmergenciaRepository;
import com.healthtech.hospital.repository.PacienteRepository;
import com.healthtech.hospital.repository.ProfissionalRepository;
import com.healthtech.hospital.service.AtendimentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/emergencias")
public class EmergenciaController {
    private final AtendimentoEmergenciaRepository emergenciaRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final AtendimentoService atendimentoService;

    public EmergenciaController(AtendimentoEmergenciaRepository emergenciaRepository,
                                PacienteRepository pacienteRepository,
                                ProfissionalRepository profissionalRepository,
                                AtendimentoService atendimentoService) {
        this.emergenciaRepository = emergenciaRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.atendimentoService = atendimentoService;
    }

    @GetMapping
    public List<AtendimentoEmergencia> listar(@RequestParam(required = false) StatusEmergencia status) {
        List<AtendimentoEmergencia> todas = atendimentoService.emergenciasPorPrioridade();
        return status == null ? todas : todas.stream().filter(e -> e.getStatus() == status).toList();
    }

    @GetMapping("/fila")
    public List<AtendimentoEmergencia> fila() {
        return atendimentoService.filaDeEmergencia();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AtendimentoEmergencia> buscarPorId(@PathVariable Long id) {
        return emergenciaRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<AtendimentoEmergencia> cadastrar(@Valid @RequestBody AtendimentoEmergencia emergencia) {
        if (emergencia.getPacienteId() == null || emergencia.getProfissionalId() == null) {
            throw new RegraDeNegocioException("Informe pacienteId e profissionalId.");
        }
        Paciente paciente = pacienteRepository.findById(emergencia.getPacienteId())
                .orElseThrow(() -> new RegraDeNegocioException("Paciente não encontrado."));
        Profissional profissional = profissionalRepository.findById(emergencia.getProfissionalId())
                .orElseThrow(() -> new RegraDeNegocioException("Profissional não encontrado."));
        emergencia.setPaciente(paciente);
        emergencia.setProfissional(profissional);
        emergencia.validar();
        return ResponseEntity.status(HttpStatus.CREATED).body(emergenciaRepository.save(emergencia));
    }

    @PatchMapping("/{id}/iniciar")
    public ResponseEntity<AtendimentoEmergencia> iniciar(@PathVariable Long id) {
        return executar(id, AtendimentoEmergencia::iniciar);
    }

    @PatchMapping("/{id}/concluir")
    public ResponseEntity<AtendimentoEmergencia> concluir(@PathVariable Long id) {
        return executar(id, AtendimentoEmergencia::concluir);
    }

    private ResponseEntity<AtendimentoEmergencia> executar(Long id, Consumer<AtendimentoEmergencia> acao) {
        AtendimentoEmergencia emergencia = emergenciaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendimento de emergência não encontrado."));
        acao.accept(emergencia);
        return ResponseEntity.ok(emergenciaRepository.save(emergencia));
    }
}