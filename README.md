# PreviControl

Sistema desktop para organização administrativa de um escritório de advocacia previdenciária. O projeto foi desenvolvido em Java, com interface JavaFX/FXML, persistência por JPA/Hibernate e banco de dados PostgreSQL.

> **Estado técnico conferido no código-fonte enviado:** o `pom.xml` inclui o driver JDBC do PostgreSQL e o arquivo `persistence.xml` configura `jdbc:postgresql://localhost:5432/prevcontrol`. Portanto, esta versão utiliza **PostgreSQL**, não H2. O README anterior mencionava H2 e estava desatualizado.

## Funcionalidades

- Cadastro, consulta, edição, exclusão e pesquisa de clientes.
- Cadastro e manutenção do perfil do advogado.
- Cadastro e acompanhamento de pedidos de aposentadoria.
- Associação de clientes, advogados e documentos aos pedidos.
- Registro e acompanhamento de pagamentos e parcelas.
- Consulta de pedidos por situação e pagamentos por status.
- Filtros de relatórios por período, cliente e tipo de data.
- Geração e restauração de cópias de segurança SQL do PostgreSQL.

O sistema é destinado ao controle administrativo. Não realiza protocolo junto ao INSS, não substitui sistemas oficiais e não fornece decisões ou orientação jurídica automatizada.

## Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 17 | Linguagem principal |
| JavaFX 17.0.14 | Interface desktop |
| FXML e CSS | Estrutura e aparência das telas |
| Hibernate 6.4.4.Final / Jakarta Persistence | Mapeamento objeto-relacional e persistência |
| PostgreSQL | Banco de dados relacional |
| Maven | Dependências e compilação |
| JUnit 5 | Dependências de testes configuradas no Maven |
| Git e GitHub | Versionamento e colaboração |

## Arquitetura e organização

O projeto adota uma organização baseada em MVC, com DAOs para concentrar o acesso aos dados.

```text
src/main/java/
├── module-info.java
└── org/example/previcontrol/
    ├── app/                 # Inicialização da aplicação
    ├── controller/          # Controllers das telas
    ├── dao/                 # Persistência, consultas e backup
    └── model/
        ├── enums/           # Tipos e situações
        └──                 # Entidades do domínio

src/main/resources/
├── META-INF/persistence.xml # Unidade de persistência
└── org/example/previcontrol/
    ├── *.fxml               # Telas JavaFX
    └── style.css            # Estilos
```

### Principais classes

- **Model:** `Cliente`, `Advogado`, `PedidoAposentadoria`, `Pagamento` e `Documento`.
- **Interface de domínio:** `Pessoa`, implementada por `Cliente` e `Advogado`.
- **Enums:** `FormaPagamento`, `SituacaoPedido`, `StatusPagamento` e `TipoAposentadoria`.
- **DAO:** `ClienteDAO`, `AdvogadoDAO`, `PedidoDAO`, `PagamentoDAO` e `DocumentoDAO`.
- **Infraestrutura:** `JpaUtil` gerencia a `EntityManagerFactory`; `BackupUtil` implementa operações de backup e restauração.
- **Controllers:** `ClienteController`, `AdvogadoController`, `PedidoController`, `PagamentoController`, `RelatorioBackupController`, `MainController` e `ValidacoesController`.

## Modelo de dados

| Entidade | Responsabilidade |
|---|---|
| `CLIENTE` | Dados cadastrais dos clientes |
| `ADVOGADO` | Dados profissionais do advogado |
| `PEDIDO_APOSENTADORIA` | Protocolo, tipo, situação, abertura, honorários e vínculos |
| `PAGAMENTO` | Valor, vencimento, recebimento, forma e status |
| `DOCUMENTO` | Nome e descrição dos documentos |
| `PEDIDO_DOCUMENTO` | Tabela de associação entre pedidos e documentos |

Relacionamentos mapeados no código:

- Um cliente pode estar relacionado a vários pedidos; cada pedido exige um cliente.
- Um advogado pode estar associado a vários pedidos; o vínculo do pedido com advogado é opcional.
- Um pedido pode possuir vários pagamentos; cada pagamento exige um pedido.
- Pedidos e documentos possuem relacionamento muitos-para-muitos, mapeado pela tabela `PEDIDO_DOCUMENTO`.

As entidades utilizam anotações JPA como `@Entity`, `@Table`, `@Id`, `@GeneratedValue`, `@Column`, `@ManyToOne`, `@ManyToMany`, `@JoinColumn`, `@JoinTable` e `@Enumerated`.

## Pré-requisitos

