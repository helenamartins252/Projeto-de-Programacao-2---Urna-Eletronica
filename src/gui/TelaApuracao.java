package gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import app.Apuracao;
import app.ServicoVotacao;
import dao.DaoException;
import modelo.Candidato;
import modelo.Urna;

/** Tela 3: votos, porcentagens, brancos, nulos, total, vencedor e botão GERAR BOLETIM. */
public class TelaApuracao extends JPanel {
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final JanelaPrincipal janela;
    private final ServicoVotacao servico;

    private final JLabel lblUrna = new JLabel(" ", SwingConstants.CENTER);
    private final DefaultTableModel modelo = new DefaultTableModel(
            new Object[] {"Candidato", "Votos", "%"}, 0) {
        @Override
        public boolean isCellEditable(int linha, int coluna) {
            return false;
        }
    };
    private final JTable tabela = new JTable(modelo);
    private final JLabel lblVencedor = new JLabel(" ");
    private final JButton btnBoletim = Estilo.botao("GERAR BOLETIM (TXT)", Estilo.AZUL);
    private final JButton btnVoltar = Estilo.botao("VOLTAR", Estilo.CINZA);

    private Urna urna;

    public TelaApuracao(JanelaPrincipal janela, ServicoVotacao servico) {
        this.janela = janela;
        this.servico = servico;
        setBackground(Estilo.FUNDO);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JPanel topo = new JPanel(new GridLayout(2, 1));
        topo.setOpaque(false);
        topo.add(Estilo.titulo("Apuração"));
        lblUrna.setFont(Estilo.NORMAL);
        lblUrna.setForeground(Estilo.CINZA);
        topo.add(lblUrna);
        add(topo, BorderLayout.NORTH);

        tabela.setFont(Estilo.NORMAL);
        tabela.setRowHeight(28);
        tabela.getTableHeader().setFont(Estilo.NEGRITO);
        tabela.setFillsViewportHeight(true);
        tabela.setEnabled(false);
        tabela.getColumnModel().getColumn(0).setPreferredWidth(300);
        tabela.getColumnModel().getColumn(0).setCellRenderer(renderer(SwingConstants.LEFT));
        tabela.getColumnModel().getColumn(1).setCellRenderer(renderer(SwingConstants.RIGHT));
        tabela.getColumnModel().getColumn(2).setCellRenderer(renderer(SwingConstants.RIGHT));
        add(new JScrollPane(tabela), BorderLayout.CENTER);

        JPanel rodape = new JPanel(new GridLayout(3, 1, 0, 10));
        rodape.setOpaque(false);
        lblVencedor.setFont(Estilo.NEGRITO);
        lblVencedor.setHorizontalAlignment(SwingConstants.CENTER);
        rodape.add(lblVencedor);
        rodape.add(btnBoletim);
        rodape.add(btnVoltar);
        add(rodape, BorderLayout.SOUTH);

        btnBoletim.addActionListener(e -> gerarBoletim());
        btnVoltar.addActionListener(e -> janela.mostrarIdentificacao());
    }

    /** Carrega a apuração do banco. Devolve false (e avisa) se não foi possível. */
    public boolean carregar(Urna urna) {
        this.urna = urna;
        try {
            Apuracao ap = servico.apurar(urna.getId());
            lblUrna.setText("Urna da seção " + urna.getSecao() + "  -  votação encerrada");
            modelo.setRowCount(0);
            for (Apuracao.Linha l : ap.getLinhas()) {
                Candidato c = l.candidato();
                modelo.addRow(new Object[] {
                    c.getNome() + " (" + c.getNumero() + ") - " + c.getPartido(),
                    l.votos(), pct(l.percentual())});
            }
            modelo.addRow(new Object[] {"Brancos", ap.getBrancos(), pct(ap.getPercentualBrancos())});
            modelo.addRow(new Object[] {"Nulos", ap.getNulos(), pct(ap.getPercentualNulos())});
            modelo.addRow(new Object[] {"Total", ap.getTotal(), ap.getTotal() == 0 ? pct(0) : pct(100)});
            lblVencedor.setText(textoVencedor(ap));
            btnBoletim.setEnabled(urna.isEncerrada());   // só com a urna encerrada
            return true;
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /** Células alinhadas; as três últimas linhas (brancos, nulos e total) ficam em negrito. */
    private static DefaultTableCellRenderer renderer(int alinhamento) {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s,
                    boolean f, int linha, int coluna) {
                Component c = super.getTableCellRendererComponent(t, v, s, f, linha, coluna);
                c.setFont(linha >= t.getRowCount() - 3 ? Estilo.NEGRITO : Estilo.NORMAL);
                return c;
            }
        };
        r.setHorizontalAlignment(alinhamento);
        return r;
    }

    private static String pct(double valor) {
        return String.format(PT_BR, "%.2f%%", valor);
    }

    private static String textoVencedor(Apuracao ap) {
        List<Candidato> vencedores = ap.getVencedores();
        if (vencedores.isEmpty()) {
            return "Vencedor: nenhum (não houve voto válido)";
        }
        if (ap.houveEmpate()) {
            StringBuilder sb = new StringBuilder("EMPATE entre: ");
            for (int i = 0; i < vencedores.size(); i++) {
                sb.append(i > 0 ? ", " : "").append(vencedores.get(i).getNome());
            }
            return sb.toString();
        }
        Candidato v = vencedores.get(0);
        return "Vencedor: " + v.getNome() + " (" + v.getNumero() + ") - " + v.getPartido();
    }

    private void gerarBoletim() {
        try {
            Path arquivo = servico.gerarBoletim(urna.getId());
            JOptionPane.showMessageDialog(this, "Boletim gerado em:\n" + arquivo,
                    "Boletim de urna", JOptionPane.INFORMATION_MESSAGE);
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }
}
