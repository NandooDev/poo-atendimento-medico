package br.edu.unifacisa.atendimento.dao;

import br.edu.unifacisa.atendimento.db.ConexaoBD;
import br.edu.unifacisa.atendimento.exception.PersistenciaException;
import br.edu.unifacisa.atendimento.exception.RegraNegocioException;
import br.edu.unifacisa.atendimento.model.*;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.sql.*;
import java.util.*;

public class UsuarioDAO implements Dao<Usuario> {
    @FunctionalInterface public interface Conexoes { Connection abrir() throws SQLException, IOException; }
    private final Conexoes conexoes;

    public UsuarioDAO() { this(ConexaoBD::getConnection); }
    public UsuarioDAO(Conexoes conexoes) { this.conexoes = Objects.requireNonNull(conexoes); }

    private Connection abrir() throws SQLException, IOException { return conexoes.abrir(); }

    @Override public void inserir(Usuario usuario) {
        String sql = "INSERT INTO usuarios (nome,email,senha,perfil,crm,especialidade,cpf,telefone) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = abrir(); PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            preencher(p, usuario);
            p.executeUpdate();
            try (ResultSet chaves = p.getGeneratedKeys()) { if (chaves.next()) usuario.setId(chaves.getInt(1)); }
        } catch (SQLException e) { throw erroUsuario(e); }
        catch (IOException e) { throw falha(e); }
    }

    @Override public void atualizar(Usuario usuario) {
        String sql = "UPDATE usuarios SET nome=?,email=?,senha=?,perfil=?,crm=?,especialidade=?,cpf=?,telefone=? WHERE id=?";
        try (Connection c = abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            preencher(p, usuario); p.setInt(9, usuario.getId());
            if (p.executeUpdate() == 0) throw new br.edu.unifacisa.atendimento.exception.RegraNegocioException("Usuário não encontrado.");
        } catch (SQLException e) { throw erroUsuario(e); }
        catch (IOException e) { throw falha(e); }
    }

    private void preencher(PreparedStatement p, Usuario u) throws SQLException {
        p.setString(1, u.getNome()); p.setString(2, u.getEmail());
        String senha = u.getSenha();
        p.setString(3, senha.matches("^\\$2[aby]\\$10\\$[./A-Za-z0-9]{53}$") ? senha : BCrypt.hashpw(senha, BCrypt.gensalt(10)));
        p.setString(4, u.getPerfil().getValorBanco());
        p.setString(5, u instanceof Medico m ? m.getCrm() : null);
        p.setString(6, u instanceof Medico m ? m.getEspecialidade() : null);
        p.setString(7, u instanceof Paciente paciente ? paciente.getCpf() : null);
        p.setString(8, u instanceof Paciente paciente ? paciente.getTelefone() : null);
    }

    @Override public void excluir(int id) {
        try (Connection c = abrir(); PreparedStatement p = c.prepareStatement("DELETE FROM usuarios WHERE id=?")) {
            p.setInt(1, id);
            if (p.executeUpdate() == 0) throw new br.edu.unifacisa.atendimento.exception.RegraNegocioException("Usuário não encontrado.");
        } catch (SQLException e) { throw erroUsuario(e); }
        catch (IOException e) { throw falha(e); }
    }

    @Override public Optional<Usuario> buscarPorId(int id) {
        return buscar("SELECT * FROM usuarios WHERE id=?", p -> p.setInt(1, id));
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        return buscar("SELECT * FROM usuarios WHERE email=?", p -> p.setString(1, email.toLowerCase(Locale.ROOT).trim()));
    }

    private Optional<Usuario> buscar(String sql, Parametro parametro) {
        try (Connection c = abrir(); PreparedStatement p = c.prepareStatement(sql)) {
            parametro.aplicar(p);
            try (ResultSet r = p.executeQuery()) { return r.next() ? Optional.of(mapear(r)) : Optional.empty(); }
        } catch (SQLException | IOException e) { throw falha(e); }
    }

    @Override public List<Usuario> listarTodos() {
        List<Usuario> itens = new ArrayList<>();
        try (Connection c = abrir(); PreparedStatement p = c.prepareStatement("SELECT * FROM usuarios ORDER BY id"); ResultSet r = p.executeQuery()) {
            while (r.next()) itens.add(mapear(r));
            return itens;
        } catch (SQLException | IOException e) { throw falha(e); }
    }

    static Usuario mapear(ResultSet r) throws SQLException {
        Timestamp criado = r.getTimestamp("criado_em");
        var data = criado == null ? null : criado.toLocalDateTime();
        return switch (Perfil.deValorBanco(r.getString("perfil"))) {
            case MEDICO -> new Medico(r.getInt("id"), r.getString("nome"), r.getString("email"), r.getString("senha"), data, r.getString("crm"), r.getString("especialidade"));
            case SECRETARIA -> new Secretaria(r.getInt("id"), r.getString("nome"), r.getString("email"), r.getString("senha"), data);
            case PACIENTE -> new Paciente(r.getInt("id"), r.getString("nome"), r.getString("email"), r.getString("senha"), data, r.getString("cpf"), r.getString("telefone"));
        };
    }

    @FunctionalInterface private interface Parametro { void aplicar(PreparedStatement p) throws SQLException; }
    private static RuntimeException erroUsuario(SQLException e) {
        if ("23000".equals(e.getSQLState()) || "23505".equals(e.getSQLState()))
            return new RegraNegocioException("E-mail ou CPF já cadastrado, ou usuário vinculado a uma consulta.");
        return falha(e);
    }
    static PersistenciaException falha(Exception e) { return new PersistenciaException("Não foi possível acessar os dados. Verifique o banco e tente novamente.", e); }
}
