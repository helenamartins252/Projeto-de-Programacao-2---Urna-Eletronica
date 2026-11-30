package dao;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import modelo.Candidato;
import modelo.Urna;

/** Gera o boletim de urna em TXT (UTF-8). Os números vêm de consultas ao banco. */
public class BoletimDAO {

    /** Só funciona com a urna encerrada. Devolve o caminho do arquivo boletim_urna_&lt;id&gt;.txt. */
    public Path gerar(Urna urna) throws DaoException {
        UrnaDAO urnaDAO = new UrnaDAO();
        VotoDAO votoDAO = new VotoDAO();

        Urna atual = urnaDAO.buscar(urna.getId());   // estado gravado no banco
        if (!atual.isEncerrada()) {
            throw new DaoException("O boletim só pode ser gerado com a urna encerrada.");
        }

        Map<Candidato, Integer> porCandidato = votoDAO.contarPorCandidato(atual);
        int brancos = votoDAO.contarBrancos(atual.getId());
        int nulos = votoDAO.contarNulos(atual.getId());
        int total = votoDAO.contarTotal(atual.getId());

        StringBuilder sb = new StringBuilder();
        sb.append("BOLETIM DE URNA\n");
        sb.append("========================================\n");
        sb.append("Urna: ").append(atual.getId()).append(" - Seção ").append(atual.getSecao()).append('\n');
        sb.append("Data e hora: ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")))
                .append('\n');
        sb.append("Situação: ENCERRADA\n");
        sb.append("----------------------------------------\n");
        sb.append("VOTOS POR CANDIDATO\n");
        for (Map.Entry<Candidato, Integer> e : porCandidato.entrySet()) {
            Candidato c = e.getKey();
            sb.append(String.format("%d - %s (%s, %s): %d%n", c.getNumero(), c.getNome(),
                    c.getPartido(), c.getCargo(), e.getValue()));
        }
        sb.append("----------------------------------------\n");
        sb.append("Votos em branco: ").append(brancos).append('\n');
        sb.append("Votos nulos: ").append(nulos).append('\n');
        sb.append("TOTAL GERAL: ").append(total).append('\n');

        Path arquivo = Paths.get("boletim_urna_" + atual.getId() + ".txt");
        try {
            Files.writeString(arquivo, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DaoException("Não foi possível gravar o boletim: " + e.getMessage(), e);
        }
        return arquivo.toAbsolutePath();
    }
}
