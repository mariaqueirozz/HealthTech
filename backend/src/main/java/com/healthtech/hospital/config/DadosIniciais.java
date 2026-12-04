package com.healthtech.hospital.config;

import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.model.enums.TipoQuarto;
import com.healthtech.hospital.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Component
public class DadosIniciais implements CommandLineRunner {

    private final PacienteRepository pacienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final QuartoRepository quartoRepository;
    private final AtendimentoRepository atendimentoRepository;
    private final InternacaoRepository internacaoRepository;
    private final boolean habilitado;

    public DadosIniciais(PacienteRepository pacienteRepository, ProfissionalRepository profissionalRepository,
                         QuartoRepository quartoRepository, AtendimentoRepository atendimentoRepository,
                         InternacaoRepository internacaoRepository,
                         @Value("${healthtech.dados-iniciais:true}") boolean habilitado) {
        this.pacienteRepository = pacienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.quartoRepository = quartoRepository;
        this.atendimentoRepository = atendimentoRepository;
        this.internacaoRepository = internacaoRepository;
        this.habilitado = habilitado;
    }

    @Override
    public void run(String... args) {
        if (!habilitado || pacienteRepository.count() > 0) {
            return;
        }

        Paciente ana = paciente("Ana Souza", "11122233344", LocalDate.of(1990, 3, 12), "(31) 99876-1001", "Rua das Flores, 120 - Belo Horizonte", "ana.souza@email.com");
        Paciente carlos = paciente("Carlos Lima", "22233344455", LocalDate.of(1978, 7, 25), "(31) 99876-1002", "Av. Amazonas, 900 - Belo Horizonte", "carlos.lima@email.com");
        Paciente beatriz = paciente("Beatriz Rocha", "33344455566", LocalDate.of(2001, 11, 3), "(31) 99876-1003", "Rua Bahia, 45 - Betim", "beatriz.rocha@email.com");
        Paciente joao = paciente("João Pereira", "44455566677", LocalDate.of(1965, 1, 30), "(31) 99876-1004", "Rua Goiás, 300 - Contagem", "joao.pereira@email.com");
        Paciente mariana = paciente("Mariana Alves", "55566677788", LocalDate.of(1995, 5, 18), "(31) 99876-1005", "Rua Ceará, 77 - Belo Horizonte", "mariana.alves@email.com");

        MedicoClinicoGeral paulo = new MedicoClinicoGeral();
        dadosProfissional(paulo, "Dr. Paulo Mendes", "CRM-MG 10001", "(31) 3333-0001", "paulo.mendes@hospitalvida.com");
        paulo = profissionalRepository.save(paulo);

        MedicoEspecialista helena = new MedicoEspecialista();
        dadosProfissional(helena, "Dra. Helena Costa", "CRM-MG 10002", "(31) 3333-0002", "helena.costa@hospitalvida.com");
        helena.setEspecialidade("Cardiologia");
        helena = profissionalRepository.save(helena);

        MedicoEspecialista ricardo = new MedicoEspecialista();
        dadosProfissional(ricardo, "Dr. Ricardo Nunes", "CRM-MG 10003", "(31) 3333-0003", "ricardo.nunes@hospitalvida.com");
        ricardo.setEspecialidade("Neurologia");
        profissionalRepository.save(ricardo);

        Cirurgiao fernanda = new Cirurgiao();
        dadosProfissional(fernanda, "Dra. Fernanda Dias", "CRM-MG 10004", "(31) 3333-0004", "fernanda.dias@hospitalvida.com");
        fernanda.setAreaCirurgica("Ortopedia");
        fernanda = profissionalRepository.save(fernanda);

        Cirurgiao marcos = new Cirurgiao();
        dadosProfissional(marcos, "Dr. Marcos Lopes", "CRM-MG 10005", "(31) 3333-0005", "marcos.lopes@hospitalvida.com");
        marcos.setAreaCirurgica("Geral");
        profissionalRepository.save(marcos);

        Quarto q101 = quarto("101", 1, TipoQuarto.ENFERMARIA, 4);
        quarto("102", 1, TipoQuarto.APARTAMENTO, 2);
        Quarto q201 = quarto("201", 2, TipoQuarto.UTI, 1);
        quarto("202", 2, TipoQuarto.APARTAMENTO, 2);

        LocalDate amanha = LocalDate.now().plusDays(1);

        ConsultaRotina rotina = new ConsultaRotina();
        rotina.setPaciente(ana);
        rotina.setProfissional(paulo);
        rotina.setDataHora(amanha.atTime(9, 0));
        rotina.setMotivo("Check-up anual");
        rotina.validar();
        atendimentoRepository.save(rotina);

        ConsultaEspecializada cardio = new ConsultaEspecializada();
        cardio.setPaciente(carlos);
        cardio.setProfissional(helena);
        cardio.setDataHora(amanha.atTime(10, 30));
        cardio.setEspecialidade("Cardiologia");
        cardio.validar();
        atendimentoRepository.save(cardio);

        ConsultaRotina realizada = new ConsultaRotina();
        realizada.setPaciente(beatriz);
        realizada.setProfissional(paulo);
        realizada.setDataHora(LocalDate.now().minusDays(5).atTime(14, 0));
        realizada.setMotivo("Dor de cabeça frequente");
        realizada.validar();
        realizada.confirmar();
        realizada.iniciar();
        realizada.concluir();
        realizada.registrarObservacoes("Solicitados exames de sangue. Retorno em 30 dias.");
        atendimentoRepository.save(realizada);

        ProcedimentoCirurgico cirurgia = new ProcedimentoCirurgico();
        cirurgia.setPaciente(joao);
        cirurgia.setProfissional(fernanda);
        cirurgia.setDataHora(LocalDate.now().plusDays(2).atTime(LocalTime.of(8, 0)));
        cirurgia.setDuracaoMinutos(180);
        cirurgia.setDescricao("Artroplastia de joelho direito");
        cirurgia.setTipoCirurgia("Ortopedia");
        cirurgia.setSalaCirurgica("Sala 1");
        cirurgia.setObservacoesPreOperatorias("Jejum de 8 horas.");
        cirurgia.validar();
        atendimentoRepository.save(cirurgia);

        AtendimentoEmergencia urgente = new AtendimentoEmergencia();
        urgente.setPaciente(mariana);
        urgente.setProfissional(paulo);
        urgente.setDataHora(LocalDateTime.now().minusMinutes(40));
        urgente.setPrioridade(PrioridadeEmergencia.MODERADA);
        urgente.validar();
        atendimentoRepository.save(urgente);

        AtendimentoEmergencia critica = new AtendimentoEmergencia();
        critica.setPaciente(carlos);
        critica.setProfissional(helena);
        critica.setDataHora(LocalDateTime.now().minusMinutes(10));
        critica.setPrioridade(PrioridadeEmergencia.CRITICA);
        critica.validar();
        atendimentoRepository.save(critica);

        Internacao ativa = new Internacao();
        ativa.setPaciente(beatriz);
        ativa.setProfissional(paulo);
        ativa.setQuarto(q201);
        ativa.setDataEntrada(LocalDate.now().minusDays(3));
        ativa.setDataPrevistaAlta(LocalDate.now().plusDays(2));
        ativa.setObservacoes("Observação neurológica.");
        ativa.validar();
        internacaoRepository.save(ativa);
        q201.atualizarSituacao(1);
        quartoRepository.save(q201);

        Internacao encerrada = new Internacao();
        encerrada.setPaciente(joao);
        encerrada.setProfissional(paulo);
        encerrada.setQuarto(q101);
        encerrada.setDataEntrada(LocalDate.now().minusDays(30));
        encerrada.setDataPrevistaAlta(LocalDate.now().minusDays(25));
        encerrada.setObservacoes("Pneumonia tratada com antibiótico.");
        encerrada.validar();
        encerrada.registrarAlta(LocalDate.now().minusDays(24));
        internacaoRepository.save(encerrada);
    }

    private Paciente paciente(String nome, String cpf, LocalDate nascimento, String telefone, String endereco, String email) {
        Paciente p = new Paciente();
        p.setNome(nome);
        p.setCpf(cpf);
        p.setDataNascimento(nascimento);
        p.setTelefone(telefone);
        p.setEndereco(endereco);
        p.setEmail(email);
        return pacienteRepository.save(p);
    }

    private void dadosProfissional(Profissional p, String nome, String registro, String telefone, String email) {
        p.setNome(nome);
        p.setRegistroProfissional(registro);
        p.setTelefone(telefone);
        p.setEmail(email);
    }

    private Quarto quarto(String numero, int andar, TipoQuarto tipo, int capacidade) {
        Quarto q = new Quarto();
        q.setNumero(numero);
        q.setAndar(andar);
        q.setTipo(tipo);
        q.setCapacidadeMaxima(capacidade);
        q.validar();
        return quartoRepository.save(q);
    }
}