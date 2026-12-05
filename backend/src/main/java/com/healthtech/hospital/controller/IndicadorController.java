package com.healthtech.hospital.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.service.IndicadorService;
import com.healthtech.hospital.service.IndicadorService.Indicadores;

@RestController
@RequestMapping("/indicadores")
public class IndicadorController {
    private final IndicadorService indicadorService;

    public IndicadorController(IndicadorService indicadorService) {
        this.indicadorService = indicadorService;
    }

    @GetMapping
    public Indicadores indicadores(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RegraDeNegocioException("A data final não pode ser anterior à data inicial.");
        }
        return indicadorService.calcular(inicio, fim);
    }
}