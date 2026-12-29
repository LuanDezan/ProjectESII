package br.unesp.fct.es2.admshopping.chamados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.unesp.fct.es2.admshopping.acesso.Perfil;
import br.unesp.fct.es2.admshopping.acesso.RepositorioUsuariosMemoria;
import br.unesp.fct.es2.admshopping.acesso.ServicoAcesso;
import br.unesp.fct.es2.admshopping.acesso.Usuario;
import br.unesp.fct.es2.admshopping.comum.AcessoNegadoException;
import br.unesp.fct.es2.admshopping.comum.RegraNegocioException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Direcionamento, mudança de status, atendimento e visibilidade dos chamados (RF 3.1, RF 3.2, RNF 3.0).
 */
class FluxoChamadoTest {

    private ServicoAcesso acesso;
    private ServicoChamados servico;
    private Usuario admin;
    private Usuario lojista;
    private Usuario outroLojista;
    private Usuario tecnico;
    private Usuario outroTecnico;
    private Chamado chamado;

    @BeforeEach
    void preparar() {
        acesso = new ServicoAcesso(new RepositorioUsuariosMemoria());
        admin = acesso.criarAdministradorInicial("Admin", "admin@shopping.com", "123");
        lojista = acesso.cadastrarUsuario(admin, "Lojista", "lojista@loja.com", "123", Perfil.LOJISTA, "L-102");
        outroLojista = acesso.cadastrarUsuario(admin, "Outro", "outro@loja.com", "123", Perfil.LOJISTA, "L-200");
        tecnico = acesso.cadastrarUsuario(admin, "Técnico", "tec@shopping.com", "123", Perfil.MANUTENCAO, null);
        outroTecnico = acesso.cadastrarUsuario(admin, "Técnico 2", "tec2@shopping.com", "123", Perfil.MANUTENCAO, null);
        servico = new ServicoChamados(new RepositorioChamadosMemoria());
        chamado = servico.abrirChamado(lojista, "Vazamento no teto", Local.LOJA, "Loja L-102", Urgencia.ALTA, List.of());
    }

    // RF 3.1 - direcionamento

