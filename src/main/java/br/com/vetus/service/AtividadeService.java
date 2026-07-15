package br.com.vetus.service;

import br.com.vetus.dao.AtividadeDAO;
import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Usuario;
import br.com.vetus.util.SessionManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

public class AtividadeService {
    private static final Logger logger = LoggerFactory.getLogger(AtividadeService.class);

    private final AtividadeDAO atividadeDAO;
    private final IdosoDAO idosoDAO;
    private final Supplier<LocalDate> hojeSupplier;
    private final AuditoriaService auditoriaService;

    public AtividadeService() {
        this(new AtividadeDAO(), new IdosoDAO(), LocalDate::now, new AuditoriaService());
    }

    public AtividadeService(AtividadeDAO atividadeDAO) {
        this(atividadeDAO, new IdosoDAO(), LocalDate::now, new AuditoriaService());
    }

    public AtividadeService(AtividadeDAO atividadeDAO, Supplier<LocalDate> hojeSupplier) {
        this(atividadeDAO, new IdosoDAO(), hojeSupplier, new AuditoriaService());
    }

    public AtividadeService(AtividadeDAO atividadeDAO, Supplier<LocalDate> hojeSupplier, AuditoriaService auditoriaService) {
        this(atividadeDAO, new IdosoDAO(), hojeSupplier, auditoriaService);
    }

    public AtividadeService(AtividadeDAO atividadeDAO, IdosoDAO idosoDAO, Supplier<LocalDate> hojeSupplier, AuditoriaService auditoriaService) {
        this.atividadeDAO = atividadeDAO;
        this.idosoDAO = idosoDAO;
        this.hojeSupplier = hojeSupplier;
        this.auditoriaService = auditoriaService;
    }

