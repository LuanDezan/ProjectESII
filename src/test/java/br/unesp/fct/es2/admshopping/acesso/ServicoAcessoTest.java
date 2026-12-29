package br.unesp.fct.es2.admshopping.acesso;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.unesp.fct.es2.admshopping.comum.AcessoNegadoException;
import br.unesp.fct.es2.admshopping.comum.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ServicoAcessoTest {

    private ServicoAcesso servico;
    private Usuario admin;
    private Usuario lojista;
    private Usuario tecnico;

    @BeforeEach
    void preparar() {
        servico = new ServicoAcesso(new RepositorioUsuariosMemoria());
        admin = servico.criarAdministradorInicial("Admin", "admin@shopping.com", "admin123");
        lojista = servico.cadastrarUsuario(admin, "Lojista", "lojista@loja.com", "loja123", Perfil.LOJISTA, "L-102");
        tecnico = servico.cadastrarUsuario(admin, "Técnico", "tec@shopping.com", "tec123", Perfil.MANUTENCAO, null);
    }

    // RF 5.0 - autenticação

    @Test
    @DisplayName("RF 5.0 - autentica com e-mail e senha corretos e devolve o perfil")
    void autenticaComDadosCorretos() {
        Usuario usuario = servico.autenticar("lojista@loja.com", "loja123");
        assertEquals(Perfil.LOJISTA, usuario.getPerfil());
    }

    @Test
    @DisplayName("RF 5.0 - recusa senha errada")
    void recusaSenhaErrada() {
        assertThrows(AcessoNegadoException.class, () -> servico.autenticar("lojista@loja.com", "errada"));
    }

    @Test
    @DisplayName("RF 5.0 - recusa e-mail não cadastrado")
    void recusaEmailDesconhecido() {
        assertThrows(AcessoNegadoException.class, () -> servico.autenticar("ninguem@loja.com", "loja123"));
    }

    @Test
    @DisplayName("RF 5.0 - usuário inativo não autentica")
    void inativoNaoAutentica() {
        servico.inativarUsuario(admin, lojista.getId());
        assertThrows(AcessoNegadoException.class, () -> servico.autenticar("lojista@loja.com", "loja123"));
    }

    @Test
    @DisplayName("RNF 3.1 - a senha não é guardada em texto")
    void senhaNaoFicaEmTexto() {
        Usuario usuario = servico.autenticar("lojista@loja.com", "loja123");
        assertNotEquals("loja123", usuario.getHashSenha());
    }

    // RF 5.1 - cadastro pelo Administrador

    @Test
    @DisplayName("RF 5.1 - o Administrador cadastra usuário com perfil")
    void administradorCadastra() {
        Usuario novo = servico.cadastrarUsuario(admin, "Nova", "nova@loja.com", "x1", Perfil.LOJISTA, "L-300");
        assertNotNull(novo.getId());
        assertEquals(Perfil.LOJISTA, servico.autenticar("nova@loja.com", "x1").getPerfil());
    }

    @Test
    @DisplayName("RF 5.1 - o Lojista não cadastra usuários")
    void lojistaNaoCadastra() {
        assertThrows(AcessoNegadoException.class,
                () -> servico.cadastrarUsuario(lojista, "X", "x@loja.com", "x", Perfil.LOJISTA, "L-400"));
    }

    @Test
    @DisplayName("RF 5.1 - o Técnico não cadastra usuários")
    void tecnicoNaoCadastra() {
        assertThrows(AcessoNegadoException.class,
                () -> servico.cadastrarUsuario(tecnico, "X", "x@shopping.com", "x", Perfil.MANUTENCAO, null));
    }

    @Test
    @DisplayName("RF 5.1 - não permite dois usuários com o mesmo e-mail (sem diferenciar maiúsculas)")
    void emailUnicoNoCadastro() {
        assertThrows(RegraNegocioException.class,
                () -> servico.cadastrarUsuario(admin, "Outro", "Lojista@Loja.com", "x", Perfil.LOJISTA, "L-200"));
    }

    @Test
    @DisplayName("RF 5.1 - o lojista precisa estar vinculado a uma loja")
    void lojistaSemLoja() {
        assertThrows(RegraNegocioException.class,
                () -> servico.cadastrarUsuario(admin, "Sem loja", "semloja@loja.com", "x", Perfil.LOJISTA, " "));
    }

    @Test
    @DisplayName("RF 5.1 - o administrador inicial só é criado com o sistema vazio")
    void administradorInicialSoUmaVez() {
        assertThrows(RegraNegocioException.class,
                () -> servico.criarAdministradorInicial("Outro", "outro@shopping.com", "x"));
    }

    // RF 5.1 - edição pelo Administrador

    @Test
    @DisplayName("RF 5.1 - o Administrador edita nome, e-mail e loja")
    void administradorEdita() {
        servico.editarUsuario(admin, lojista.getId(), "Lojista Novo", "novo@loja.com", "L-105");
        Usuario editado = servico.buscar(lojista.getId());
        assertEquals("Lojista Novo", editado.getNome());
        assertEquals("L-105", editado.getIdentificacaoLoja());
        assertEquals(editado, servico.autenticar("novo@loja.com", "loja123"));
    }

    @Test
    @DisplayName("RF 5.1 - o Lojista e o Técnico não editam usuários")
    void naoAdministradorNaoEdita() {
        assertThrows(AcessoNegadoException.class,
                () -> servico.editarUsuario(lojista, lojista.getId(), "X", "lojista@loja.com", "L-102"));
        assertThrows(AcessoNegadoException.class,
                () -> servico.editarUsuario(tecnico, lojista.getId(), "X", "lojista@loja.com", "L-102"));
    }

    @Test
    @DisplayName("RF 5.1 - a edição não pode usar o e-mail de outro usuário")
    void emailUnicoNaEdicao() {
        assertThrows(RegraNegocioException.class,
                () -> servico.editarUsuario(admin, lojista.getId(), "Lojista", "tec@shopping.com", "L-102"));
    }

    @Test
    @DisplayName("RF 5.1 - a edição não pode tirar a loja do lojista")
    void edicaoMantemLojaDoLojista() {
        assertThrows(RegraNegocioException.class,
                () -> servico.editarUsuario(admin, lojista.getId(), "Lojista", "lojista@loja.com", null));
    }

    // RF 5.1 - inativação pelo Administrador

    @Test
    @DisplayName("RF 5.1 - o Administrador inativa um usuário")
    void administradorInativa() {
        servico.inativarUsuario(admin, tecnico.getId());
        assertFalse(servico.buscar(tecnico.getId()).isAtivo());
    }

    @Test
    @DisplayName("RF 5.1 - o Lojista e o Técnico não inativam usuários")
    void naoAdministradorNaoInativa() {
        assertThrows(AcessoNegadoException.class, () -> servico.inativarUsuario(lojista, tecnico.getId()));
        assertThrows(AcessoNegadoException.class, () -> servico.inativarUsuario(tecnico, lojista.getId()));
    }

    @Test
    @DisplayName("RF 5.1 - o Administrador não pode inativar a si mesmo")
    void administradorNaoSeInativa() {
        assertThrows(RegraNegocioException.class, () -> servico.inativarUsuario(admin, admin.getId()));
        assertTrue(servico.buscar(admin.getId()).isAtivo());
    }

    @Test
    @DisplayName("RF 5.1 / RNF 3.0 - Administrador inativo não gerencia usuários")
    void administradorInativoNaoGerencia() {
        Usuario outroAdmin = servico.cadastrarUsuario(admin, "Admin 2", "admin2@shopping.com", "adm456",
                Perfil.ADMINISTRADOR, null);
        servico.inativarUsuario(admin, outroAdmin.getId());
        assertThrows(AcessoNegadoException.class, () -> servico.cadastrarUsuario(outroAdmin, "Novo", "novo@loja.com",
                "novo123", Perfil.LOJISTA, "L-300"));
        assertThrows(AcessoNegadoException.class, () -> servico.inativarUsuario(outroAdmin, tecnico.getId()));
    }
}
