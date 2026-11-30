package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import modelo.Candidato;

public class CandidatoDAO {

    static final String SELECT_CANDIDATO = "SELECT e.nome, e.cpf, e.titulo, e.ja_votou, "
            + "c.numero, c.cargo, c.partido, c.foto "
            + "FROM candidato c JOIN eleitor e ON e.id = c.eleitor_id ";

    /** Todo candidato é eleitor: grava em eleitor e em candidato na mesma transação. */
    public void inserir(Candidato candidato) throws DaoException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                long eleitorId = EleitorDAO.inserir(c, candidato);
                String sql = "INSERT INTO candidato (eleitor_id, numero, cargo, partido, foto) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setLong(1, eleitorId);
                    ps.setInt(2, candidato.getNumero());
                    ps.setString(3, candidato.getCargo());
                    ps.setString(4, candidato.getPartido());
                    ps.setString(5, candidato.getFoto());
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();   // se o número se repetir, o eleitor também não fica gravado
                throw e;
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível gravar o candidato", e);
        }
    }

    /** Devolve o candidato do número ou null se não existir. */
    public Candidato buscarPorNumero(int numero) throws DaoException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT_CANDIDATO + "WHERE c.numero = ?")) {
            ps.setInt(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível buscar o candidato", e);
        }
    }

    public List<Candidato> listar() throws DaoException {
        List<Candidato> lista = new ArrayList<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(SELECT_CANDIDATO + "ORDER BY c.numero");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível listar os candidatos", e);
        }
    }

    static Candidato montar(ResultSet rs) throws SQLException {
        return new Candidato(rs.getString("nome"), rs.getString("cpf"), rs.getString("titulo"),
                rs.getInt("ja_votou") == 1, rs.getInt("numero"), rs.getString("cargo"),
                rs.getString("partido"), rs.getString("foto"));
    }
}