- JDK 17.
- Maven (ou Maven Wrapper, caso os arquivos `mvnw`/`mvnw.cmd` estejam presentes na versão clonada).
- PostgreSQL instalado e em execução.
- Banco de dados `prevcontrol` criado no PostgreSQL.
- IntelliJ IDEA ou outra IDE compatível com projetos Maven e JavaFX.

## Configuração do banco

O arquivo `src/main/resources/META-INF/persistence.xml` contém a unidade `prevcontrol-pu` e, na versão enviada, está configurado para:

- Host: `localhost`
- Porta: `5432`
- Banco: `prevcontrol`
- Usuário: `postgres`

Antes de executar, ajuste usuário, senha e URL de conexão para o ambiente local. **Não publique senhas reais no GitHub.** O arquivo atual contém uma senha configurada diretamente no XML; recomenda-se substituí-la por configuração externa/variáveis de ambiente antes de compartilhar ou utilizar o sistema fora do ambiente acadêmico.

O `BackupUtil` também utiliza PostgreSQL. Ele procura `pg_dump` para gerar o backup e `psql` para restauração; quando os executáveis não são localizados, o código possui caminhos alternativos via JDBC. A rotina de backup utiliza a variável `PREVI_DB_PASSWORD`, com um valor padrão definido no código atual. Recomenda-se remover esse valor padrão e configurar a credencial de forma segura.

## Como executar

1. Clone o repositório:

   ```bash
   git clone https://github.com/WeberthSilva/PreviControl.git
   cd PreviControl
   ```

2. Crie o banco PostgreSQL `prevcontrol` e configure a conexão no `persistence.xml`.

3. Abra o projeto na IDE como projeto Maven e confirme que o JDK selecionado é o 17.

4. Compile:

   ```bash
   mvn clean compile
   ```

   Se o repositório possuir Maven Wrapper:

   **Windows PowerShell**
   ```powershell
   .\mvnw.cmd clean compile
   ```

   **Linux/macOS**
   ```bash
   ./mvnw clean compile
   ```

5. Execute pela IDE a classe `org.example.previcontrol.app.Launcher` ou utilize o plugin JavaFX do Maven:

   ```bash
   mvn javafx:run
   ```

## Backup e restauração

A funcionalidade de backup está implementada em `BackupUtil` e é acionada pela área de relatórios. Os arquivos são gravados na pasta `backups`, com nome contendo data e hora. Para utilizar a integração com ferramentas nativas, instale as ferramentas de linha de comando do PostgreSQL (`pg_dump` e `psql`) e deixe-as disponíveis no `PATH`.

Antes de restaurar um backup, faça uma cópia do banco atual. A restauração altera os dados existentes e deve ser realizada com atenção.

## Estrutura das telas

As telas FXML estão em `src/main/resources/org/example/previcontrol/`:

- `main-view.fxml`
- `aba-clientes.fxml`
- `aba-advogados.fxml`
- `aba-pedidos.fxml`
- `aba-pagamentos.fxml`
- `aba-relatorios.fxml`

Os controllers correspondentes ficam no pacote `controller`. Ao alterar nomes de campos `fx:id` ou métodos `onAction`, atualize também o controller correspondente.

## Divisão de responsabilidades da equipe

A divisão abaixo segue a organização informada pela equipe no material do projeto:

| Integrante | Responsabilidade principal |
|---|---|
| Weberth Silva de Souza | Modelo de domínio, persistência, DAOs e suporte à integração |
| Maria Eduarda Miguel Feliciano | Construção e organização visual das telas FXML |
| Pedro Henrique da Silva Sousa | Controllers, lógica das telas e integração com os DAOs |

A divisão representa as responsabilidades principais e não exclui a colaboração entre os integrantes nas etapas de integração e revisão.

## Observações sobre testes e limitações

O `pom.xml` declara dependências do JUnit 5, mas o ZIP analisado não contém arquivos de teste em `src/test`. Assim, a presença da dependência não comprova a execução de testes automatizados. Os testes funcionais devem ser registrados após execução, com cenário, resultado esperado e resultado obtido.

O sistema ainda pode evoluir com autenticação, níveis de acesso, proteção de credenciais, histórico de alterações, exportação de relatórios, anexos digitais e testes automatizados. Esses itens não devem ser apresentados como funcionalidades concluídas nesta versão sem implementação e validação correspondentes.

## Contexto acadêmico

Projeto desenvolvido na disciplina de Programação Orientada a Objetos II, do curso de Engenharia de Software, 4º período, na UNIFAN.

**Professor:** Daniel Corrêa da Silva.

## Repositório

[WeberthSilva/PreviControl](https://github.com/WeberthSilva/PreviControl)
