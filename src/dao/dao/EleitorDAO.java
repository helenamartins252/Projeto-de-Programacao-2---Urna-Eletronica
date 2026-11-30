package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import modelo.Candidato;
import modelo.Eleitor;
import modelo.EleitorNaoEncontradoException;

public class EleitorDAO {

    public void inserir(Eleitor eleitor) throws DaoException {
        try (Connection c = Conexao.abrir()) {
            inserir(c, eleitor);
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível gravar o eleitor", e);
        }
    }

    /** Usado também pelo CandidatoDAO, dentro da transação dele. Devolve o id gerado. */
    static long inserir(Connection c, Eleitor eleitor) throws SQLException {
        String sql = "INSERT INTO eleitor (nome, cpf, titulo, ja_votou) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, eleitor.getNome());
            ps.setString(2, Conexao.soDigitos(eleitor.getCpf()));
            ps.setString(3, eleitor.getTituloEleitor());
            ps.setInt(4, eleitor.jaVotou() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /**
     * Busca pelo título ou pelo CPF (com ou sem ponto e traço). Se existe linha em candidato,
     * devolve um Candidato; senão, um Eleitor (o polimorfismo continua valendo).
     */
    public Eleitor buscar(String tituloOuCpf) throws DaoException, EleitorNaoEncontradoException {
        String texto = tituloOuCpf == null ? "" : tituloOuCpf.trim();
        String sql = "SELECT e.nome, e.cpf, e.titulo, e.ja_votou, "
                + "c.numero, c.cargo, c.partido, c.foto "
                + "FROM eleitor e LEFT JOIN candidato c ON c.eleitor_id = e.id "
                + "WHERE e.titulo = ? OR e.cpf = ?";
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, texto);
            ps.setString(2, Conexao.soDigitos(texto));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new EleitorNaoEncontradoException(texto);
                }
                int numero = rs.getInt("numero");
                if (rs.wasNull()) {
                    return new Eleitor(rs.getString("nome"), rs.getString("cpf"),
                            rs.getString("titulo"), rs.getInt("ja_votou") == 1);
                }
                return new Candidato(rs.getString("nome"), rs.getString("cpf"),
                        rs.getString("titulo"), rs.getInt("ja_votou") == 1,
                        numero, rs.getString("cargo"), rs.getString("partido"), rs.getString("foto"));
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível buscar o eleitor", e);
        }
    }
}
