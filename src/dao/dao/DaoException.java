package dao;

/** Erro de persistência. Esconde a SQLException: quem chama não precisa saber de SQL. */
public class DaoException extends Exception {
    public DaoException(String mensagem) {
        super(mensagem);
    }

    public DaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
