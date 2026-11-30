package gui;

import java.awt.CardLayout;
import java.awt.Dimension;

import javax.swing.JFrame;
import javax.swing.JPanel;

import app.ServicoVotacao;
import modelo.Eleitor;
import modelo.Urna;

/** Janela única da aplicação: as três telas ficam em cartões (CardLayout) e uma troca a outra. */
public class JanelaPrincipal extends JFrame {
    private static final String IDENTIFICACAO = "identificacao";
    private static final String VOTACAO = "votacao";
    private static final String APURACAO = "apuracao";

    private final CardLayout cartoes = new CardLayout();
    private final JPanel raiz = new JPanel(cartoes);
    private final TelaIdentificacao telaIdentificacao;
    private final TelaVotacao telaVotacao;
    private final TelaApuracao telaApuracao;

    public JanelaPrincipal(ServicoVotacao servico) {
        super("Urna Eletrônica");
        telaIdentificacao = new TelaIdentificacao(this, servico);
        telaVotacao = new TelaVotacao(this, servico);
        telaApuracao = new TelaApuracao(this, servico);

        raiz.add(telaIdentificacao, IDENTIFICACAO);
        raiz.add(telaVotacao, VOTACAO);
        raiz.add(telaApuracao, APURACAO);
        setContentPane(raiz);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(560, 620));
        setSize(600, 680);
        setLocationRelativeTo(null);
    }

    public void mostrarIdentificacao() {
        telaIdentificacao.atualizar();
        cartoes.show(raiz, IDENTIFICACAO);
    }

    public void mostrarVotacao(Urna urna, Eleitor eleitor) {
        telaVotacao.iniciar(urna, eleitor);
        cartoes.show(raiz, VOTACAO);
    }

    public void mostrarApuracao(Urna urna) {
        if (telaApuracao.carregar(urna)) {
            cartoes.show(raiz, APURACAO);
        }
    }
}
