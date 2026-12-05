package com.healthtech.hospital.service;

import com.healthtech.hospital.exception.InternacaoSimultaneaException;
import com.healthtech.hospital.exception.QuartoSemVagasException;
import com.healthtech.hospital.exception.RecursoNaoEncontradoException;
import com.healthtech.hospital.exception.RegraDeNegocioException;
import com.healthtech.hospital.funcional.Criterio;
import com.healthtech.hospital.funcional.CriteriosQuarto;
import com.healthtech.hospital.funcional.ProcessadorDeDados;
import com.healthtech.hospital.model.Internacao;
import com.healthtech.hospital.model.Paciente;
import com.healthtech.hospital.model.Profissional;
import com.healthtech.hospital.model.Quarto;
import com.healthtech.hospital.repository.InternacaoRepository;
import com.healthtech.hospital.repository.PacienteRepository;
import com.healthtech.hospital.repository.ProfissionalRepository;
import com.healthtech.hospital.repository.QuartoRepository;
import com.healthtech.hospital.service.regras.RegrasInternacao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Controle de internações e da ocupação dos quartos.
 * Toda internação, transferência ou alta recalcula a situação do quarto.
 * As internações nunca são apagadas: a lista completa forma o histórico
 * (paciente, quarto, data de entrada e data de saída).
 */
@Service
public class InternacaoService {

    private final InternacaoRepository internacaoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final QuartoRepository quartoRepository;
    private final RegrasInternacao regras = new RegrasInternacao();

    public InternacaoService(InternacaoRepository internacaoRepository, PacienteRepository pacienteRepository,
                             ProfissionalRepository profissionalRepository, QuartoRepository quartoRepository) {
        this.internacaoRepository = internacaoRepository;
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.quartoRepository = quartoRepository;
    }

    /**
     * Lista internações combinando filtros opcionais (interface funcional {@link Criterio}).
     * As mais recentes aparecem primeiro.
     */
    public List<Internacao> listar(Long pacienteId, Long quartoId, Boolean ativas) {
        Criterio<Internacao> criterio = Criterio.<Internacao>todos()
                .e(Criterio.se(pacienteId != null, i -> pacienteId.equals(i.getPaciente().getId())))
                .e(Criterio.se(quartoId != null, i -> quartoId.equals(i.getQuarto().getId())))
                .e(Criterio.se(ativas != null, i -> i.isAtiva() == Boolean.TRUE.equals(ativas)));
        Comparator<Internacao> maisRecentes = Comparator.comparing(Internacao::getDataEntrada,
                Comparator.nullsLast(Comparator.<LocalDate>naturalOrder())).reversed();
        return ProcessadorDeDados.filtrarEOrdenar(internacaoRepository.findAll(), criterio, maisRecentes);
    }

    public Internacao buscar(Long id) {
        return internacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Internação não encontrada."));
    }

    /**
     * @throws InternacaoSimultaneaException se o paciente já estiver internado.
     * @throws QuartoSemVagasException se o quarto não tiver vagas.
     */
    @Transactional
    public Internacao internar(Internacao internacao) {
        associar(internacao, internacao);
        regras.validarInternacao(internacao, internacaoRepository.findByDataEfetivaAltaIsNull());
        Internacao salva = internacaoRepository.save(internacao);
        atualizarQuarto(salva.getQuarto());
        return salva;
    }

    /** Edita uma internação ativa; trocar o quarto equivale a uma transferência. */
    @Transactional
    public Internacao atualizar(Long id, Internacao dados) {
        Internacao internacao = buscar(id);
        if (!internacao.isAtiva()) {
            throw new RegraDeNegocioException("Não é possível editar uma internação que já teve alta.");
        }
        Quarto quartoAnterior = internacao.getQuarto();

        associar(internacao, dados);
        internacao.setDataEntrada(dados.getDataEntrada());
        internacao.setDataPrevistaAlta(dados.getDataPrevistaAlta());
        internacao.setObservacoes(dados.getObservacoes());

        regras.validarInternacao(internacao, internacaoRepository.findByDataEfetivaAltaIsNull());
        Internacao atualizada = internacaoRepository.save(internacao);

        atualizarQuarto(atualizada.getQuarto());
        if (!quartoAnterior.getId().equals(atualizada.getQuarto().getId())) {
            atualizarQuarto(quartoAnterior);
        }
        return atualizada;
    }

    /** Registra a alta e libera o leito, atualizando a disponibilidade do quarto. */
    @Transactional
    public Internacao registrarAlta(Long id, LocalDate data) {
        Internacao internacao = buscar(id);
        internacao.registrarAlta(data == null ? LocalDate.now() : data);
        Internacao atualizada = internacaoRepository.save(internacao);
        atualizarQuarto(atualizada.getQuarto());
        return atualizada;
    }

    /** Quartos com pelo menos uma vaga. */
    public List<Quarto> quartosDisponiveis() {
        return ProcessadorDeDados.filtrar(quartoRepository.findAll(), CriteriosQuarto.disponivel());
    }

    /** Ocupação atual de todos os quartos (leitos ocupados e vagas). */
    public List<OcupacaoQuarto> ocupacaoDosQuartos() {
        List<Internacao> ativas = internacaoRepository.findByDataEfetivaAltaIsNull();
        return ProcessadorDeDados.transformar(quartoRepository.findAll(), quarto -> {
            long ocupacao = regras.calcularOcupacao(quarto, ativas);
            return new OcupacaoQuarto(quarto, ocupacao, quarto.vagasDisponiveis(ocupacao));
        });
    }

    /** Recalcula e grava a situação do quarto a partir das internações ativas. */
    private void atualizarQuarto(Quarto quarto) {
        Quarto bloqueado = quartoRepository.buscarPorIdComBloqueio(quarto.getId())
                .orElseThrow(() -> new RegraDeNegocioException("Quarto não encontrado."));
        regras.atualizarSituacaoDoQuarto(bloqueado, internacaoRepository.findByDataEfetivaAltaIsNull());
        quartoRepository.save(bloqueado);
    }

    /** Busca paciente, profissional e quarto pelos ids enviados em {@code dados} e associa em {@code destino}. */
    private void associar(Internacao destino, Internacao dados) {
        if (dados.getPacienteId() == null || dados.getProfissionalId() == null || dados.getQuartoId() == null) {
            throw new RegraDeNegocioException("Informe pacienteId, profissionalId e quartoId.");
        }
        Paciente paciente = pacienteRepository.findById(dados.getPacienteId())
                .orElseThrow(() -> new RegraDeNegocioException("Paciente não encontrado."));
        Profissional profissional = profissionalRepository.findById(dados.getProfissionalId())
                .orElseThrow(() -> new RegraDeNegocioException("Profissional não encontrado."));
        Quarto quarto = quartoRepository.buscarPorIdComBloqueio(dados.getQuartoId())
                .orElseThrow(() -> new RegraDeNegocioException("Quarto não encontrado."));
        destino.setPaciente(paciente);
        destino.setProfissional(profissional);
        destino.setQuarto(quarto);
    }

    /** Quarto com a sua ocupação atual. */
    public record OcupacaoQuarto(Quarto quarto, long ocupacao, long vagas) {}
}
