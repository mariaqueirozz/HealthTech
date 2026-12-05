package com.healthtech.hospital.funcional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.AtendimentoEmergencia;

public final class Ordenacoes {
    private Ordenacoes() {}

    public static Comparator<Atendimento> porDataHora() {
        return Comparator.comparing(Atendimento::getDataHora,
                Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()));
    }

    public static Comparator<Atendimento> porNomePaciente() {
        return Comparator.comparing(a -> a.getPaciente() == null ? "" : a.getPaciente().getNome(),
                String.CASE_INSENSITIVE_ORDER);
    }

    public static Comparator<Atendimento> porNomeProfissional() {
        return Comparator.comparing(a -> a.getProfissional() == null ? "" : a.getProfissional().getNome(),
                String.CASE_INSENSITIVE_ORDER);
    }

    public static Comparator<AtendimentoEmergencia> porPrioridade() {
        return Comparator.<AtendimentoEmergencia>comparingInt(e -> e.getPrioridade() == null ? 0 : e.getPrioridade().getNivel())
                .reversed()
                .thenComparing(AtendimentoEmergencia::getDataHora,
                        Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()));
    }

    public static Comparator<Atendimento> porPrioridadeDeAtendimento() {
        Comparator<AtendimentoEmergencia> fila = porPrioridade();
        return (a, b) -> {
            if (a instanceof AtendimentoEmergencia ea && b instanceof AtendimentoEmergencia eb) {
                return fila.compare(ea, eb);
            }
            if (a instanceof AtendimentoEmergencia) return -1;
            if (b instanceof AtendimentoEmergencia) return 1;
            return porDataHora().compare(a, b);
        };
    }

    private static final Map<String, Comparator<Atendimento>> POR_NOME = Map.of(
            "data", porDataHora(),
            "data_desc", porDataHora().reversed(),
            "paciente", porNomePaciente(),
            "profissional", porNomeProfissional(),
            "prioridade", porPrioridadeDeAtendimento()
    );

    public static Optional<Comparator<Atendimento>> porNome(String nome) {
        return nome == null ? Optional.empty() : Optional.ofNullable(POR_NOME.get(nome.trim().toLowerCase()));
    }
}