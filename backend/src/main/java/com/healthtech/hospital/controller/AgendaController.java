package com.healthtech.hospital.controller;

import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.service.AgendaService;
import com.healthtech.hospital.service.AgendaService.Disponibilidade;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


@RestController
@RequestMapping("/agenda")
public class AgendaController {

    private final AgendaService agendaService;

    public AgendaController(AgendaService agendaService) {
        this.agendaService = agendaService;
    }

    @GetMapping("/profissionais/{id}")
    public List<Atendimento> doProfissional(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return agendaService.agendaDoProfissional(id, data);
    }

    @GetMapping("/pacientes/{id}")
    public List<Atendimento> doPaciente(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return agendaService.agendaDoPaciente(id, data);
    }

    
    @GetMapping("/disponibilidade")
    public Disponibilidade disponibilidade(
            @RequestParam Long profissionalId,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataHora,
            @RequestParam(required = false) Integer duracaoMinutos,
            @RequestParam(required = false) Long ignorarId) {
        return agendaService.consultar(profissionalId, pacienteId, dataHora, duracaoMinutos, ignorarId);
    }
}
