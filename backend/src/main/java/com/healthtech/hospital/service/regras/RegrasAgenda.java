package com.healthtech.hospital.service.regras;

import com.healthtech.hospital.exception.AtendimentoIndisponivelException;
import com.healthtech.hospital.model.Atendimento;
import com.healthtech.hospital.model.ProcedimentoCirurgico;

import java.time.format.DateTimeFormatter;
import java.util.Collection;

/**
 * Regras de disponibilidade da agenda. Não depende de banco de dados:
 * recebe o atendimento novo e os atendimentos já existentes e decide se há conflito.
 *
 * <ul>
 *   <li>Um profissional não pode ter dois atendimentos no mesmo horário.</li>
 *   <li>Um paciente não pode ter dois atendimentos simultâneos.</li>
 *   <li>Uma sala cirúrgica não pode ser reservada para dois procedimentos no mesmo período.</li>
 * </ul>
 *
 * Dois atendimentos conflitam quando os períodos [início, término) se sobrepõem;
 * atendimentos cancelados, concluídos ou com não comparecimento não ocupam a agenda.
 */
public class RegrasAgenda {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * @throws AtendimentoIndisponivelException se o novo atendimento conflitar com algum existente.
     */
    public void verificarDisponibilidade(Atendimento novo, Collection<? extends Atendimento> existentes) {
        // Emergências não são agendadas: entram na fila por prioridade e não podem ser recusadas.
        if (novo == null || !novo.isAgendavel() || !novo.isOcupaAgenda() || novo.getDataHora() == null) {
            return;
        }
        for (Atendimento existente : existentes) {
            if (!emConflito(novo, existente)) continue;

            if (novo.getProfissional() != null && novo.getProfissional().mesmoProfissional(existente.getProfissional())) {
                throw new AtendimentoIndisponivelException("O profissional " + novo.getProfissional().getNome()
                        + " já possui um atendimento agendado entre " + periodo(existente) + ".");
            }
            if (novo.getPaciente() != null && novo.getPaciente().mesmoPaciente(existente.getPaciente())) {
                throw new AtendimentoIndisponivelException("O paciente " + novo.getPaciente().getNome()
                        + " já possui um atendimento simultâneo entre " + periodo(existente) + ".");
            }
            if (novo instanceof ProcedimentoCirurgico cirurgia
                    && existente instanceof ProcedimentoCirurgico outra
                    && cirurgia.mesmaSala(outra)) {
                throw new AtendimentoIndisponivelException("A sala cirúrgica " + cirurgia.getSalaCirurgica()
                        + " já está reservada entre " + periodo(existente) + ".");
            }
        }
    }

    /** Retorna true se o horário estiver livre (versão que não lança exceção). */
    public boolean estaDisponivel(Atendimento novo, Collection<? extends Atendimento> existentes) {
        try {
            verificarDisponibilidade(novo, existentes);
            return true;
        } catch (AtendimentoIndisponivelException e) {
            return false;
        }
    }

    /** Há sobreposição de horário com um atendimento que ainda ocupa a agenda (e que não é o próprio). */
    private boolean emConflito(Atendimento novo, Atendimento existente) {
        return existente != null
                && !existente.mesmoAtendimento(novo)
                && existente.isOcupaAgenda()
                && novo.sobrepoe(existente);
    }

    private String periodo(Atendimento a) {
        return a.getDataHora().format(FORMATO) + " e " + a.getHorarioTermino().format(FORMATO);
    }
}
