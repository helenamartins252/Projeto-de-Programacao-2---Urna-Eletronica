package app;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dao.BoletimDAO;
import dao.Conexao;
import dao.DaoException;
import dao.EleitorDAO;
import dao.UrnaDAO;
import dao.VotoDAO;
import modelo.Candidato;
import modelo.Eleitor;
import modelo.EleitorJaVotouException;
import modelo.EleitorNaoEncontradoException;
import modelo.TipoVoto;
import modelo.Urna;
import modelo.UrnaEncerradaException;
import modelo.Voto;

/**
 * Ponte entre as telas e o resto do sistema: junta o modelo (regras) e os DAOs (banco).
 * As telas só falam com esta classe e não sabem nada de SQL.
 */
public class ServicoVotacao {

    private final EleitorDAO eleitorDAO = new EleitorDAO();
    private final UrnaDAO urnaDAO = new UrnaDAO();
    private final VotoDAO votoDAO = new VotoDAO();
    private final BoletimDAO boletimDAO = new BoletimDAO();

    /** Cria o banco na primeira execução e carrega os dados de exemplo (sem duplicar). */
    public void iniciar() throws DaoException {
        Conexao.criarTabelas();
        DadosIniciais.carregar();
    }

    public List<Urna> listarUrnas() throws DaoException {
        return urnaDAO.listar();
    }

    public Urna buscarUrna(int urnaId) throws DaoException {
        return urnaDAO.buscar(urnaId);
    }

    /** Confere se o eleitor pode votar nesta urna: cadastrado, ainda não votou e urna aberta. */
    public Eleitor identificar(int urnaId, String tituloOuCpf)
            throws DaoException, EleitorNaoEncontradoException,
            EleitorJaVotouException, UrnaEncerradaException {
        Urna urna = urnaDAO.buscar(urnaId);
        Eleitor eleitor = eleitorDAO.buscar(tituloOuCpf);
        if (urna.isEncerrada()) {
            throw new UrnaEncerradaException(urna.getSecao());
        }
        if (eleitor.jaVotou()) {
            throw new EleitorJaVotouException(eleitor.getNome());
        }
        return eleitor;
    }

    /**
     * Registra o voto. numero == null significa voto em branco; um número que não existe na urna
     * vira voto nulo. Objetos relidos do banco a cada voto: se a gravação falhar, o banco continua
     * consistente. O voto é criado pelo modelo e gravado junto com o ja_votou (RN.5).
     */
    public TipoVoto votar(int urnaId, String tituloEleitor, Integer numero)
            throws DaoException, EleitorNaoEncontradoException, EleitorJaVotouException,
            UrnaEncerradaException {
        Urna urna = urnaDAO.buscar(urnaId);
        Eleitor eleitor = eleitorDAO.buscar(tituloEleitor);

        TipoVoto tipo;
        if (numero == null) {
            eleitor.votarBranco(urna);
            tipo = TipoVoto.BRANCO;
        } else {
            tipo = eleitor.votar(urna, numero);
        }
        List<Voto> votos = urna.getVotos();
        Voto voto = votos.get(votos.size() - 1);   // o voto que a urna acabou de criar
        votoDAO.gravar(urna, voto, eleitor);
        return tipo;
    }

    public void encerrar(int urnaId) throws DaoException {
        urnaDAO.encerrar(urnaId);
    }

    /** Apuração só com a urna encerrada. Os números vêm do banco (COUNT e GROUP BY). */
    public Apuracao apurar(int urnaId) throws DaoException {
        Urna urna = urnaDAO.buscar(urnaId);
        if (!urna.isEncerrada()) {
            throw new DaoException("A apuração só fica disponível com a urna encerrada.");
        }
        int total = votoDAO.contarTotal(urnaId);
        List<Apuracao.Linha> linhas = new ArrayList<>();
        for (Map.Entry<Candidato, Integer> e : votoDAO.contarPorCandidato(urna).entrySet()) {
            linhas.add(new Apuracao.Linha(e.getKey(), e.getValue(),
                    Apuracao.percentual(e.getValue(), total)));
        }
        return new Apuracao(linhas, votoDAO.contarBrancos(urnaId), votoDAO.contarNulos(urnaId), total);
    }

    public Path gerarBoletim(int urnaId) throws DaoException {
        return boletimDAO.gerar(urnaDAO.buscar(urnaId));
    }
}
