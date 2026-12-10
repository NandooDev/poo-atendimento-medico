package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.*;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class ConsultaDAO implements Dao<Consulta> {
    private static final String BASE = "SELECT c.id,c.data_hora,c.status,c.observacoes," +
            "p.id AS p_id,p.nome AS p_nome,p.email AS p_email,p.senha AS p_senha,p.criado_em AS p_criado,p.cpf,p.telefone," +
            "m.id AS m_id,m.nome AS m_nome,m.email AS m_email,m.senha AS m_senha,m.criado_em AS m_criado,m.crm,m.especialidade " +
            "FROM consultas c JOIN usuarios p ON p.id=c.paciente_id AND p.perfil='paciente' " +
            "JOIN usuarios m ON m.id=c.medico_id AND m.perfil='medico' ";
    private final UsuarioDAO.Conexoes conexoes;
    public ConsultaDAO() { this(ConexaoBD::getConnection); }
    public ConsultaDAO(UsuarioDAO.Conexoes conexoes) { this.conexoes = Objects.requireNonNull(conexoes); }

    @Override public void inserir(Consulta consulta) {
        String sql = "INSERT INTO consultas (paciente_id,medico_id,data_hora,status,observacoes) VALUES (?,?,?,?,?)";
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(p, consulta); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) { if (r.next()) consulta.setId(r.getInt(1)); }
        } catch (SQLException e) { throw erroConsulta(e); }
        catch (IOException e) { throw UsuarioDAO.falha(e); }
    }

    @Override public void atualizar(Consulta consulta) {
        String sql = "UPDATE consultas SET paciente_id=?,medico_id=?,data_hora=?,status=?,observacoes=? WHERE id=?";
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            preencher(p, consulta); p.setInt(6, consulta.getId());
            if (p.executeUpdate() == 0) throw new RegraNegocioException("Consulta não encontrada.");
        } catch (SQLException | IOException e) { throw UsuarioDAO.falha(e); }
    }

    public void atualizarSituacao(Consulta consulta, StatusConsulta anterior) {
        String sql = "UPDATE consultas SET status=?,observacoes=? WHERE id=? AND status=?";
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, consulta.getStatus().getValorBanco()); p.setString(2, consulta.getObservacoes());
            p.setInt(3, consulta.getId()); p.setString(4, anterior.getValorBanco());
            if (p.executeUpdate() == 0) throw new RegraNegocioException("A situação da consulta foi alterada. Atualize a listagem.");
        } catch (SQLException | IOException e) { throw UsuarioDAO.falha(e); }
    }

    private void preencher(PreparedStatement p, Consulta c) throws SQLException {
        p.setInt(1, c.getPaciente().getId()); p.setInt(2, c.getMedico().getId());
        p.setTimestamp(3, Timestamp.valueOf(c.getDataHora()));
        p.setString(4, c.getStatus().getValorBanco()); p.setString(5, c.getObservacoes());
    }

    @Override public void excluir(int id) {
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement("DELETE FROM consultas WHERE id=?")) {
            p.setInt(1, id);
            if (p.executeUpdate() == 0) throw new RegraNegocioException("Consulta não encontrada.");
        } catch (SQLException | IOException e) { throw UsuarioDAO.falha(e); }
    }

    @Override public Optional<Consulta> buscarPorId(int id) {
        List<Consulta> itens = consultar(BASE + "WHERE c.id=?", p -> p.setInt(1, id));
        return itens.stream().findFirst();
    }
    @Override public List<Consulta> listarTodos() { return consultar(BASE + "ORDER BY c.data_hora,c.id", p -> {}); }
    public List<Consulta> listarPorMedico(int id) { return consultar(BASE + "WHERE c.medico_id=? ORDER BY c.data_hora,c.id", p -> p.setInt(1, id)); }
    public List<Consulta> listarPorPaciente(int id) { return consultar(BASE + "WHERE c.paciente_id=? ORDER BY c.data_hora,c.id", p -> p.setInt(1, id)); }
    public List<Consulta> listarPorData(LocalDate data) {
        return consultar(BASE + "WHERE c.data_hora>=? AND c.data_hora<? ORDER BY c.data_hora,c.id", p -> {
            p.setTimestamp(1, Timestamp.valueOf(data.atStartOfDay()));
            p.setTimestamp(2, Timestamp.valueOf(data.plusDays(1).atStartOfDay()));
        });
    }
    public boolean existeHorario(int medicoId, LocalDateTime data, int ignorarId) {
        String sql = "SELECT 1 FROM consultas WHERE medico_id=? AND data_hora=? AND id<>?";
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, medicoId); p.setTimestamp(2, Timestamp.valueOf(data)); p.setInt(3, ignorarId);
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        } catch (SQLException | IOException e) { throw UsuarioDAO.falha(e); }
    }

    private List<Consulta> consultar(String sql, Parametro parametro) {
        List<Consulta> itens = new ArrayList<>();
        try (Connection c = conexoes.abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            parametro.aplicar(p);
            try (ResultSet r = p.executeQuery()) { while (r.next()) itens.add(mapear(r)); }
            return itens;
        } catch (SQLException | IOException e) { throw UsuarioDAO.falha(e); }
    }
    private Consulta mapear(ResultSet r) throws SQLException {
        Timestamp pc = r.getTimestamp("p_criado"), mc = r.getTimestamp("m_criado");
        Paciente paciente = new Paciente(r.getInt("p_id"), r.getString("p_nome"), r.getString("p_email"), r.getString("p_senha"), pc == null ? null : pc.toLocalDateTime(), r.getString("cpf"), r.getString("telefone"));
        Medico medico = new Medico(r.getInt("m_id"), r.getString("m_nome"), r.getString("m_email"), r.getString("m_senha"), mc == null ? null : mc.toLocalDateTime(), r.getString("crm"), r.getString("especialidade"));
        return new Consulta(r.getInt("id"), paciente, medico, r.getTimestamp("data_hora").toLocalDateTime(), StatusConsulta.deValorBanco(r.getString("status")), r.getString("observacoes"));
    }
    @FunctionalInterface private interface Parametro { void aplicar(PreparedStatement p) throws SQLException; }
    private static RuntimeException erroConsulta(SQLException e) {
        if ("23000".equals(e.getSQLState()) || "23505".equals(e.getSQLState()))
            return new RegraNegocioException("O horário do médico já está ocupado ou os usuários da consulta são inválidos.");
        return UsuarioDAO.falha(e);
    }
}
