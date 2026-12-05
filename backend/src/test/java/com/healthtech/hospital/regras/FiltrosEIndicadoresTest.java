package com.healthtech.hospital.regras;

import com.healthtech.hospital.funcional.*;
import com.healthtech.hospital.model.*;
import com.healthtech.hospital.model.enums.PrioridadeEmergencia;
import com.healthtech.hospital.model.enums.TipoQuarto;
import com.healthtech.hospital.service.IndicadorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FiltrosEIndicadoresTest {
    private static final LocalDateTime BASE = LocalDateTime.of(2030, 5, 10, 8, 0);

    private Paciente ana;
    private Paciente carlos;
    private MedicoClinicoGeral drPaulo;
    private MedicoEspecialista draHelena;
    private ConsultaRotina rotinaAna;
    private ConsultaEspecializada cardioCarlos;
    private ConsultaRotina concluidaCarlos;
    private AtendimentoEmergencia baixa;
    private AtendimentoEmergencia critica;
    private AtendimentoEmergencia altaAntiga;
    private AtendimentoEmergencia altaRecente;
    private List<Atendimento> todos;

    @BeforeEach
    void preparar() {
        ana = comId(new Paciente(), 1L);
        ana.setNome("Ana");
        carlos = comId(new Paciente(), 2L);
        carlos.setNome("Carlos");
        drPaulo = comId(new MedicoClinicoGeral(), 10L);
        drPaulo.setNome("Dr. Paulo");
        draHelena = comId(new MedicoEspecialista(), 11L);
        draHelena.setNome("Dra. Helena");
        draHelena.setEspecialidade("Cardiologia");

        rotinaAna = rotina(ana, drPaulo, BASE);
        cardioCarlos = new ConsultaEspecializada();
        cardioCarlos.setPaciente(carlos);
        cardioCarlos.setProfissional(draHelena);
        cardioCarlos.setDataHora(BASE.plusDays(1));
        cardioCarlos.setEspecialidade("Cardiologia");

        concluidaCarlos = rotina(carlos, drPaulo, BASE.minusDays(20));
        concluidaCarlos.confirmar();
        concluidaCarlos.iniciar();
        concluidaCarlos.concluir();

        baixa = emergencia(ana, PrioridadeEmergencia.BAIXA, BASE.plusMinutes(1));
        critica = emergencia(carlos, PrioridadeEmergencia.CRITICA, BASE.plusMinutes(30));
        altaAntiga = emergencia(ana, PrioridadeEmergencia.ALTA, BASE.plusMinutes(5));
        altaRecente = emergencia(carlos, PrioridadeEmergencia.ALTA, BASE.plusMinutes(20));

        todos = List.of(rotinaAna, cardioCarlos, concluidaCarlos, baixa, critica, altaAntiga, altaRecente);
    }

    @Test
    @DisplayName("Critérios podem ser combinados com e / ou / negar")
    void combinacaoDeCriterios() {
        Criterio<Integer> par = n -> n % 2 == 0;
        Criterio<Integer> maiorQueDez = n -> n > 10;

        assertTrue(par.e(maiorQueDez).atende(12));
        assertFalse(par.e(maiorQueDez).atende(8));
        assertTrue(par.ou(maiorQueDez).atende(11));
        assertTrue(par.negar().atende(7));
        assertTrue(Criterio.<Integer>todos().atende(-1));
        assertTrue(Criterio.se(false, par).atende(3));
        assertFalse(Criterio.se(true, par).atende(3));
    }

    @Test
    @DisplayName("Consultar atendimentos de determinado paciente")
    void atendimentosDoPaciente() {
        List<Atendimento> daAna = ProcessadorDeDados.filtrar(todos, CriteriosAtendimento.doPaciente(1L));
        assertEquals(3, daAna.size());
        assertTrue(daAna.stream().allMatch(a -> a.getPaciente() == ana));
    }

    @Test
    @DisplayName("Filtrar consultas por profissional responsável")
    void consultasPorProfissional() {
        Criterio<Atendimento> criterio = CriteriosAtendimento.consultas()
                .e(CriteriosAtendimento.doProfissional(10L));
        List<Atendimento> consultas = ProcessadorDeDados.filtrar(todos, criterio);
        assertEquals(List.of(rotinaAna, concluidaCarlos), consultas);
    }

    @Test
    @DisplayName("Filtrar atendimentos por situação")
    void atendimentosPorSituacao() {
        assertEquals(List.of(concluidaCarlos),
                ProcessadorDeDados.filtrar(todos, CriteriosAtendimento.comSituacao("CONCLUIDA")));
        assertEquals(4,
                ProcessadorDeDados.contar(todos, CriteriosAtendimento.comSituacao("aguardando")));
    }

    @Test
    @DisplayName("Mesma operação de busca aceita qualquer combinação de critérios (paciente + situação + período)")
    void buscaCombinada() {
        Criterio<Atendimento> criterio = CriteriosAtendimento.doPaciente(2L)
                .e(CriteriosAtendimento.comSituacao("AGENDADA"))
                .e(CriteriosAtendimento.entreDias(BASE.toLocalDate(), BASE.toLocalDate().plusDays(1)));
        assertEquals(List.of(cardioCarlos), ProcessadorDeDados.filtrar(todos, criterio));
    }

    @Test
    @DisplayName("Emergências ordenadas pela prioridade; no empate, quem chegou antes")
    void filaDeEmergencia() {
        List<AtendimentoEmergencia> emergencias = List.of(baixa, altaRecente, critica, altaAntiga);
        List<AtendimentoEmergencia> fila = ProcessadorDeDados.filtrarEOrdenar(
                emergencias, Criterio.todos(), Ordenacoes.porPrioridade());
        assertEquals(List.of(critica, altaAntiga, altaRecente, baixa), fila);
    }

    @Test
    @DisplayName("A ordenação é escolhida pelo nome e trocada sem novos métodos")
    void ordenacaoPorNome() {
        List<Atendimento> porData = ProcessadorDeDados.filtrarEOrdenar(todos, Criterio.todos(),
                Ordenacoes.porNome("data").orElseThrow());
        assertEquals(concluidaCarlos, porData.get(0));

        List<Atendimento> porPrioridade = ProcessadorDeDados.filtrarEOrdenar(todos, Criterio.todos(),
                Ordenacoes.porNome("prioridade").orElseThrow());
        assertEquals(critica, porPrioridade.get(0));

        assertTrue(Ordenacoes.porNome("inexistente").isEmpty());
    }

    @Test
    @DisplayName("Quantidade de consultas realizadas em determinado período")
    void consultasRealizadasNoPeriodo() {
        Criterio<Atendimento> periodo = CriteriosAtendimento.entreDias(
                BASE.toLocalDate().minusDays(30), BASE.toLocalDate());
        assertEquals(1, IndicadorService.consultasRealizadas(ProcessadorDeDados.filtrar(todos, periodo)));

        Criterio<Atendimento> outroPeriodo = CriteriosAtendimento.entreDias(
                BASE.toLocalDate(), BASE.toLocalDate().plusDays(5));
        assertEquals(0, IndicadorService.consultasRealizadas(ProcessadorDeDados.filtrar(todos, outroPeriodo)));
    }

    @Test
    @DisplayName("Quantidade de atendimentos por modalidade")
    void atendimentosPorModalidade() {
        Map<String, Long> porModalidade = ProcessadorDeDados.contarPor(todos, IndicadorService.POR_MODALIDADE);
        assertEquals(2L, porModalidade.get("CONSULTA_ROTINA"));
        assertEquals(1L, porModalidade.get("CONSULTA_ESPECIALIZADA"));
        assertEquals(4L, porModalidade.get("EMERGENCIA"));
        assertNull(porModalidade.get("CIRURGIA"));
    }

    @Test
    @DisplayName("Quantidade de atendimentos por profissional")
    void atendimentosPorProfissional() {
        Map<String, Long> porProfissional = ProcessadorDeDados.contarPor(todos, IndicadorService.POR_PROFISSIONAL);
        assertEquals(6L, porProfissional.get("Dr. Paulo"));
        assertEquals(1L, porProfissional.get("Dra. Helena"));
    }

    @Test
    @DisplayName("Quantidade de quartos disponíveis e ocupados")
    void quartosDisponiveisEOcupados() {
        Quarto livre = quarto("101", TipoQuarto.ENFERMARIA, 4, 1);
        Quarto lotado = quarto("201", TipoQuarto.UTI, 1, 1);
        Quarto vazio = quarto("102", TipoQuarto.APARTAMENTO, 2, 0);
        List<Quarto> quartos = List.of(livre, lotado, vazio);

        assertEquals(2, ProcessadorDeDados.contar(quartos, CriteriosQuarto.disponivel()));
        assertEquals(1, ProcessadorDeDados.contar(quartos, CriteriosQuarto.ocupado()));
        assertEquals(List.of(lotado), ProcessadorDeDados.filtrar(quartos, CriteriosQuarto.doTipo(TipoQuarto.UTI)));
    }

    private ConsultaRotina rotina(Paciente paciente, Profissional profissional, LocalDateTime dataHora) {
        ConsultaRotina c = new ConsultaRotina();
        c.setPaciente(paciente);
        c.setProfissional(profissional);
        c.setDataHora(dataHora);
        c.setMotivo("Rotina");
        return c;
    }

    private AtendimentoEmergencia emergencia(Paciente paciente, PrioridadeEmergencia prioridade, LocalDateTime chegada) {
        AtendimentoEmergencia e = new AtendimentoEmergencia();
        e.setPaciente(paciente);
        e.setProfissional(drPaulo);
        e.setPrioridade(prioridade);
        e.setDataHora(chegada);
        return e;
    }

    private Quarto quarto(String numero, TipoQuarto tipo, int capacidade, int ocupacao) {
        Quarto q = new Quarto();
        q.setNumero(numero);
        q.setAndar(1);
        q.setTipo(tipo);
        q.setCapacidadeMaxima(capacidade);
        q.atualizarSituacao(ocupacao);
        return q;
    }

    private static <T> T comId(T entidade, Long id) {
        try {
            for (Class<?> c = entidade.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    Field campo = c.getDeclaredField("id");
                    campo.setAccessible(true);
                    campo.set(entidade, id);
                    return entidade;
                } catch (NoSuchFieldException ignorado) {
                }
            }
            throw new IllegalArgumentException("Campo id não encontrado");
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}