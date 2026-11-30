package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import modelo.Candidato;
import modelo.Eleitor;
import modelo.EleitorJaVotouException;
import modelo.TipoVoto;
import modelo.Urna;
import modelo.UrnaEncerradaException;
import modelo.Voto;

public class VotoDAO {

    /**
     * RN.5: grava o voto e marca ja_votou = 1 numa só transação (commit se tudo der certo,
     * rollback se qualquer passo falhar). RN.2: o INSERT do voto não leva nenhum dado do eleitor;
     * o título só é usado no UPDATE que marca ja_votou.
     */
    public void gravar(Urna urna, Voto voto, Eleitor eleitor)
            throws DaoException, EleitorJaVotouException, UrnaEncerradaException {
        try (Connection c = Conexao.abrir()) {
            c.setAutoCommit(false);
            boolean ok = false;
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT encerrada FROM urna WHERE id = ?")) {
                    ps.setInt(1, urna.getId());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new DaoException("Urna " + urna.getId() + " não encontrada.");
                        }
                        if (rs.getInt(1) == 1) {
                            throw new UrnaEncerradaException(urna.getSecao());   // RN.3
                        }
                    }
                }

                int linhas;
                if (voto.getTipo() == TipoVoto.VALIDO) {
                    // RN.6: só grava se o candidato estiver em urna_candidato daquela urna
                    String sql = "INSERT INTO voto (urna_id, tipo, candidato_id) "
                            + "SELECT uc.urna_id, 'VALIDO', cand.id "
                            + "FROM urna_candidato uc JOIN candidato cand ON cand.id = uc.candidato_id "
                            + "JOIN urna u ON u.id = uc.urna_id "
                            + "WHERE uc.urna_id = ? AND cand.numero = ? AND u.encerrada = 0";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setInt(1, urna.getId());
                        ps.setInt(2, voto.getCandidato().getNumero());
                        linhas = ps.executeUpdate();
                    }
                } else {
                    String sql = "INSERT INTO voto (urna_id, tipo, candidato_id) "
                            + "SELECT id, ?, NULL FROM urna WHERE id = ? AND encerrada = 0";
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setString(1, voto.getTipo().name());
                        ps.setInt(2, urna.getId());
                        linhas = ps.executeUpdate();
                    }
                }
                if (linhas != 1) {
                    throw new DaoException("O voto não foi gravado: a urna está encerrada "
                            + "ou o candidato não pertence a ela.");
                }

                // RN.1: se o eleitor já votou, nenhuma linha muda e a transação é desfeita
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE eleitor SET ja_votou = 1 WHERE titulo = ? AND ja_votou = 0")) {
                    ps.setString(1, eleitor.getTituloEleitor());
                    if (ps.executeUpdate() != 1) {
                        throw new EleitorJaVotouException(eleitor.getNome());
                    }
                }
                c.commit();
                ok = true;
            } finally {
                if (!ok) {
                    c.rollback();
                }
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível gravar o voto", e);
        }
    }

    /** Votos válidos de cada candidato da urna, contados com COUNT e GROUP BY. */
    public Map<Candidato, Integer> contarPorCandidato(Urna urna) throws DaoException {
        String sql = "SELECT c.numero, COUNT(v.id) AS total "
                + "FROM urna_candidato uc JOIN candidato c ON c.id = uc.candidato_id "
                + "LEFT JOIN voto v ON v.candidato_id = c.id AND v.urna_id = uc.urna_id "
                + "WHERE uc.urna_id = ? GROUP BY c.numero";
        Map<Integer, Integer> porNumero = new HashMap<>();
        try (Connection c = Conexao.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, urna.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    porNumero.put(rs.getInt("numero"), rs.getInt("total"));
                }
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível contar os votos", e);
        }
        Map<Candidato, Integer> resultado = new LinkedHashMap<>();
        for (Candidato cand : urna.getCandidatos()) {
            resultado.put(cand, porNumero.getOrDefault(cand.getNumero(), 0));
        }
        return resultado;
    }

    public int contarBrancos(int urnaId) throws DaoException {
        return contarTipo(urnaId, "BRANCO");
    }

    public int contarNulos(int urnaId) throws DaoException {
        return contarTipo(urnaId, "NULO");
    }

    public int contarTotal(int urnaId) throws DaoException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM voto WHERE urna_id = ?")) {
            ps.setInt(1, urnaId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível contar os votos", e);
        }
    }

    private int contarTipo(int urnaId, String tipo) throws DaoException {
        try (Connection c = Conexao.abrir();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT COUNT(*) FROM voto WHERE urna_id = ? AND tipo = ?")) {
            ps.setInt(1, urnaId);
            ps.setString(2, tipo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw Conexao.traduzir("Não foi possível contar os votos", e);
        }
    }
}
