package app;

import java.util.ArrayList;
import java.util.List;

import modelo.Candidato;

/** Resultado da apuração de uma urna encerrada (números vindos do banco). */
public class Apuracao {

    public record Linha(Candidato candidato, int votos, double percentual) {
    }

    private final List<Linha> linhas;
    private final int brancos;
    private final int nulos;
    private final int total;
    private final double percentualBrancos;
    private final double percentualNulos;

    Apuracao(List<Linha> linhas, int brancos, int nulos, int total) {
        this.linhas = linhas;
        this.brancos = brancos;
        this.nulos = nulos;
        this.total = total;
        this.percentualBrancos = percentual(brancos, total);
        this.percentualNulos = percentual(nulos, total);
    }

    /** Porcentagem sobre o total de votos, incluindo brancos e nulos (RF.7). */
    static double percentual(int parte, int total) {
        return total == 0 ? 0.0 : parte * 100.0 / total;
    }

    public List<Linha> getLinhas() {
        return linhas;
    }

    public int getBrancos() {
        return brancos;
    }

    public int getNulos() {
        return nulos;
    }

    public int getTotal() {
        return total;
    }

    public double getPercentualBrancos() {
        return percentualBrancos;
    }

    public double getPercentualNulos() {
        return percentualNulos;
    }

    /** Candidatos com mais votos. Vazio se ninguém recebeu voto válido; mais de um se houve empate. */
    public List<Candidato> getVencedores() {
        int maior = 0;
        for (Linha l : linhas) {
            maior = Math.max(maior, l.votos());
        }
        List<Candidato> vencedores = new ArrayList<>();
        if (maior > 0) {
            for (Linha l : linhas) {
                if (l.votos() == maior) {
                    vencedores.add(l.candidato());
                }
            }
        }
        return vencedores;
    }

    public boolean houveEmpate() {
        return getVencedores().size() > 1;
    }
}
