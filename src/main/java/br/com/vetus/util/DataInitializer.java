package br.com.vetus.util;

import br.com.vetus.dao.AtividadeDAO;
import br.com.vetus.dao.IdosoDAO;
import br.com.vetus.dao.QuartoDAO;
import br.com.vetus.dao.UsuarioDAO;
import br.com.vetus.model.Atividade;
import br.com.vetus.model.Idoso;
import br.com.vetus.model.PerfilUsuario;
import br.com.vetus.model.Quarto;
import br.com.vetus.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DataInitializer {
    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private static final UsuarioDAO usuarioDAO = new UsuarioDAO();
    private static final QuartoDAO quartoDAO = new QuartoDAO();
    private static final IdosoDAO idosoDAO = new IdosoDAO();
    private static final AtividadeDAO atividadeDAO = new AtividadeDAO();

    private static final List<CotidianoPadraoItem> COTIDIANO_PADRAO_ILPI = List.of(
            new CotidianoPadraoItem("slot-0700-despertar", LocalTime.of(7, 0), "Despertar e higiene matinal"),
            new CotidianoPadraoItem("slot-0730-cafe", LocalTime.of(7, 30), "Cafe da manha"),
            new CotidianoPadraoItem("slot-0830-banho", LocalTime.of(8, 30), "Banho assistido e troca de roupas"),
            new CotidianoPadraoItem("slot-0930-recreacao", LocalTime.of(9, 30), "Atividade recreativa ou social"),
            new CotidianoPadraoItem("slot-1100-hidratacao", LocalTime.of(11, 0), "Hidratacao e preparacao para o almoco"),
            new CotidianoPadraoItem("slot-1200-almoco", LocalTime.of(12, 0), "Almoco"),
            new CotidianoPadraoItem("slot-1330-descanso", LocalTime.of(13, 30), "Descanso pos-almoco"),
            new CotidianoPadraoItem("slot-1500-estimulacao", LocalTime.of(15, 0), "Atividade de estimulacao cognitiva ou ocupacional"),
            new CotidianoPadraoItem("slot-1600-lanche", LocalTime.of(16, 0), "Lanche da tarde"),
            new CotidianoPadraoItem("slot-1730-convivencia", LocalTime.of(17, 30), "Momento de convivencia ou caminhada assistida"),
            new CotidianoPadraoItem("slot-1830-jantar", LocalTime.of(18, 30), "Jantar"),
            new CotidianoPadraoItem("slot-2000-higiene-noturna", LocalTime.of(20, 0), "Higiene noturna e preparacao para descanso"),
            new CotidianoPadraoItem("slot-2100-recolhimento", LocalTime.of(21, 0), "Recolhimento"));

    public static void initialize() {
        if (usuarioDAO.listarTodos().isEmpty()) {
            logger.info("Populando banco de dados com dados iniciais...");

            criarUsuarios();
            criarQuartos();
            criarIdosos();

            logger.info("Dados iniciais criados com sucesso!");
        } else {
            logger.info("Banco de dados ja possui dados. Inicializacao ignorada.");
        }

        garantirCotidianoPadraoIlpi();
    }

    private static void criarUsuarios() {
        Usuario admin = new Usuario();
        admin.setNome("Administrador do Sistema");
        admin.setEmail("admin@vetus.com.br");
        admin.setSenha(hashSenha("Admin@2024"));
        admin.setPerfil(PerfilUsuario.ADMINISTRADOR);
        admin.setAtivo(true);
        usuarioDAO.salvar(admin);

        Usuario recepcao = new Usuario();
        recepcao.setNome("Maria Recepcionista");
        recepcao.setEmail("recepcao@vetus.com.br");
        recepcao.setSenha(hashSenha("Recepcao@2024"));
        recepcao.setPerfil(PerfilUsuario.RECEPCIONISTA);
        recepcao.setAtivo(true);
        usuarioDAO.salvar(recepcao);

        Usuario enfermagem = new Usuario();
        enfermagem.setNome("Joao Enfermeiro");
        enfermagem.setEmail("enfermagem@vetus.com.br");
        enfermagem.setSenha(hashSenha("Enfermagem@2024"));
        enfermagem.setPerfil(PerfilUsuario.ENFERMEIRO);
        enfermagem.setAtivo(true);
        usuarioDAO.salvar(enfermagem);

        logger.info("3 usuarios iniciais criados");
    }

    private static void criarQuartos() {
        for (int i = 1; i <= 5; i++) {
            Quarto quarto = new Quarto();
            quarto.setNumero(String.format("%03d", i));
            quarto.setCapacidadeMaxima(i <= 3 ? 2 : 3);
            Quarto existente = quartoDAO.buscarPorNumero(quarto.getNumero());
            if (existente == null) {
                quartoDAO.salvar(quarto);
            } else {
                logger.warn("Quarto com numero {} ja existe, ignorando criacao.", quarto.getNumero());
            }
        }
        logger.info("5 quartos iniciais criados");
    }

    private static void criarIdosos() {
        String[][] idososData = {
                {"Maria Silva", "1940-03-15", "111.222.333-44"},
                {"Jose Santos", "1935-07-22", "222.333.444-55"},
                {"Ana Oliveira", "1942-11-08", "333.444.555-66"}
        };

        for (String[] dados : idososData) {
            Idoso idoso = new Idoso();
            idoso.setNome(dados[0]);
            idoso.setDataNascimento(LocalDate.parse(dados[1]));
            idoso.setCpf(dados[2]);
            idosoDAO.salvar(idoso);
        }
        logger.info("3 idosos iniciais criados");
    }

    private static void garantirCotidianoPadraoIlpi() {
        List<Atividade> padroesExistentes = atividadeDAO.listarPadroes();
        Set<String> chavesGlobais = new HashSet<>();

        for (Atividade atividade : padroesExistentes) {
            if (atividade == null || atividade.getIdoso() != null) {
                continue;
            }

            boolean alterado = false;
            CotidianoPadraoItem slotPadrao = localizarSlotPadrao(atividade);
            if (atividade.getCodigoPadrao() == null || atividade.getCodigoPadrao().isBlank()) {
                atividade.setCodigoPadrao(slotPadrao != null ? slotPadrao.codigoPadrao() : gerarCodigoFallback(atividade));
                alterado = true;
            }
            if (atividade.getHorarioMinimo() == null) {
                atividade.setHorarioMinimo((slotPadrao != null ? slotPadrao.horario() : atividade.getHorario()).minusMinutes(30));
                alterado = true;
            }
            if (atividade.getHorarioMaximo() == null) {
                atividade.setHorarioMaximo((slotPadrao != null ? slotPadrao.horario() : atividade.getHorario()).plusMinutes(30));
                alterado = true;
            }
            if (alterado && atividade.getId() != null) {
                atividadeDAO.atualizar(atividade);
            }

            chavesGlobais.add(atividade.getCodigoPadrao());
        }

        int quantidadeCriada = 0;
        for (CotidianoPadraoItem item : COTIDIANO_PADRAO_ILPI) {
            if (chavesGlobais.contains(item.codigoPadrao())) {
                continue;
            }

            Atividade atividade = new Atividade();
            atividade.setDescricao(item.descricao());
            atividade.setHorario(item.horario());
            atividade.setCodigoPadrao(item.codigoPadrao());
            atividade.setHorarioMinimo(item.horario().minusMinutes(30));
            atividade.setHorarioMaximo(item.horario().plusMinutes(30));
            atividade.setIdoso(null);
            atividade.setPadrao(true);
            atividade.setRealizada(false);
            atividade.setDataReferencia(null);
            atividadeDAO.salvar(atividade);
            chavesGlobais.add(item.codigoPadrao());
            quantidadeCriada++;
        }

        if (quantidadeCriada > 0) {
            logger.info("{} atividade(s) adicionada(s) ao cotidiano padrao global da ILPI", quantidadeCriada);
        } else {
            logger.info("Cotidiano padrao global da ILPI ja esta disponivel.");
        }
    }

    private static CotidianoPadraoItem localizarSlotPadrao(Atividade atividade) {
        for (CotidianoPadraoItem item : COTIDIANO_PADRAO_ILPI) {
            if (atividade.getHorario() != null && atividade.getHorario().equals(item.horario())) {
                return item;
            }
            if (atividade.getDescricao() != null && atividade.getDescricao().equalsIgnoreCase(item.descricao())) {
                return item;
            }
        }
        return null;
    }

    private static String gerarCodigoFallback(Atividade atividade) {
        String horario = atividade.getHorario() != null ? atividade.getHorario().toString().replace(":", "") : "0000";
        String descricao = atividade.getDescricao() != null ? atividade.getDescricao().trim().toLowerCase().replace(" ", "-") : "atividade";
        return "slot-" + horario + "-" + descricao;
    }

    private static String hashSenha(String senha) {
        return BCrypt.hashpw(senha, BCrypt.gensalt(12));
    }

    private record CotidianoPadraoItem(String codigoPadrao, LocalTime horario, String descricao) {
    }
}
