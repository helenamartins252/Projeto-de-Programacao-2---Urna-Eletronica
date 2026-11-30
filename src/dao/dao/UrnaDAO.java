package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import modelo.Candidato;
import modelo.Urna;

public class UrnaDAO {

    /** Grava a urna e as linhas de urna_candidato na mesma transação. Devolve o id da urna. */
    public int inserir(String secao, List<Candidato> candidatos) throws DaoException {
        if (secao == null || secao.isBlank()) {
            throw new DaoException("A seção da urna não pode ficar vazia.");
        }
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            try {
                int urnaId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO urna (secao) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, secao.trim());
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        rs.next();
                        urnaId = rs.getInt(1);
                    }
                }
                String sql = "INSERT INTO urna_candidato (urna_id, candidato_id) "
                        + "SELECT ?, id FROM candidato WHERE numero = ?";
                for (Candidato cand : candidatos) {
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setInt(1, urnaId);
                        ps.setInt(2, cand.getNumero());
                        if (ps.executeUpdate() != 1) {
                            c.rollback();
                            throw new DaoException("O candidato " + cand.getNumero()
                                    + " não está cadastrado.");
                        }
                    }
                }
                c.commit();
                return urnaId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível gravar a urna", e);
        }
    }

    /** Devolve a urna com o estado "encerrada" e só os candidatos ligados a ela (sem os votos). */
    public Urna buscar(int id) throws DaoException {
        try (Connection c = Conexao.abrir()) {
            String secao;
            boolean encerrada;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT secao, encerrada FROM urna WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new DaoException("Urna " + id + " não encontrada.");
                    }
                    secao = rs.getString("secao");
                    encerrada = rs.getInt("encerrada") == 1;
                }
            }
            List<Candidato> candidatos = new ArrayList<>();
            String sql = CandidatoDAO.SELECT_CANDIDATO
                    + "JOIN urna_candidato uc ON uc.candidato_id = c.id "
                    + "WHERE uc.urna_id = ? ORDER BY c.numero";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        candidatos.add(CandidatoDAO.montar(rs));
                    }
                }
            }
            return new Urna(id, secao, candidatos, encerrada);
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível buscar a urna", e);
        }
    }

    public List<Urna> listar() throws DaoException {
        List<Integer> ids = new ArrayList<>();
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT id FROM urna ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível listar as urnas", e);
        }
        List<Urna> urnas = new ArrayList<>();
        for (int id : ids) {
            urnas.add(buscar(id));
        }
        return urnas;
    }

    /** O encerramento fica gravado: continua valendo depois de fechar e abrir o programa. */
    public void encerrar(int id) throws DaoException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE urna SET encerrada = 1 WHERE id = ?")) {
            ps.setInt(1, id);
            if (ps.executeUpdate() != 1) {
                throw new DaoException("Urna " + id + " não encontrada.");
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível encerrar a urna", e);
        }
    }
}
