package br.com.vetus.service;

import br.com.vetus.model.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Testes de Validacao dos Models")
class ModelValidationTest {

    @Test
    @DisplayName("Idoso deve inicializar listas como ArrayList vazio")
    void testIdosoInicializaListasVazias() {
        Idoso idoso = new Idoso();
        
        assertNotNull(idoso.getFamiliares());
        assertNotNull(idoso.getMedicamentos());
        assertNotNull(idoso.getAtividadesPadrao());
        assertNotNull(idoso.getOcorrencias());
        assertTrue(idoso.getFamiliares().isEmpty());
    }

    @Test
    @DisplayName("Quarto deve inicializar lista de idosos como ArrayList vazio")
    void testQuartoInicializaListaVazia() {
        Quarto quarto = new Quarto();
        
        assertNotNull(quarto.getListaIdosos());
        assertTrue(quarto.getListaIdosos().isEmpty());
    }

    @Test
    @DisplayName("Idoso EqualsAndHashCode deve usar apenas ID")
    void testIdosoEqualsHashCodePorId() {
        Idoso i1 = new Idoso();
        i1.setId(1L);
        i1.setNome("Maria");

        Idoso i2 = new Idoso();
        i2.setId(1L);
        i2.setNome("Jose");

        assertEquals(i1, i2);
    }

    @Test
    @DisplayName("Quarto EqualsAndHashCode deve usar apenas ID")
    void testQuartoEqualsHashCodePorId() {
        Quarto q1 = new Quarto();
        q1.setId(1L);
        q1.setNumero("001");

        Quarto q2 = new Quarto();
        q2.setId(1L);
        q2.setNumero("002");

        assertEquals(q1, q2);
    }

    @Test
    @DisplayName("Medicamento deve inicializar lista de administracoes")
    void testMedicamentoInicializaLista() {
        Medicamento med = new Medicamento();
        assertNotNull(med.getHistoricoAdministracao());
        assertTrue(med.getHistoricoAdministracao().isEmpty());
    }

    @Test
    @DisplayName("StatusMedicamento deve ter todos os valores esperados")
    void testStatusMedicamentoValores() {
        StatusMedicamento[] valores = StatusMedicamento.values();
        assertEquals(5, valores.length);
        assertNotNull(StatusMedicamento.valueOf("PENDENTE"));
        assertNotNull(StatusMedicamento.valueOf("TOMADO"));
        assertNotNull(StatusMedicamento.valueOf("RECUSADO"));
        assertNotNull(StatusMedicamento.valueOf("ATRASADO"));
        assertNotNull(StatusMedicamento.valueOf("CANCELADO"));
    }

    @Test
    @DisplayName("Familiar deve manter dados de contato")
    void testFamiliarDadosContato() {
        Familiar familiar = new Familiar();
        familiar.setNome("Ana Silva");
        familiar.setParentesco("Filha");
        familiar.setTelefone("(11) 99999-1234");
        familiar.setEmail("ana@email.com");

        assertEquals("Ana Silva", familiar.getNome());
        assertEquals("Filha", familiar.getParentesco());
        assertEquals("(11) 99999-1234", familiar.getTelefone());
        assertEquals("ana@email.com", familiar.getEmail());
    }

    @Test
    @DisplayName("Usuario deve ser criado com todos os campos")
    void testCriarUsuarioComTodosOsCampos() {
        Usuario usuario = new Usuario();
        usuario.setNome("Teste");
        usuario.setEmail("teste@vetus.com.br");
        usuario.setSenha("Teste@123");
        usuario.setPerfil(PerfilUsuario.ADMINISTRADOR);
        usuario.setAtivo(true);

        assertEquals("Teste", usuario.getNome());
        assertEquals("teste@vetus.com.br", usuario.getEmail());
        assertEquals("Teste@123", usuario.getSenha());
        assertEquals(PerfilUsuario.ADMINISTRADOR, usuario.getPerfil());
        assertTrue(usuario.isAtivo());
    }
}
