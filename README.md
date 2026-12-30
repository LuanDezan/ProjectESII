# ADM Shopping — Incremento 1

Sistema de Gestão Integrada para Shopping Centers, disciplina Engenharia de Software II
(UNESP/FCT, Prof. Dr. Rogério Eduardo Garcia).

O Incremento 1 implementa o **acesso de usuários** e a **gestão de chamados de manutenção** do
Documento de Requisitos v1.1, com notificações no sistema pelo padrão Observer.

| Papel | Integrantes |
|---|---|
| Gerência | Matheus Augustho de Moura Nazaro e Luan Yamada Dezan |
| Análise e Projeto | Caio Silva Nestlehner e Ana Clara Plaszezeski Souza da Silveira |
| Codificação | Vinícius Mazzaro Vantini dos Santos e Matheus Henrique Trindade Lopes |
| SQA | Alexandre Vinícius Malavazi e Ryan Victor Rocha Marson |

## Requisitos atendidos

| Requisito | O que o sistema faz |
|---|---|
| RF 5.0 | Login por e-mail e senha, com os perfis Administrador, Lojista e Manutenção. Usuário inativo não entra. |
| RF 5.1 | Só um Administrador ativo cadastra, edita e inativa usuários; e-mail único; lojista vinculado a uma loja. |
| RF 3.0 | Lojista ou Administrador abre chamado com descrição, local, urgência e até 5 fotos de até 5 MB. |
| RF 3.1 | O Administrador direciona o chamado a um técnico ativo e pode cancelá-lo; status Pendente, Em andamento, Concluído ou Cancelado, com histórico. |
| RF 3.2 | O técnico vê os chamados direcionados a ele, inicia o atendimento e finaliza registrando o serviço realizado. |
| RF 6.0 (parcial) | Notificações no sistema: o técnico ao receber um chamado e o solicitante a cada mudança de status (padrão Observer). |
| RNF 3.0 | Cada perfil vê apenas os chamados que lhe cabem. |
| RNF 3.1 | Senhas guardadas só como hash com salt (PBKDF2WithHmacSHA256). |

Fora do Incremento 1: interface web (retirada em 29/12/2026, mudança de escopo registrada no plano de
projeto), persistência em banco de dados (os repositórios ficam em memória), recuperação de senha,
envio por e-mail e os módulos de contratos, cobrança e relatórios.

## Como compilar, testar e rodar

Requisitos: Java 21 e Maven 3.6.3 ou superior (no Ubuntu: `sudo apt install openjdk-21-jdk maven`).

```bash
mvn test                                                         # 52 testes JUnit 5
mvn compile
java -cp target/classes br.unesp.fct.es2.admshopping.app.Main    # demonstração no console
```

A demonstração percorre o fluxo completo: cadastro → login → abertura do chamado → direcionamento →
atendimento → histórico → notificações.

**No Eclipse:** *File → Import → Existing Maven Projects* e escolha esta pasta (Eclipse 2023-09 ou mais
novo, com JDK 21). Os testes rodam com *Run As → JUnit Test*, e a análise estática com o plugin
*SonarQube for IDE* (SonarLint). O repositório também é analisado pelo SonarCloud a cada pull request.

## Estrutura

```
src/main/java/br/unesp/fct/es2/admshopping/
  acesso/       Usuario, Perfil, ServicoAcesso, GeradorHashSenha, repositórios de usuários
  chamados/     Chamado, StatusChamado, MudancaStatus, Foto, ServicoChamados, repositórios de chamados
  notificacao/  ObservadorChamado (Observer), NotificacaoNoSistema, Notificacao
  comum/        RegraNegocioException, AcessoNegadoException
  app/          Main (demonstração no console)
src/test/java/  testes JUnit 5 de cada pacote
docs/           gerência, requisitos, análise e projeto, qualidade (ver docs/README.md)
```

## Rastreabilidade

| Requisito | Classes e operações | Testes |
|---|---|---|
| RF 5.0 | `ServicoAcesso.autenticar` | `ServicoAcessoTest` |
| RNF 3.1 | `GeradorHashSenha` | `GeradorHashSenhaTest` |
| RF 5.1 | `ServicoAcesso.cadastrarUsuario`, `editarUsuario`, `inativarUsuario` | `ServicoAcessoTest` |
| RF 3.0 | `ServicoChamados.abrirChamado` | `ServicoChamadosTest` |
| RF 3.1 | `ServicoChamados.direcionar`, `consultar`, `cancelar`; `Chamado.mudarStatus` | `FluxoChamadoTest` |
| RF 3.2 | `ServicoChamados.iniciarAtendimento`, `finalizar`; `Chamado.concluir` | `FluxoChamadoTest` |
| RNF 3.0 | `ServicoChamados.listarChamados`, `consultar` | `FluxoChamadoTest`, `ServicoChamadosTest` |
| RF 6.0 | `ObservadorChamado`, `NotificacaoNoSistema` | `NotificacaoNoSistemaTest` |

Detalhes em `docs/analise/Documento_de_Analise_e_Projeto_Incremento1.docx` e
`docs/qualidade/Documento_de_Qualidade_SQA_Incremento1.docx`.