    public void cadastrarCotidianoPadrao(Atividade atividade) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);
        Atividade padrao = prepararAtividadePadrao(atividade, null);
        atividadeDAO.salvar(padrao);
        logger.info("Atividade padrao cadastrada: {}", padrao.getDescricao());
        registrarAuditoria("Cadastrou cotidiano padrao " + padrao.getDescricao()
                + " para " + (padrao.getIdoso() != null ? "idoso " + padrao.getIdoso().getNome() : "multiplos idosos"));
    }

    public void atualizarCotidianoPadrao(Long padraoSelecionadoId, Long idosoContextoId, boolean aplicarTodos, String descricao, LocalTime horario) {
        validarPermissao(PerfilUsuario.RECEPCIONISTA, PerfilUsuario.ADMINISTRADOR);

        Atividade referencia = buscarPadraoSelecionado(padraoSelecionadoId);
        normalizarMetadadosPadrao(referencia);
        validarDescricaoHorarioEdicao(descricao, horario, referencia);

        Atividade destino = aplicarTodos
                ? prepararDestinoGlobal(referencia, descricao, horario)
                : prepararDestinoDoIdoso(referencia, idosoContextoId, descricao, horario);

        boolean novoRegistro = destino.getId() == null;
        if (novoRegistro) {
            atividadeDAO.salvar(destino);
        } else {
            atividadeDAO.atualizar(destino);
        }

        if (aplicarTodos && idosoContextoId != null) {
            removerOverrideDoIdosoSeExistir(destino.getCodigoPadrao(), idosoContextoId, destino.getId());
        }

        sincronizarRotinaDoDiaAposAtualizacao(destino.getCodigoPadrao(), aplicarTodos ? null : idosoContextoId);

        logger.info("Cotidiano padrao atualizado no slot {}", destino.getCodigoPadrao());
        registrarAuditoria("Atualizou cotidiano padrao " + destino.getCodigoPadrao()
                + " para " + (aplicarTodos ? "todos os idosos" : "idoso ID " + idosoContextoId));
    }

    public List<Atividade> listarTodas() {
        return atividadeDAO.listarTodos();
    }

    public List<Atividade> listarPadroes() {
        return normalizarPadroes(atividadeDAO.listarPadroes());
    }

    public List<Atividade> listarPadroesPorIdoso(Long idosoId) {
        if (idosoId == null) {
            return List.of();
        }
        return consolidarPadroesPorIdoso(idosoId, atividadeDAO.listarPadroesPorIdoso(idosoId));
    }

    public List<Atividade> listarHistorico() {
        return atividadeDAO.listarHistorico();
    }

    public List<Atividade> listarHistoricoPorIdoso(Long idosoId) {
        if (idosoId == null) {
            return List.of();
        }
        return atividadeDAO.listarHistoricoPorIdoso(idosoId);
    }

    public List<Atividade> listarPorData(LocalDate data) {
        LocalDate dataReferencia = data != null ? data : hojeSupplier.get();
        if (hojeSupplier.get().equals(dataReferencia)) {
            garantirCotidianoDiario(dataReferencia);
        }
        return atividadeDAO.listarPorData(dataReferencia);
    }

    public List<Atividade> listarPorDataEIdoso(LocalDate data, Long idosoId) {
        if (idosoId == null) {
            return List.of();
        }
        LocalDate dataReferencia = data != null ? data : hojeSupplier.get();
        if (hojeSupplier.get().equals(dataReferencia)) {
            garantirCotidianoDiarioParaIdoso(dataReferencia, idosoId);
        }
        normalizarAtividadesDiariasDoIdoso(dataReferencia, idosoId);
        return atividadeDAO.listarPorDataEIdoso(dataReferencia, idosoId);
    }

    public void gerarCotidianoDiario(Long idosoId, List<Atividade> atividadesPadrao) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        sincronizarCotidianoDiario(hojeSupplier.get(), idosoId, atividadesPadrao);
        logger.info("Cotidiano diario garantido para idoso ID {}", idosoId);
        registrarAuditoria("Gerou cotidiano diario para idoso ID " + idosoId);
    }

    public void sincronizarCotidianoInicial(Long idosoId) {
        if (idosoId == null) {
            return;
        }
        sincronizarCotidianoDiario(hojeSupplier.get(), idosoId, null);
        logger.info("Cotidiano inicial sincronizado para idoso ID {}", idosoId);
    }

    public void marcarAtividadeRealizada(Long atividadeId) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        Atividade atividade = buscarAtividadeAtual(atividadeId);
        atividade.setResponsavel(usuarioLogadoObrigatorio());
        atividade.setRealizada(true);
        atividadeDAO.atualizar(atividade);
        logger.info("Atividade {} marcada como realizada", atividadeId);
        registrarAuditoria("Marcou atividade como realizada: " + atividade.getDescricao());
    }

    public void marcarAtividadePendente(Long atividadeId) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        Atividade atividade = buscarAtividadeAtual(atividadeId);
        atividade.setRealizada(false);
        atividade.setResponsavel(null);
        atividadeDAO.atualizar(atividade);
        logger.info("Atividade {} marcada como pendente", atividadeId);
        registrarAuditoria("Marcou atividade como pendente: " + atividade.getDescricao());
    }

    public void ajustarAtividadeSomenteNoDiaAtual(Atividade atividade) {
        validarPermissao(PerfilUsuario.ENFERMEIRO);
        Atividade persistida = buscarAtividadeAtual(atividade != null ? atividade.getId() : null);
        validarDadosAtividade(atividade);

        persistida.setDescricao(atividade.getDescricao().trim());
        persistida.setHorario(atividade.getHorario());
        atividadeDAO.atualizar(persistida);
        logger.info("Atividade ajustada no dia atual: {}", persistida.getDescricao());
        registrarAuditoria("Ajustou atividade do dia atual: " + persistida.getDescricao());
    }

    private void garantirCotidianoDiario(LocalDate data) {
        for (Idoso idoso : idosoDAO.listarTodos()) {
            if (idoso != null && idoso.getId() != null) {
                sincronizarCotidianoDiario(data, idoso.getId(), null);
            }
        }
    }

    private void garantirCotidianoDiarioParaIdoso(LocalDate data, Long idosoId) {
        sincronizarCotidianoDiario(data, idosoId, null);
    }

    private void sincronizarCotidianoDiario(LocalDate data, Long idosoId, List<Atividade> atividadesPadrao) {
        if (data == null || idosoId == null) {
            return;
        }

        List<Atividade> padroesEfetivos = atividadesPadrao != null
                ? consolidarPadroesPorIdoso(idosoId, atividadesPadrao)
                : consolidarPadroesPorIdoso(idosoId, atividadeDAO.listarPadroesPorIdoso(idosoId));
        if (padroesEfetivos.isEmpty()) {
            return;
        }

        Idoso idosoDestino = padroesEfetivos.stream()
                .map(Atividade::getIdoso)
                .filter(idoso -> idoso != null && Objects.equals(idoso.getId(), idosoId))
                .findFirst()
                .orElse(buscarIdoso(idosoId));
        if (idosoDestino == null || idosoDestino.getId() == null) {
            return;
        }

        List<Atividade> existentes = atividadeDAO.listarPorDataEIdoso(data, idosoId);
        Map<String, Atividade> existentesPorChave = indexarAtividades(existentes);
        for (Atividade padrao : padroesEfetivos) {
            salvarAtividadeDiariaSeNecessario(data, idosoDestino, padrao, existentesPorChave);
        }
    }

    private void normalizarAtividadesDiariasDoIdoso(LocalDate data, Long idosoId) {
        List<Atividade> atividades = atividadeDAO.listarPorDataEIdoso(data, idosoId);
        if (atividades.isEmpty()) {
            return;
        }

        List<Atividade> padroes = listarPadroesPorIdoso(idosoId);
        for (Atividade atividade : atividades) {
            if (atividade == null || atividade.getId() == null || atividade.getCodigoPadrao() != null) {
                continue;
            }

            Atividade padraoCompativel = encontrarPadraoCompativel(atividade, padroes);
            if (padraoCompativel == null) {
                continue;
            }

            atividade.setCodigoPadrao(padraoCompativel.getCodigoPadrao());
            atividade.setHorarioMinimo(padraoCompativel.getHorarioMinimo());
            atividade.setHorarioMaximo(padraoCompativel.getHorarioMaximo());
            atividadeDAO.atualizar(atividade);
        }
    }

    private void salvarAtividadeDiariaSeNecessario(LocalDate data, Idoso idoso, Atividade padrao, Map<String, Atividade> existentesPorChave) {
        if (idoso == null || idoso.getId() == null || padrao == null) {
            return;
        }

        normalizarMetadadosPadrao(padrao);
        String chave = gerarChaveAtividade(data, idoso.getId(), padrao.getCodigoPadrao(), padrao.getHorario(), padrao.getDescricao());
        String chaveLegada = gerarChaveAtividade(data, idoso.getId(), null, padrao.getHorario(), padrao.getDescricao());
        if (existentesPorChave.containsKey(chave) || existentesPorChave.containsKey(chaveLegada)) {
            return;
        }

        Atividade atividadeDia = new Atividade();
        atividadeDia.setDescricao(padrao.getDescricao());
        atividadeDia.setHorario(padrao.getHorario());
        atividadeDia.setCodigoPadrao(padrao.getCodigoPadrao());
        atividadeDia.setHorarioMinimo(padrao.getHorarioMinimo());
        atividadeDia.setHorarioMaximo(padrao.getHorarioMaximo());
        atividadeDia.setIdoso(idoso);
        atividadeDia.setResponsavel(null);
        atividadeDia.setPadrao(false);
        atividadeDia.setRealizada(false);
        atividadeDia.setDataReferencia(data);
        atividadeDAO.salvar(atividadeDia);
        existentesPorChave.put(chave, atividadeDia);
        existentesPorChave.put(chaveLegada, atividadeDia);
    }

    private Atividade prepararAtividadePadrao(Atividade atividade, Atividade referencia) {
        validarDadosAtividade(atividade);
        Atividade padrao = new Atividade();
        padrao.setDescricao(atividade.getDescricao().trim());
        padrao.setHorario(atividade.getHorario());
        padrao.setIdoso(atividade.getIdoso());
        padrao.setPadrao(true);
        padrao.setRealizada(false);
        padrao.setDataReferencia(null);

        if (referencia != null) {
            padrao.setCodigoPadrao(referencia.getCodigoPadrao());
            padrao.setHorarioMinimo(referencia.getHorarioMinimo());
            padrao.setHorarioMaximo(referencia.getHorarioMaximo());
        } else {
            padrao.setCodigoPadrao(atividade.getCodigoPadrao());
            padrao.setHorarioMinimo(atividade.getHorarioMinimo());
            padrao.setHorarioMaximo(atividade.getHorarioMaximo());
        }

        normalizarMetadadosPadrao(padrao);
        return padrao;
    }

    private void validarDadosAtividade(Atividade atividade) {
        if (atividade == null) {
            throw new IllegalArgumentException("Atividade invalida.");
        }
        if (atividade.getDescricao() == null || atividade.getDescricao().trim().length() < 3) {
            throw new IllegalArgumentException("Informe a descricao da atividade com pelo menos 3 caracteres.");
        }
        if (atividade.getHorario() == null) {
            throw new IllegalArgumentException("Informe o horario da atividade.");
        }
    }

    private void validarDescricaoHorarioEdicao(String descricao, LocalTime horario, Atividade referencia) {
        Atividade atividade = new Atividade();
        atividade.setDescricao(descricao);
        atividade.setHorario(horario);
        validarDadosAtividade(atividade);

        LocalTime inicio = referencia.getHorarioMinimo();
        LocalTime fim = referencia.getHorarioMaximo();
        if (inicio != null && fim != null && (horario.isBefore(inicio) || horario.isAfter(fim))) {
            throw new IllegalArgumentException("O horario deve permanecer entre "
                    + formatarHorario(inicio) + " e " + formatarHorario(fim) + ".");
        }
    }

    private Atividade buscarAtividadeAtual(Long atividadeId) {
        if (atividadeId == null) {
            throw new IllegalArgumentException("Selecione uma atividade.");
        }
        Atividade atividade = atividadeDAO.buscarPorId(atividadeId);
        if (atividade == null) {
            throw new IllegalArgumentException("Atividade nao encontrada.");
        }
        if (atividade.isPadrao()) {
            throw new IllegalArgumentException("A atividade padrao nao pode ser alterada nesta operacao.");
        }
        if (!hojeSupplier.get().equals(atividade.getDataReferencia())) {
            throw new IllegalArgumentException("Somente atividades do dia atual podem ser alteradas.");
        }
        return atividade;
    }

    private Atividade buscarPadraoSelecionado(Long padraoSelecionadoId) {
        if (padraoSelecionadoId == null) {
            throw new IllegalArgumentException("Selecione um cotidiano ja cadastrado.");
        }

        Atividade atividade = atividadeDAO.buscarPorId(padraoSelecionadoId);
        if (atividade == null || !atividade.isPadrao()) {
            throw new IllegalArgumentException("Cotidiano padrao nao encontrado.");
        }
        return atividade;
    }

    private Atividade prepararDestinoGlobal(Atividade referencia, String descricao, LocalTime horario) {
        Atividade global = atividadeDAO.buscarPadraoPorCodigoEIdoso(referencia.getCodigoPadrao(), null);
        Atividade destino = global != null ? global : clonarPadraoParaEscopo(referencia, null);
        destino.setDescricao(descricao.trim());
        destino.setHorario(horario);
        return destino;
    }

    private Atividade prepararDestinoDoIdoso(Atividade referencia, Long idosoContextoId, String descricao, LocalTime horario) {
        Idoso idoso = buscarIdoso(idosoContextoId);
        if (idoso == null || idoso.getId() == null) {
            throw new IllegalArgumentException("Selecione um idoso para ajustar este cotidiano.");
        }

        Atividade especifico = atividadeDAO.buscarPadraoPorCodigoEIdoso(referencia.getCodigoPadrao(), idosoContextoId);
        Atividade destino = especifico != null ? especifico : clonarPadraoParaEscopo(referencia, idoso);
        destino.setDescricao(descricao.trim());
        destino.setHorario(horario);
        return destino;
    }

    private Atividade clonarPadraoParaEscopo(Atividade referencia, Idoso idosoDestino) {
        Atividade clone = new Atividade();
        clone.setDescricao(referencia.getDescricao());
        clone.setHorario(referencia.getHorario());
        clone.setCodigoPadrao(referencia.getCodigoPadrao());
        clone.setHorarioMinimo(referencia.getHorarioMinimo());
        clone.setHorarioMaximo(referencia.getHorarioMaximo());
        clone.setIdoso(idosoDestino);
        clone.setPadrao(true);
        clone.setRealizada(false);
        clone.setDataReferencia(null);
        return clone;
    }

    private void removerOverrideDoIdosoSeExistir(String codigoPadrao, Long idosoContextoId, Long idMantido) {
        Atividade override = atividadeDAO.buscarPadraoPorCodigoEIdoso(codigoPadrao, idosoContextoId);
        if (override != null && override.getId() != null && !Objects.equals(override.getId(), idMantido)) {
            atividadeDAO.excluir(override.getId());
        }
    }

    private void sincronizarRotinaDoDiaAposAtualizacao(String codigoPadrao, Long idosoContextoId) {
        LocalDate hoje = hojeSupplier.get();
        if (idosoContextoId == null) {
            for (Idoso idoso : idosoDAO.listarTodos()) {
                if (idoso != null && idoso.getId() != null) {
                    atualizarAtividadeDoDia(idoso.getId(), codigoPadrao, hoje);
                }
            }
            return;
        }

        atualizarAtividadeDoDia(idosoContextoId, codigoPadrao, hoje);
    }

    private void atualizarAtividadeDoDia(Long idosoId, String codigoPadrao, LocalDate data) {
        List<Atividade> padroes = listarPadroesPorIdoso(idosoId);
        Atividade padrao = padroes.stream()
                .filter(item -> Objects.equals(item.getCodigoPadrao(), codigoPadrao))
                .findFirst()
                .orElse(null);
        if (padrao == null) {
            return;
        }

        Atividade atividadeDia = atividadeDAO.buscarPorDataIdosoECodigo(data, idosoId, codigoPadrao);
        if (atividadeDia == null) {
            sincronizarCotidianoDiario(data, idosoId, padroes);
            atividadeDia = atividadeDAO.buscarPorDataIdosoECodigo(data, idosoId, codigoPadrao);
        }
        if (atividadeDia == null) {
            return;
        }

        atividadeDia.setDescricao(padrao.getDescricao());
        atividadeDia.setHorario(padrao.getHorario());
        atividadeDia.setCodigoPadrao(padrao.getCodigoPadrao());
        atividadeDia.setHorarioMinimo(padrao.getHorarioMinimo());
        atividadeDia.setHorarioMaximo(padrao.getHorarioMaximo());
        atividadeDAO.atualizar(atividadeDia);
    }

    private List<Atividade> consolidarPadroesPorIdoso(Long idosoId, List<Atividade> candidatos) {
        Map<String, Atividade> globais = new LinkedHashMap<>();
        Map<String, Atividade> especificos = new LinkedHashMap<>();

        for (Atividade atividade : normalizarPadroes(candidatos)) {
            String codigo = codigoDoPadrao(atividade);
            if (atividade.getIdoso() != null && Objects.equals(atividade.getIdoso().getId(), idosoId)) {
                especificos.put(codigo, atividade);
            } else if (atividade.getIdoso() == null) {
                globais.putIfAbsent(codigo, atividade);
            }
        }

        List<Atividade> consolidados = new ArrayList<>();
        for (String codigo : globais.keySet()) {
            consolidados.add(especificos.getOrDefault(codigo, globais.get(codigo)));
        }
        for (Map.Entry<String, Atividade> entry : especificos.entrySet()) {
            if (!globais.containsKey(entry.getKey())) {
                consolidados.add(entry.getValue());
            }
        }

        consolidados.sort(Comparator.comparing(Atividade::getHorario, Comparator.nullsLast(LocalTime::compareTo))
                .thenComparing(Atividade::getDescricao, Comparator.nullsLast(String::compareToIgnoreCase)));
        return consolidados;
    }

    private List<Atividade> normalizarPadroes(List<Atividade> padroes) {
        List<Atividade> resultado = new ArrayList<>();
        for (Atividade atividade : padroes) {
            if (atividade == null) {
                continue;
            }
            if (normalizarMetadadosPadrao(atividade) && atividade.getId() != null) {
                atividadeDAO.atualizar(atividade);
            }
            resultado.add(atividade);
        }
        return resultado;
    }

    private boolean normalizarMetadadosPadrao(Atividade atividade) {
        boolean alterado = false;
        if (atividade.getCodigoPadrao() == null || atividade.getCodigoPadrao().isBlank()) {
            atividade.setCodigoPadrao(gerarCodigoPadrao(atividade));
            alterado = true;
        }
        if (atividade.getHorarioMinimo() == null) {
            atividade.setHorarioMinimo(atividade.getHorario().minusMinutes(30));
            alterado = true;
        }
        if (atividade.getHorarioMaximo() == null) {
            atividade.setHorarioMaximo(atividade.getHorario().plusMinutes(30));
            alterado = true;
        }
        return alterado;
    }

    private Atividade encontrarPadraoCompativel(Atividade atividade, List<Atividade> padroes) {
        return padroes.stream()
                .filter(padrao -> Objects.equals(padrao.getHorario(), atividade.getHorario())
                        && Objects.equals(normalizarTexto(padrao.getDescricao()), normalizarTexto(atividade.getDescricao())))
                .findFirst()
                .orElse(null);
    }

    private Map<String, Atividade> indexarAtividades(List<Atividade> atividades) {
        Map<String, Atividade> mapa = new HashMap<>();
        for (Atividade atividade : atividades) {
            if (atividade == null || atividade.getIdoso() == null || atividade.getIdoso().getId() == null) {
                continue;
            }
            mapa.put(gerarChaveAtividade(
                    atividade.getDataReferencia(),
                    atividade.getIdoso().getId(),
                    atividade.getCodigoPadrao(),
                    atividade.getHorario(),
                    atividade.getDescricao()), atividade);
        }
        return mapa;
    }

    private String gerarChaveAtividade(LocalDate data, Long idosoId, String codigoPadrao, LocalTime horario, String descricao) {
        String codigo = codigoPadrao != null && !codigoPadrao.isBlank()
                ? codigoPadrao
                : String.valueOf(horario) + "|" + normalizarTexto(descricao);
        return String.valueOf(data) + "|" + idosoId + "|" + codigo;
    }

    private String gerarCodigoPadrao(Atividade atividade) {
        if (atividade == null) {
            return "padrao-indefinido";
        }
        String horario = atividade.getHorario() != null ? atividade.getHorario().toString().replace(":", "") : "0000";
        String descricao = normalizarTexto(atividade.getDescricao()).replace(" ", "-");
        if (descricao.isBlank()) {
            descricao = "atividade";
        }
        return "slot-" + horario + "-" + descricao;
    }

    private String codigoDoPadrao(Atividade atividade) {
        if (atividade.getCodigoPadrao() == null || atividade.getCodigoPadrao().isBlank()) {
            atividade.setCodigoPadrao(gerarCodigoPadrao(atividade));
        }
        return atividade.getCodigoPadrao();
    }

    private String normalizarTexto(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase();
    }

    private Idoso buscarIdoso(Long idosoId) {
        return idosoId != null ? idosoDAO.buscarPorId(idosoId) : null;
    }

    private void validarPermissao(PerfilUsuario... perfisPermitidos) {
        if (!SessionManager.temPerfil(perfisPermitidos)) {
            throw new IllegalStateException("Voce nao tem permissao para realizar esta operacao de atividade.");
        }
    }

    private Usuario usuarioLogadoObrigatorio() {
        Usuario usuario = SessionManager.getUsuarioLogado();
        if (usuario == null) {
            throw new IllegalStateException("Voce precisa estar autenticado para realizar esta operacao.");
        }
        return usuario;
    }

    private void registrarAuditoria(String acao) {
        try {
            Usuario usuarioLogado = SessionManager.getUsuarioLogado();
            if (usuarioLogado != null) {
                auditoriaService.registrarAcao(usuarioLogado, acao);
            }
        } catch (Exception e) {
            logger.warn("Erro ao registrar auditoria: {}", e.getMessage());
        }
    }

    private String formatarHorario(LocalTime horario) {
        return horario != null ? horario.toString() : "--:--";
    }
}
