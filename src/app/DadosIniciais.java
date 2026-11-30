package app;

import java.util.ArrayList;
import java.util.List;

import dao.CandidatoDAO;
import dao.DaoException;
import dao.EleitorDAO;
import dao.UrnaDAO;
import modelo.Candidato;
import modelo.Eleitor;

/** Dados de exemplo para demonstração. Não duplica se já foram carregados. */
public final class DadosIniciais {

    private DadosIniciais() {
    }

    /** Devolve true se carregou agora e false se o banco já tinha os dados. */
    public static boolean carregar() throws DaoException {
        CandidatoDAO candidatoDAO = new CandidatoDAO();
        if (!candidatoDAO.listar().isEmpty()) {
            return false;
        }
        Candidato ana = new Candidato("Ana Souza", "111.111.111-11", "1001", 10, "Prefeito", "Partido X", "ana.png");
        Candidato bruno = new Candidato("Bruno Lima", "222.222.222-22", "1002", 20, "Prefeito", "Partido Y", "bruno.png");
        Candidato carla = new Candidato("Carla Dias", "333.333.333-33", "1003", 30, "Prefeito", "Partido Z", "carla.png");
        List<Candidato> candidatos = new ArrayList<>();
        candidatos.add(ana);
        candidatos.add(bruno);
        candidatos.add(carla);
        for (Candidato c : candidatos) {
            candidatoDAO.inserir(c);
        }

        EleitorDAO eleitorDAO = new EleitorDAO();
        eleitorDAO.inserir(new Eleitor("Diego Alves", "444.444.444-44", "2001"));
        eleitorDAO.inserir(new Eleitor("Elisa Rocha", "555.555.555-55", "2002"));
        eleitorDAO.inserir(new Eleitor("Fábio Costa", "666.666.666-66", "2003"));
        eleitorDAO.inserir(new Eleitor("Gabriela Nunes", "777.777.777-77", "2004"));

        new UrnaDAO().inserir("001", candidatos);
        return true;
    }
}
