package dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Abre a conexão com o SQLite (JDBC) e cria as tabelas na primeira execução. */
public final class Conexao {
    private static String url = "jdbc:sqlite:urna.db";

    private Conexao() {
    }

    /** Usado pelos testes para apontar para um arquivo temporário. */
    public static void setUrl(String novaUrl) {
        url = novaUrl;
    }

    /** Uma conexão por operação, com as chaves estrangeiras ligadas (no SQLite vêm desligadas). */
    public static Connection abrir() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    /** CREATE TABLE IF NOT EXISTS: na primeira execução cria o urna.db; nas outras não recria nada. */
    public static void criarTabelas() throws DaoException {
        try (Connection c = abrir(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS eleitor ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "nome TEXT NOT NULL, "
                    + "cpf TEXT NOT NULL UNIQUE, "
                    + "titulo TEXT NOT NULL UNIQUE, "
                    + "ja_votou INTEGER NOT NULL DEFAULT 0 CHECK (ja_votou IN (0, 1)))");
            s.execute("CREATE TABLE IF NOT EXISTS candidato ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "eleitor_id INTEGER NOT NULL UNIQUE REFERENCES eleitor(id), "
                    + "numero INTEGER NOT NULL UNIQUE, "
                    + "cargo TEXT NOT NULL, "
                    + "partido TEXT NOT NULL, "
                    + "foto TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS urna ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "secao TEXT NOT NULL, "
                    + "encerrada INTEGER NOT NULL DEFAULT 0 CHECK (encerrada IN (0, 1)))");
            s.execute("CREATE TABLE IF NOT EXISTS urna_candidato ("
                    + "urna_id INTEGER NOT NULL REFERENCES urna(id), "
                    + "candidato_id INTEGER NOT NULL REFERENCES candidato(id), "
                    + "PRIMARY KEY (urna_id, candidato_id))");
            // RN.2: a tabela voto NÃO tem nenhuma coluna ligada ao eleitor.
            s.execute("CREATE TABLE IF NOT EXISTS voto ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "urna_id INTEGER NOT NULL REFERENCES urna(id), "
                    + "tipo TEXT NOT NULL CHECK (tipo IN ('VALIDO', 'BRANCO', 'NULO')), "
                    + "candidato_id INTEGER REFERENCES candidato(id), "
                    + "CHECK ((tipo = 'VALIDO' AND candidato_id IS NOT NULL) "
                    + "OR (tipo <> 'VALIDO' AND candidato_id IS NULL)))");
        } catch (SQLException e) {
            throw traduzir("Não foi possível criar o banco de dados", e);
        }
    }

    /** Troca a mensagem técnica do SQLite por uma mensagem clara em português. */
    static DaoException traduzir(String contexto, SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        if (m.contains("eleitor.cpf")) {
            return new DaoException("Já existe um eleitor cadastrado com esse CPF.", e);
        }
        if (m.contains("eleitor.titulo")) {
            return new DaoException("Já existe um eleitor cadastrado com esse título de eleitor.", e);
        }
        if (m.contains("candidato.numero")) {
            return new DaoException("Já existe um candidato cadastrado com esse número.", e);
        }
        return new DaoException(contexto + ": " + m, e);
    }

    /** O CPF é gravado e buscado só com números (aceita ponto e traço na digitação). */
    static String soDigitos(String texto) {
        return texto == null ? "" : texto.replaceAll("\\D", "");
    }
}
