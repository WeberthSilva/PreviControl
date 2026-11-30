# PreviControl

Aplicação desktop em JavaFX com persistência local via JPA/Hibernate e banco H2 em arquivo (`./dados/prevcontrol`), desenvolvida no 4º período do curso de Engenharia de Software com arquitetura simplificada em **MVC / DAO**.

## Arquitetura e Estrutura do Projeto

- `model/` e `model/enums/`: entidades de domínio (`Cliente`, `Advogado`, `PedidoAposentadoria`, `Pagamento`) e enums (`SituacaoPedido`, `StatusPagamento`, `TipoAposentadoria`).
- `dao/`: `JpaUtil` e classes de acesso a dados (`ClienteDAO`, `AdvogadoDAO`, `PedidoDAO`, `PagamentoDAO`).
- `controller/`: classes `*Controller.java` responsáveis pela interação entre as telas JavaFX e os DAOs.
- `src/main/resources/org/example/previcontrol/`: arquivos de interface `.fxml`.
- `src/main/resources/META-INF/persistence.xml`: configuração da unidade de persistência (`prevcontrol-pu`) apontando para `./dados/prevcontrol`.

## Divisão da Equipe

| Integrante | Responsabilidade principal | O que faz na prática |
| :--- | :--- | :--- |
| **Weberth** | Modelo, banco H2, DAOs e suporte técnico | Mantém entidades, enums, `persistence.xml`, `JpaUtil` e DAOs, além de apoiar na integração e no `module-info.java`. |
| **Maria** | Visual das telas (`.fxml`) | Monta as telas JavaFX em `src/main/resources/org/example/previcontrol/` e segue os nomes combinados de `fx:id` e `onAction`. |
| **Pedro** | Lógica dos controllers e integração | Implementa os `*Controller.java` ligados aos DAOs, atualiza tabelas/alertas na tela e garante `JpaUtil.close()` ao encerrar a aplicação. |

## Padrão de Telas, `fx:id` e `onAction`

| Tela (`.fxml`) | Controller (`controller/`) | Campos principais (`fx:id`) | Ações principais (`onAction`) | DAO usado |
| :--- | :--- | :--- | :--- | :--- |
| `cliente-view.fxml` | `ClienteController` | `txtNome`, `txtCpf`, `txtTelefone`, `dpNascimento`, `txtObservacao`, `tblClientes` | `onSalvar`, `onAtualizar`, `onExcluir`, `onLimpar` | `ClienteDAO` |
| `advogado-view.fxml` | `AdvogadoController` | `txtNome`, `txtCpf`, `txtTelefone`, `txtOab`, `tblAdvogados` | `onSalvar`, `onAtualizar`, `onExcluir`, `onLimpar` | `AdvogadoDAO` |
| `pedido-view.fxml` | `PedidoController` | `txtProtocolo`, `cbTipo`, `cbSituacao`, `dpAbertura`, `txtHonorarios`, `txtDocsPendentes`, `cbCliente`, `cbAdvogado`, `tblPedidos` | `onSalvar`, `onAtualizar`, `onExcluir`, `onLimpar` | `PedidoDAO`, `ClienteDAO`, `AdvogadoDAO` |
| `pagamento-view.fxml` | `PagamentoController` | `cbPedido`, `txtValor`, `dpVencimento`, `dpPagamento`, `cbStatus`, `tblPagamentos` | `onSalvar`, `onAtualizar`, `onExcluir`, `onLimpar` | `PagamentoDAO`, `PedidoDAO` |

## Como Rodar Localmente

1. Clone o repositório:
   ```bash
   git clone https://github.com/WeberthSilva/PreviControl.git
   ```
2. Abra o projeto na sua IDE Java (ex.: IntelliJ IDEA) com **JDK 17+** e Maven configurado.
3. Não é necessário instalar um servidor de banco externo: o banco H2 é criado e atualizado automaticamente em `./dados/prevcontrol` (pasta ignorada no Git).
4. Para compilar pelo terminal na raiz do projeto:
   - Windows (PowerShell): `.\mvnw.cmd clean compile`
   - Linux/Mac: `./mvnw clean compile`

## Combinados Importantes

- Qualquer alteração em `fx:id` ou `onAction` deve ser alinhada previamente entre quem monta o `.fxml` e quem implementa o `Controller`.
- Ao encerrar a janela principal da aplicação, chame `JpaUtil.close()` para fechar a fábrica de conexões com segurança.
- Mantenha a branch `main` organizada e trabalhe em branches ou commits claros antes de integrar.
