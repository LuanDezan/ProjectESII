package br.unesp.fct.es2.admshopping.notificacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.unesp.fct.es2.admshopping.acesso.Perfil;
import br.unesp.fct.es2.admshopping.acesso.RepositorioUsuariosMemoria;
import br.unesp.fct.es2.admshopping.acesso.ServicoAcesso;
import br.unesp.fct.es2.admshopping.acesso.Usuario;
import br.unesp.fct.es2.admshopping.chamados.Chamado;
import br.unesp.fct.es2.admshopping.chamados.Local;
import br.unesp.fct.es2.admshopping.chamados.RepositorioChamadosMemoria;
import br.unesp.fct.es2.admshopping.chamados.ServicoChamados;
import br.unesp.fct.es2.admshopping.chamados.Urgencia;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Notificações no sistema com o padrão Observer (RF 6.0, parcial).
 */
class NotificacaoNoSistemaTest {

    private ServicoChamados servico;
    private NotificacaoNoSistema notificacoes;
    private Usuario admin;
    private Usuario lojista;
    private Usuario tecnico;
    private Chamado chamado;

    @BeforeEach
    void preparar() {
        ServicoAcesso acesso = new ServicoAcesso(new RepositorioUsuariosMemoria());
        admin = acesso.criarAdministradorInicial("Admin", "admin@shopping.com", "123");
        lojista = acesso.cadastrarUsuario(admin, "Lojista", "lojista@loja.com", "123", Perfil.LOJISTA, "L-102");
        tecnico = acesso.cadastrarUsuario(admin, "Técnico", "tec@shopping.com", "123", Perfil.MANUTENCAO, null);
        servico = new ServicoChamados(new RepositorioChamadosMemoria());
        notificacoes = new NotificacaoNoSistema();
        servico.adicionarObservador(notificacoes);
        chamado = servico.abrirChamado(lojista, "Vazamento no teto", Local.LOJA, "Loja L-102", Urgencia.ALTA, List.of());
    }

    @Test
    @DisplayName("RF 6.0 - o técnico é notificado quando recebe um chamado")
    void tecnicoNotificadoAoDirecionar() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        List<Notificacao> doTecnico = notificacoes.listarDe(tecnico);
        assertEquals(1, doTecnico.size());
        assertTrue(doTecnico.get(0).mensagem().contains("#" + chamado.getId()));
    }

    @Test
    @DisplayName("RF 6.0 - o solicitante é notificado a cada mudança de status")
    void solicitanteNotificadoACadaStatus() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        servico.finalizar(tecnico, chamado.getId(), "Troca da calha");
        List<Notificacao> doLojista = notificacoes.listarDe(lojista);
        assertEquals(2, doLojista.size());
        assertTrue(doLojista.get(1).mensagem().contains("CONCLUIDO"));
    }

    @Test
    @DisplayName("RF 6.0 - o cancelamento também notifica o solicitante")
    void cancelamentoNotifica() {
        servico.cancelar(admin, chamado.getId());
        assertEquals(1, notificacoes.listarDe(lojista).size());
    }

    @Test
    @DisplayName("RF 6.0 - quem não participa do chamado não recebe notificação")
    void outrosNaoRecebem() {
        servico.direcionar(admin, chamado.getId(), tecnico);
        servico.iniciarAtendimento(tecnico, chamado.getId());
        assertTrue(notificacoes.listarDe(admin).isEmpty());
    }

    @Test
    @DisplayName("Observer - observador removido deixa de ser avisado")
    void observadorRemovido() {
        servico.removerObservador(notificacoes);
        servico.direcionar(admin, chamado.getId(), tecnico);
        assertTrue(notificacoes.listarDe(tecnico).isEmpty());
    }
}