    @Test
    @DisplayName("RF 3.1 - o Administrador direciona o chamado a um técnico ativo")
    void administradorDireciona() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        assertEquals(tecnico, servico.consultar(admin, chamado.getId()).getTecnico());
    }

    @Test
    @DisplayName("RF 3.1 - só pode direcionar para usuário do perfil Manutenção")
    void naoDirecionaParaLojista() {
        assertThrows(RegraNegocioException.class, () -> servico.direcionar(admin, chamado.getId(), outroLojista));
    }

    @Test
    @DisplayName("RF 3.1 - não direciona para técnico inativo")
    void naoDirecionaParaTecnicoInativo() {
        acesso.inativarUsuario(admin, tecnico.getId());
        assertThrows(RegraNegocioException.class, () -> servico.direcionar(admin, chamado.getId(), tecnico));
    }

    @Test
    @DisplayName("RF 3.1 - Lojista e Técnico não direcionam chamados")
    void naoAdministradorNaoDireciona() {
        assertThrows(AcessoNegadoException.class, () -> servico.direcionar(lojista, chamado.getId(), tecnico));
        assertThrows(AcessoNegadoException.class, () -> servico.direcionar(tecnico, chamado.getId(), tecnico));
    }

    @Test
    @DisplayName("RF 3.1 - Administrador inativo não direciona chamados")
    void administradorInativoNaoDireciona() {
        Usuario outroAdmin = acesso.cadastrarUsuario(admin, "Admin 2", "admin2@shopping.com", "123",
                Perfil.ADMINISTRADOR, null);
        acesso.inativarUsuario(admin, outroAdmin.getId());
        assertThrows(AcessoNegadoException.class, () -> servico.direcionar(outroAdmin, chamado.getId(), tecnico));
    }

    // RF 3.1 e RF 3.2 - status e atendimento

    @Test
    @DisplayName("RF 3.1 - o atendimento não começa sem técnico direcionado")
    void naoIniciaSemTecnico() {
        assertThrows(RegraNegocioException.class, () -> servico.iniciarAtendimento(admin, chamado.getId()));
    }

    @Test
    @DisplayName("RF 3.2 - o técnico responsável inicia e finaliza a ordem de serviço")
    void tecnicoAtendeEFinaliza() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        assertEquals(StatusChamado.EM_ANDAMENTO, servico.consultar(tecnico, chamado.getId()).getStatus());

        servico.finalizar(tecnico, chamado.getId(), "Troca da calha");
        Chamado atendido = servico.consultar(tecnico, chamado.getId());
        assertEquals(StatusChamado.CONCLUIDO, atendido.getStatus());
        assertEquals("Troca da calha", atendido.getServicoRealizado());
    }

    @Test
    @DisplayName("RF 3.2 - finalizar exige a descrição do serviço realizado")
    void finalizarExigeServico() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        assertThrows(RegraNegocioException.class, () -> servico.finalizar(tecnico, chamado.getId(), " "));
    }

    @Test
    @DisplayName("RF 3.2 - outro técnico não atualiza chamado que não é dele")
    void outroTecnicoNaoAtualiza() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        assertThrows(AcessoNegadoException.class, () -> servico.iniciarAtendimento(outroTecnico, chamado.getId()));
    }

    @Test
    @DisplayName("RF 3.1 - só o Administrador cancela chamados")
    void soAdministradorCancela() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        assertThrows(AcessoNegadoException.class, () -> servico.cancelar(tecnico, chamado.getId()));
        servico.cancelar(admin, chamado.getId());
        assertEquals(StatusChamado.CANCELADO, servico.consultar(admin, chamado.getId()).getStatus());
    }

    @Test
    @DisplayName("RF 3.1 - chamado concluído é final e não pode ser cancelado")
    void concluidoEhFinal() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        servico.finalizar(tecnico, chamado.getId(), "Troca da calha");
        assertThrows(RegraNegocioException.class, () -> servico.cancelar(admin, chamado.getId()));
    }

    @Test
    @DisplayName("RF 3.1 - o histórico registra cada mudança de status com o usuário")
    void historicoDeStatus() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        servico.finalizar(tecnico, chamado.getId(), "Troca da calha");

        List<MudancaStatus> historico = servico.consultar(admin, chamado.getId()).getHistorico();
        assertEquals(2, historico.size());
        assertEquals(StatusChamado.PENDENTE, historico.get(0).anterior());
        assertEquals(StatusChamado.EM_ANDAMENTO, historico.get(0).novo());
        assertEquals(StatusChamado.CONCLUIDO, historico.get(1).novo());
        assertEquals(tecnico, historico.get(1).usuario());
    }

    // RNF 3.0 - visibilidade por perfil

    @Test
    @DisplayName("RNF 3.0 - o Administrador vê todos os chamados")
    void administradorVeTodos() {
        servico.abrirChamado(outroLojista, "Porta emperrada", Local.AREA_COMUM, "Entrada B", Urgencia.BAIXA, null);
        assertEquals(2, servico.listarChamados(admin).size());
    }

    @Test
    @DisplayName("RNF 3.0 - o técnico vê só os chamados direcionados a ele")
    void tecnicoVeSoOsSeus() {
        Chamado outro = servico.abrirChamado(outroLojista, "Porta emperrada", Local.AREA_COMUM, "Entrada B",
                Urgencia.BAIXA, null);
        servico.direcionar(admin, outro.getId(), tecnico);
        assertEquals(List.of(outro), servico.listarChamados(tecnico));
        assertEquals(0, servico.listarChamados(outroTecnico).size());
    }

    @Test
    @DisplayName("RNF 3.0 - o lojista não consulta chamado de outra loja")
    void lojistaNaoVeChamadoDeOutro() {
        assertThrows(AcessoNegadoException.class, () -> servico.consultar(outroLojista, chamado.getId()));
    }
}
