# Vetus

Sistema desktop de gestao para Instituicoes de Longa Permanencia para Idosos (ILPIs), desenvolvido como Trabalho de Conclusao de Curso em Analise e Desenvolvimento de Sistemas.

## Sobre o projeto

O Vetus foi desenvolvido para apoiar a organizacao das informacoes utilizadas na rotina de casas de repouso e ILPIs. O sistema centraliza dados de residentes, familiares, quartos, medicamentos, atividades, ocorrencias, historico diario e relatorios, facilitando o acompanhamento pelos profissionais da instituicao.

## Funcionalidades

- Autenticacao de usuarios.
- Controle de acesso por perfil: administrador, recepcionista e enfermeiro.
- Cadastro e manutencao de usuarios.
- Cadastro, edicao e consulta de idosos residentes.
- Cadastro de familiares vinculados aos residentes.
- Controle de quartos, alocacao e transferencia de idosos.
- Cadastro e acompanhamento de medicamentos.
- Registro de administracao, recusa e cancelamento de doses.
- Cadastro e acompanhamento de atividades diarias.
- Registro e consulta de ocorrencias.
- Consulta ao historico diario dos residentes.
- Central de notificacoes e pendencias.
- Geracao e exportacao de relatorios.

## Tecnologias utilizadas

- Java 17
- JavaFX 17.0.2
- FXML e CSS
- Maven
- JPA 2.2
- Hibernate 5.6.5.Final
- H2 Database 2.1.210
- Lombok 1.18.32
- jBCrypt 0.4
- SLF4J e Logback
- JUnit 5 e Mockito

## Estrutura do projeto

```text
src/main/java/br/com/vetus
├── controller   # Controladores das telas JavaFX
├── dao          # Camada de acesso aos dados
├── main         # Classes principais da aplicacao
├── model        # Entidades e modelos do sistema
├── service      # Regras de negocio
└── util         # Classes utilitarias

src/main/resources
├── META-INF     # Configuracao JPA
└── br/com/vetus/view
    ├── assets   # Imagens e icones
    ├── *.fxml   # Telas da aplicacao
    └── style.css
```

## Como executar

### Pre-requisitos

- Java JDK 17 ou superior.
- Maven instalado e configurado no PATH.

### Executando pelo Maven

```bash
mvn clean javafx:run
```

### Executando os testes

```bash
mvn test
```

## Banco de dados

O projeto utiliza H2 Database com persistencia local em arquivo. A configuracao de persistencia fica em:

```text
src/main/resources/META-INF/persistence.xml
```

## Autores

- Eduarda Silva Santos
- Guilherme Fior
- Igor Nogueira Ferreira

## Orientador

Prof. Dr. Celso Denis Gallao
