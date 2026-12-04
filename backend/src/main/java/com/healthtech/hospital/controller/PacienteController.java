
package com.healthtech.hospital.controller;

import com.healthtech.hospital.model.Paciente;
import com.healthtech.hospital.repository.PacienteRepository;
import com.healthtech.hospital.service.HistoricoService;
import com.healthtech.hospital.service.HistoricoService.HistoricoPaciente;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/pacientes")
public class PacienteController {

    private final PacienteRepository pacienteRepository;
    private final HistoricoService historicoService;

    public PacienteController(
            PacienteRepository pacienteRepository,
            HistoricoService historicoService) {
        this.pacienteRepository = pacienteRepository;
        this.historicoService = historicoService;
    }

    @GetMapping
    public List<Paciente> listar(@RequestParam(required = false) String nome) {
        if (nome == null || nome.isBlank()) {
            return pacienteRepository.findAll();
        }

        String termo = nome.trim().toLowerCase();

        return pacienteRepository.findAll().stream()
                .filter(p -> p.getNome().toLowerCase().contains(termo)
                        || p.getCpf().contains(termo))
                .toList();
    }

    @GetMapping("/{id}/historico")
    public HistoricoPaciente historico(@PathVariable Long id) {
        return historicoService.buscar(id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Paciente> buscarPorId(@PathVariable Long id) {
        Optional<Paciente> paciente = pacienteRepository.findById(id);

        return paciente
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Paciente> cadastrar(@Valid @RequestBody Paciente paciente) {
        Paciente pacienteSalvo = pacienteRepository.save(paciente);

        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteSalvo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Paciente> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody Paciente dadosPaciente) {

        Optional<Paciente> pacienteEncontrado = pacienteRepository.findById(id);

        if (pacienteEncontrado.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Paciente paciente = pacienteEncontrado.get();
        paciente.setNome(dadosPaciente.getNome());
        paciente.setCpf(dadosPaciente.getCpf());
        paciente.setDataNascimento(dadosPaciente.getDataNascimento());
        paciente.setTelefone(dadosPaciente.getTelefone());
        paciente.setEndereco(dadosPaciente.getEndereco());
        paciente.setEmail(dadosPaciente.getEmail());

        Paciente pacienteAtualizado = pacienteRepository.save(paciente);

        return ResponseEntity.ok(pacienteAtualizado);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        if (!pacienteRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        pacienteRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
