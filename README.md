# Atendimento Médico — 2ª entrega

Aplicação Java 17 de console com MySQL 8, JDBC, DAO, regras de negócio e testes JUnit 5.

## Preparação

1. Execute `banco/schema.sql` no MySQL 8.
2. Execute `banco/dados.sql` no banco `atendimento_medico`. A carga pode ser repetida sem duplicar registros. As seis contas de exemplo usam a senha fictícia `senha123`, armazenada em BCrypt custo 10. O script também atualiza as senhas em texto da carga da 1ª entrega.
3. Copie `src/main/resources/db.properties.example` para `src/main/resources/db.properties` e configure o acesso local. O arquivo real é ignorado pelo Git.
4. Execute `mvn compile exec:java` para abrir o menu. Execute `mvn test` para rodar os testes automatizados.

## Operações

O menu permite cadastrar, editar, excluir, buscar por ID e e-mail e listar usuários; agendar, cancelar e registrar atendimentos; e listar consultas por médico, paciente ou data. A edição preserva campos deixados vazios. O perfil não muda durante a edição.

As regras de agendamento e transição ficam em `ConsultaService` e `Consulta`. `UsuarioDAO` grava senhas em BCrypt `$2a$` custo 10, aceito pelo projeto REST. Os DAOs usam `PreparedStatement` e fecham os recursos JDBC com try-with-resources. Falhas de banco são apresentadas sem detalhes de SQL.

Os testes usam H2 em memória com esquema compatível para testar CRUD, hash, filtros e regras sem depender de um MySQL local. O esquema de produção permanece em `banco/schema.sql`.

## Estrutura

- `banco/`: esquema e dados fictícios.
- `docs/`: diagrama de domínio da 1ª entrega e diagrama complementar da camada da 2ª entrega.
- `src/main/java/.../model`: classes de domínio e enums.
- `src/main/java/.../dao`: interface genérica e DAOs JDBC.
- `src/main/java/.../service`: operações de consulta e validações.
- `src/main/java/.../exception`: exceções de negócio e persistência.
- `src/main/java/.../Main.java`: menu de console.
- `src/test/java`: testes JUnit 5.

O documento de submissão e o vídeo devem ser preenchidos e gravados pela equipe com seus nomes, matrículas e links.
