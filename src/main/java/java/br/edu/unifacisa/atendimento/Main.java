package br.edu.unifacisa.atendimento;

import br.edu.unifacisa.atendimento.dao.*;
import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.*;
import br.edu.unifacisa.atendimento.model.*;
import br.edu.unifacisa.atendimento.service.ConsultaService;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

public class Main {
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final Scanner entrada = new Scanner(System.in);
    private final UsuarioDAO usuarios = new UsuarioDAO();
    private final ConsultaDAO consultas = new ConsultaDAO();
    private final ConsultaService servico = new ConsultaService();

    public static void main(String[] args) {
        try (Connection ignorada = ConexaoBD.getConnection()) {
            System.out.println("Conexão com o banco atendimento_medico estabelecida com sucesso.");
            new Main().executar();
        } catch (IOException | SQLException e) {
            System.err.println("Não foi possível conectar ao banco. Confira o MySQL e o arquivo db.properties.");
        }
    }

    private void executar() {
        while (true) {
            System.out.println("\n1 Cadastrar usuário | 2 Editar usuário | 3 Excluir usuário | 4 Buscar usuário | 5 Listar usuários");
            System.out.println("6 Agendar consulta | 7 Cancelar consulta | 8 Registrar atendimento | 9 Listar consultas");
            System.out.println("10 Por médico | 11 Por paciente | 12 Por data | 13 Buscar usuário por e-mail | 0 Sair");
            try {
                switch (ler("Opção: ")) {
                    case "1" -> cadastrar(); case "2" -> editar(); case "3" -> excluir();
                    case "4" -> System.out.println(usuarios.buscarPorId(numero("ID: ")).map(Object::toString).orElse("Usuário não encontrado."));
                    case "5" -> usuarios.listarTodos().forEach(System.out::println);
                    case "6" -> agendar(); case "7" -> System.out.println(servico.cancelar(numero("ID da consulta: ")));
                    case "8" -> atender(); case "9" -> consultas.listarTodos().forEach(System.out::println);
                    case "10" -> consultas.listarPorMedico(numero("ID do médico: ")).forEach(System.out::println);
                    case "11" -> consultas.listarPorPaciente(numero("ID do paciente: ")).forEach(System.out::println);
                    case "12" -> consultas.listarPorData(LocalDate.parse(ler("Data (dd/MM/yyyy): "), DATA)).forEach(System.out::println);
                    case "13" -> System.out.println(usuarios.buscarPorEmail(ler("E-mail: ")).map(Object::toString).orElse("Usuário não encontrado."));
                    case "0" -> { return; }
                    default -> System.out.println("Opção inválida.");
                }
            } catch (RegraNegocioException | PersistenciaException | IllegalArgumentException e) {
                System.out.println("Erro: " + e.getMessage());
            } catch (java.util.NoSuchElementException e) { return; }
        }
    }

    private void cadastrar() {
        Usuario u = dadosUsuario(null);
        usuarios.inserir(u);
        System.out.println("Usuário cadastrado com ID " + u.getId() + ".");
    }

    private void editar() {
        int id = numero("ID do usuário: ");
        Usuario atual = usuarios.buscarPorId(id).orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
        System.out.println("Atual: " + atual);
        Usuario novo = dadosUsuario(atual);
        novo.setId(id);
        usuarios.atualizar(novo);
        System.out.println("Usuário atualizado.");
    }

    private Usuario dadosUsuario(Usuario atual) {
        Perfil perfil = atual == null ? Perfil.deValorBanco(ler("Perfil (medico/secretaria/paciente): ")) : atual.getPerfil();
        String nome = ler("Nome" + (atual == null ? ": " : " [Enter mantém]: "));
        String email = ler("E-mail" + (atual == null ? ": " : " [Enter mantém]: "));
        String senha = ler("Senha" + (atual == null ? ": " : " [Enter mantém]: "));
        if (atual != null) {
            if (nome.isBlank()) nome = atual.getNome();
            if (email.isBlank()) email = atual.getEmail();
            if (senha.isBlank()) senha = atual.getSenha();
        }
        return switch (perfil) {
            case MEDICO -> new Medico(0, nome, email, senha, null,
                    manter(ler("CRM: "), atual instanceof Medico m ? m.getCrm() : null),
                    manter(ler("Especialidade: "), atual instanceof Medico m ? m.getEspecialidade() : null));
            case SECRETARIA -> new Secretaria(0, nome, email, senha, null);
            case PACIENTE -> new Paciente(0, nome, email, senha, null,
                    manter(ler("CPF: "), atual instanceof Paciente p ? p.getCpf() : null),
                    manter(ler("Telefone: "), atual instanceof Paciente p ? p.getTelefone() : null));
        };
    }

    private String manter(String valor, String anterior) { return valor.isBlank() && anterior != null ? anterior : valor; }
    private void excluir() { usuarios.excluir(numero("ID do usuário: ")); System.out.println("Usuário excluído."); }
    private void agendar() {
        int paciente = numero("ID do paciente: "), medico = numero("ID do médico: ");
        LocalDateTime data = LocalDateTime.parse(ler("Data e hora (dd/MM/yyyy HH:mm): "), DATA_HORA);
        System.out.println(servico.agendar(paciente, medico, data));
    }
    private void atender() { System.out.println(servico.registrarAtendimento(numero("ID da consulta: "), numero("ID do médico: "), ler("Observações: "))); }
    private int numero(String prompt) { return Integer.parseInt(ler(prompt)); }
    private String ler(String prompt) { System.out.print(prompt); return entrada.nextLine().trim(); }
}
