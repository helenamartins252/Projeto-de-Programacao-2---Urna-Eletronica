package gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import app.ServicoVotacao;
import dao.DaoException;
import modelo.Eleitor;
import modelo.EleitorJaVotouException;
import modelo.EleitorNaoEncontradoException;
import modelo.Urna;
import modelo.UrnaEncerradaException;

/** Tela 1: o eleitor digita o título ou o CPF; o mesário encerra a votação por aqui. */
public class TelaIdentificacao extends JPanel {
    private final JanelaPrincipal janela;
    private final ServicoVotacao servico;

    private final JComboBox<Urna> comboUrna = new JComboBox<>();
    private final JLabel lblSituacao = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField txtIdentificacao = new JTextField(18);
    private final JButton btnEntrar = Estilo.botao("ENTRAR", Estilo.AZUL);
    private final JButton btnEncerrar = Estilo.botao("ENCERRAR VOTAÇÃO", Estilo.VERMELHO);
    private final JButton btnApuracao = Estilo.botao("VER APURAÇÃO", Estilo.LARANJA);

    public TelaIdentificacao(JanelaPrincipal janela, ServicoVotacao servico) {
        this.janela = janela;
        this.servico = servico;
        setBackground(Estilo.FUNDO);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        add(Estilo.titulo("Identifique-se para votar"), BorderLayout.NORTH);
        add(montarCentro(), BorderLayout.CENTER);
        add(montarMesario(), BorderLayout.SOUTH);

        comboUrna.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list,
                    Object valor, int indice, boolean selecionado, boolean foco) {
                String texto = valor instanceof Urna u ? "Seção " + u.getSecao() : "";
                return super.getListCellRendererComponent(list, texto, indice, selecionado, foco);
            }
        });
        comboUrna.addActionListener(e -> atualizarSituacao());
        btnEntrar.addActionListener(e -> entrar());
        txtIdentificacao.addActionListener(e -> entrar());   // tecla Enter
        btnEncerrar.addActionListener(e -> encerrar());
        btnApuracao.addActionListener(e -> verApuracao());
    }

    private JPanel montarCentro() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(8, 0, 8, 0);

        JLabel lblUrna = new JLabel("Urna:");
        lblUrna.setFont(Estilo.NEGRITO);
        comboUrna.setFont(Estilo.NORMAL);
        lblSituacao.setFont(Estilo.NEGRITO);

        JLabel lblId = new JLabel("Título de eleitor / CPF:");
        lblId.setFont(Estilo.NEGRITO);
        txtIdentificacao.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 20));
        txtIdentificacao.setHorizontalAlignment(SwingConstants.CENTER);
        txtIdentificacao.setPreferredSize(new Dimension(300, 44));

        g.gridy = 0;
        p.add(lblUrna, g);
        g.gridy = 1;
        p.add(comboUrna, g);
        g.gridy = 2;
        p.add(lblSituacao, g);
        g.gridy = 3;
        g.insets = new Insets(26, 0, 8, 0);
        p.add(lblId, g);
        g.gridy = 4;
        g.insets = new Insets(8, 0, 8, 0);
        p.add(txtIdentificacao, g);
        g.gridy = 5;
        g.insets = new Insets(18, 60, 8, 60);
        p.add(btnEntrar, g);
        return p;
    }

    private JPanel montarMesario() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        g.insets = new Insets(6, 0, 6, 0);

        JLabel lbl = new JLabel("Área do mesário", SwingConstants.CENTER);
        lbl.setFont(Estilo.NEGRITO);
        lbl.setForeground(Estilo.CINZA);

        g.gridy = 0;
        p.add(new JSeparator(), g);
        g.gridy = 1;
        p.add(lbl, g);
        g.gridy = 2;
        p.add(btnEncerrar, g);
        g.gridy = 3;
        p.add(btnApuracao, g);
        return p;
    }

    /** Recarrega as urnas do banco (mantém a urna escolhida) e limpa o campo. */
    public void atualizar() {
        int escolhida = comboUrna.getSelectedItem() instanceof Urna u ? u.getId() : -1;
        try {
            List<Urna> urnas = servico.listarUrnas();
            comboUrna.removeAllItems();
            Urna selecionar = null;
            for (Urna u : urnas) {
                comboUrna.addItem(u);
                if (u.getId() == escolhida) {
                    selecionar = u;
                }
            }
            if (selecionar != null) {
                comboUrna.setSelectedItem(selecionar);
            }
        } catch (DaoException e) {
            erro(e.getMessage());
        }
        txtIdentificacao.setText("");
        atualizarSituacao();
        txtIdentificacao.requestFocusInWindow();
    }

    private void atualizarSituacao() {
        Urna u = urnaEscolhida();
        boolean temUrna = u != null;
        boolean encerrada = temUrna && u.isEncerrada();
        if (!temUrna) {
            lblSituacao.setText("Nenhuma urna cadastrada.");
            lblSituacao.setForeground(Estilo.VERMELHO);
        } else if (encerrada) {
            lblSituacao.setText("Votação ENCERRADA");
            lblSituacao.setForeground(Estilo.VERMELHO);
        } else {
            lblSituacao.setText("Votação ABERTA");
            lblSituacao.setForeground(Estilo.VERDE);
        }
        btnEntrar.setEnabled(temUrna && !encerrada);
        btnEncerrar.setEnabled(temUrna && !encerrada);
        btnApuracao.setEnabled(encerrada);
    }

    private Urna urnaEscolhida() {
        return comboUrna.getSelectedItem() instanceof Urna u ? u : null;
    }

    private void entrar() {
        Urna urna = urnaEscolhida();
        if (urna == null || urna.isEncerrada()) {
            return;
        }
        String texto = txtIdentificacao.getText().trim();
        if (texto.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Digite o título de eleitor ou o CPF.",
                    "Atenção", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Eleitor eleitor = servico.identificar(urna.getId(), texto);
            janela.mostrarVotacao(servico.buscarUrna(urna.getId()), eleitor);
        } catch (EleitorNaoEncontradoException | EleitorJaVotouException | UrnaEncerradaException e) {
            erro(e.getMessage());
            atualizar();
        } catch (DaoException e) {
            erro("Erro no banco de dados: " + e.getMessage());
        }
    }

    private void encerrar() {
        Urna urna = urnaEscolhida();
        if (urna == null || urna.isEncerrada()) {
            return;
        }
        int resposta = JOptionPane.showConfirmDialog(this,
                "Encerrar a votação da urna da seção " + urna.getSecao() + "?\n"
                        + "Depois disso nenhum voto será aceito.",
                "Confirmar encerramento", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (resposta != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            servico.encerrar(urna.getId());
            janela.mostrarApuracao(servico.buscarUrna(urna.getId()));
        } catch (DaoException e) {
            erro("Erro no banco de dados: " + e.getMessage());
        }
    }

    private void verApuracao() {
        Urna urna = urnaEscolhida();
        if (urna == null) {
            return;
        }
        try {
            janela.mostrarApuracao(servico.buscarUrna(urna.getId()));
        } catch (DaoException e) {
            erro("Erro no banco de dados: " + e.getMessage());
        }
    }

    private void erro(String mensagem) {
        JOptionPane.showMessageDialog(this, mensagem, "Erro", JOptionPane.ERROR_MESSAGE);
    }
}
