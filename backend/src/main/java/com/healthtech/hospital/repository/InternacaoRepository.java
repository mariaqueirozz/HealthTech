package com.healthtech.hospital.repository;

import com.healthtech.hospital.model.Internacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InternacaoRepository extends JpaRepository<Internacao, Long> {
    long countByQuarto_IdAndDataEfetivaAltaIsNull(Long quartoId);
    boolean existsByPaciente_IdAndDataEfetivaAltaIsNull(Long pacienteId);
    boolean existsByPaciente_IdAndDataEfetivaAltaIsNullAndIdNot(Long pacienteId, Long id);

    /** Internações ainda sem alta. */
    List<Internacao> findByDataEfetivaAltaIsNull();

    /** Histórico de internações de um quarto. */
    List<Internacao> findByQuarto_IdOrderByDataEntradaDesc(Long quartoId);

    /** Histórico de internações de um paciente. */
    List<Internacao> findByPaciente_IdOrderByDataEntradaDesc(Long pacienteId);
}
