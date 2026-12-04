
const API_URL = 'http://localhost:8080';

class ErroApi extends Error {
    constructor(mensagem, status, tipo) {
        super(mensagem);
        this.status = status;
        this.tipo = tipo;
    }
}

async function requisicao(metodo, caminho, corpo) {
    let resposta;

    try {
        resposta = await fetch(API_URL + caminho, {
            method: metodo,
            headers: corpo !== undefined ? { 'Content-Type': 'application/json' } : {},
            body: corpo !== undefined ? JSON.stringify(corpo) : undefined
        });
    } catch (e) {
        throw new ErroApi(
            'Não foi possível conectar à API. Verifique se o back-end está rodando em ' + API_URL + '.',
            0,
            'ConexaoException'
        );
    }

    if (!resposta.ok) {
        let dados = {};

        try {
            dados = await resposta.json();
        } catch (e) {}

        throw new ErroApi(
            dados.mensagem || ('Erro ' + resposta.status + ' ao acessar ' + caminho),
            resposta.status,
            dados.tipo
        );
    }

    if (resposta.status === 204) return null;

    const texto = await resposta.text();
    return texto ? JSON.parse(texto) : null;
}

const api = {
    get: (caminho) => requisicao('GET', caminho),
    post: (caminho, corpo) => requisicao('POST', caminho, corpo),
    put: (caminho, corpo) => requisicao('PUT', caminho, corpo),
    patch: (caminho, corpo) => requisicao('PATCH', caminho, corpo),
    del: (caminho) => requisicao('DELETE', caminho)
};

function query(parametros) {
    const p = new URLSearchParams();

    Object.entries(parametros).forEach(([chave, valor]) => {
        if (valor !== undefined && valor !== null && valor !== '') {
            p.append(chave, valor);
        }
    });

    const texto = p.toString();
    return texto ? '?' + texto : '';
}

function avisar(mensagem, tipo = 'sucesso') {
    let area = document.getElementById('avisos');

    if (!area) {
        area = document.createElement('div');
        area.id = 'avisos';
        area.setAttribute('aria-live', 'polite');
        document.body.appendChild(area);
    }

    const aviso = document.createElement('div');
    aviso.className = 'aviso ' + tipo;
    aviso.textContent = mensagem;
    area.appendChild(aviso);

    setTimeout(() => aviso.remove(), tipo === 'erro' ? 7000 : 3500);
}

function tratarErro(erro) {
    console.error(erro);

    const titulos = {
        AtendimentoIndisponivelException: 'Horário indisponível',
        ProfissionalIncompativelException: 'Profissional incompatível',
        QuartoSemVagasException: 'Quarto sem vagas',
        InternacaoSimultaneaException: 'Paciente já internado'
    };

    const titulo = titulos[erro.tipo];
    avisar(titulo ? titulo + ': ' + erro.message : erro.message, 'erro');
}

function esc(texto) {
    return String(texto ?? '').replace(/[&<>"']/g, c => ({
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;'
    }[c]));
}

function formatarData(iso) {
    if (!iso) return '—';

    const [a, m, d] = String(iso).substring(0, 10).split('-');
    return `${d}/${m}/${a}`;
}

function formatarHora(iso) {
    return iso ? String(iso).substring(11, 16) : '—';
}

function formatarDataHora(iso) {
    return iso ? formatarData(iso) + ' ' + formatarHora(iso) : '—';
}

function juntarDataHora(data, hora) {
    return data && hora ? `${data}T${hora}:00` : null;
}

function hojeISO() {
    const d = new Date();
    d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
    return d.toISOString().substring(0, 10);
}

const NOMES_SITUACAO = {
    AGENDADA: 'Agendada',
    CONFIRMADA: 'Confirmada',
    EM_ATENDIMENTO: 'Em atendimento',
    CONCLUIDA: 'Concluída',
    CANCELADA: 'Cancelada',
    NAO_COMPARECEU: 'Não compareceu',
    AGENDADO: 'Agendado',
    EM_ANDAMENTO: 'Em andamento',
    CONCLUIDO: 'Concluído',
    CANCELADO: 'Cancelado',
    AGUARDANDO: 'Aguardando',
    INICIADO: 'Iniciado',
    DISPONIVEL: 'Disponível',
    OCUPADO: 'Ocupado',
    ATIVA: 'Internado',
    ENCERRADA: 'Alta'
};

const NOMES_MODALIDADE = {
    CONSULTA_ROTINA: 'Consulta de rotina',
    CONSULTA_ESPECIALIZADA: 'Consulta especializada',
    EMERGENCIA: 'Emergência',
    CIRURGIA: 'Cirurgia'
};

const NOMES_TIPO_PROFISSIONAL = {
    CLINICO_GERAL: 'Clínico geral',
    ESPECIALISTA: 'Especialista',
    CIRURGIAO: 'Cirurgião'
};

const NOMES_PRIORIDADE = {
    CRITICA: 'Crítica',
    ALTA: 'Alta',
    MODERADA: 'Moderada',
    BAIXA: 'Baixa'
};

function selo(situacao) {
    const classe = String(situacao || '').toLowerCase().replace(/_/g, '-');
    return `<span class="selo s-${classe}">${esc(NOMES_SITUACAO[situacao] || situacao)}</span>`;
}

function seloPrioridade(prioridade) {
    return `<span class="selo p-${String(prioridade).toLowerCase()}">${esc(NOMES_PRIORIDADE[prioridade] || prioridade)}</span>`;
}

function descreverProfissional(p) {
    if (!p) return '—';

    const extra = p.especialidade || p.areaCirurgica;
    return extra ? `${p.nome} (${extra})` : p.nome;
}

function preencherSelect(select, itens, rotulo, vazio) {
    const atual = select.value;
    select.innerHTML = vazio !== undefined ? `<option value="">${esc(vazio)}</option>` : '';

    itens.forEach(item => {
        const opcao = document.createElement('option');
        opcao.value = item.id;
        opcao.textContent = rotulo(item);
        select.appendChild(opcao);
    });

    if ([...select.options].some(o => o.value === atual)) {
        select.value = atual;
    }
}

function ativarBusca(campo, corpoTabela) {
    campo.addEventListener('input', () => {
        const termo = campo.value.trim().toLowerCase();

        corpoTabela.querySelectorAll('tr').forEach(tr => {
            tr.hidden = !tr.textContent.toLowerCase().includes(termo);
        });
    });
}

function linhaVazia(colunas, texto = 'Nenhum registro encontrado.') {
    return `<tr><td colspan="${colunas}" class="vazio">${esc(texto)}</td></tr>`;
}

const PAGINAS = [
    ['painel.html', 'Painel'],
    ['pacientes.html', 'Pacientes'],
    ['profissionais.html', 'Profissionais'],
    ['consultas.html', 'Consultas'],
    ['emergencias.html', 'Emergências'],
    ['cirurgias.html', 'Cirurgias'],
    ['internacoes.html', 'Internações'],
    ['quartos.html', 'Quartos'],
    ['historico.html', 'Histórico médico']
];

function montarMenu() {
    const menu = document.getElementById('menu');

    if (!menu) return;

    const atual = location.pathname.split('/').pop() || 'painel.html';

    menu.className = 'sidebar';
    menu.innerHTML = `
        <div class="logo">HealthTech</div>
        <nav class="nav">
            ${PAGINAS.map(([href, nome]) =>
                `<a href="${href}" class="${href === atual ? 'active' : ''}">${nome}</a>`
            ).join('')}
            <a href="index.html">Sair</a>
        </nav>`;
}

document.addEventListener('DOMContentLoaded', montarMenu);
