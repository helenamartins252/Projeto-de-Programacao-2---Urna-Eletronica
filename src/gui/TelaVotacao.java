package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.io.File;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import app.ServicoVotacao;
import dao.DaoException;
import modelo.Candidato;
import modelo.Eleitor;
import modelo.EleitorJaVotouException;
import modelo.EleitorNaoEncontradoException;
import modelo.TipoVoto;
import modelo.Urna;
import modelo.UrnaEncerradaException;

/** Tela 2: número do candidato, foto/nome/partido na tela e botões BRANCO, CORRIGE e CONFIRMA. */
public class TelaVotacao extends JPanel {
    private static final int MAX_DIGITOS = 6;

    private final JanelaPrincipal janela;
    private final ServicoVotacao servico;

    private final JLabel lblUrna = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField txtNumero = new JTextField(6);
    private final JLabel lblFoto = new JLabel("", SwingConstants.CENTER);
    private final JLabel lblNome = new JLabel(" ");
    private final JLabel lblPartido = new JLabel(" ");
    private final JLabel lblCargo = new JLabel(" ");
    private final JLabel lblAviso = new JLabel(" ", SwingConstants.CENTER);

    private Urna urna;
    private Eleitor eleitor;

    public TelaVotacao(JanelaPrincipal janela, ServicoVotacao servico) {
        this.janela = janela;
        this.servico = servico;
        setBackground(Estilo.FUNDO);
        setLayout(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JPanel topo = new JPanel(new GridLayout(2, 1));
        topo.setOpaque(false);
        topo.add(Estilo.titulo("Votação"));
        lblUrna.setFont(Estilo.NORMAL);
        lblUrna.setForeground(Estilo.CINZA);
        topo.add(lblUrna);
        add(topo, BorderLayout.NORTH);

        add(montarCentro(), BorderLayout.CENTER);
        add(montarBotoes(), BorderLayout.SOUTH);

        // o campo só aceita dígitos
        ((AbstractDocument) txtNumero.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String texto, AttributeSet a)
                    throws BadLocationException {
                replace(fb, offset, 0, texto, a);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int tam, String texto, AttributeSet a)
                    throws BadLocationException {
                String novo = texto == null ? "" : texto.replaceAll("\\D", "");
                int restante = MAX_DIGITOS - (fb.getDocument().getLength() - tam);
                if (novo.length() > restante) {
                    novo = novo.substring(0, Math.max(restante, 0));
                }
                super.replace(fb, offset, tam, novo, a);
            }
        });
        txtNumero.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                mostrarCandidato();
            }

            public void removeUpdate(DocumentEvent e) {
                mostrarCandidato();
            }

            public void changedUpdate(DocumentEvent e) {
                mostrarCandidato();
            }
        });
        txtNumero.addActionListener(e -> confirmar());   // tecla Enter = CONFIRMA
    }

    private JPanel montarCentro() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);

        JPanel linhaNumero = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        linhaNumero.setOpaque(false);
        JLabel lbl = new JLabel("Número do candidato:");
        lbl.setFont(Estilo.NEGRITO);
        txtNumero.setFont(Estilo.NUMERO);
        txtNumero.setHorizontalAlignment(SwingConstants.CENTER);
        txtNumero.setPreferredSize(new Dimension(170, 58));
        linhaNumero.add(lbl);
        linhaNumero.add(txtNumero);
        p.add(linhaNumero, BorderLayout.NORTH);

        JPanel dados = new JPanel(new BorderLayout(18, 0));
        dados.setOpaque(false);
        lblFoto.setPreferredSize(new Dimension(150, 190));
        lblFoto.setBorder(BorderFactory.createLineBorder(Estilo.CINZA));
        lblFoto.setOpaque(true);
        lblFoto.setBackground(Color.WHITE);
        lblFoto.setFont(Estilo.NORMAL);
        lblFoto.setForeground(Estilo.CINZA);
        dados.add(lblFoto, BorderLayout.WEST);

        JPanel texto = new JPanel(new GridLayout(3, 1, 0, 6));
        texto.setOpaque(false);
        lblNome.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 20));
        lblPartido.setFont(Estilo.NORMAL);
        lblCargo.setFont(Estilo.NORMAL);
        texto.add(lblNome);
        texto.add(lblPartido);
        texto.add(lblCargo);
        dados.add(texto, BorderLayout.CENTER);
        p.add(dados, BorderLayout.CENTER);

        lblAviso.setFont(Estilo.NEGRITO);
        lblAviso.setForeground(Estilo.VERMELHO);
        p.add(lblAviso, BorderLayout.SOUTH);
        return p;
    }

    private JPanel montarBotoes() {
        JPanel p = new JPanel(new GridLayout(1, 3, 12, 0));
        p.setOpaque(false);
        JButton branco = Estilo.botao("BRANCO", Estilo.CINZA);
        JButton corrige = Estilo.botao("CORRIGE", Estilo.LARANJA);
        JButton confirma = Estilo.botao("CONFIRMA", Estilo.VERDE);
        branco.addActionListener(e -> votarBranco());
        corrige.addActionListener(e -> corrigir());
        confirma.addActionListener(e -> confirmar());
        p.add(branco);
        p.add(corrige);
        p.add(confirma);
        return p;
    }

    /** Chamada pela janela quando o eleitor foi identificado. */
    public void iniciar(Urna urna, Eleitor eleitor) {
        this.urna = urna;
        this.eleitor = eleitor;
        lblUrna.setText("Urna da seção " + urna.getSecao() + "  -  Eleitor: " + eleitor.getNome());
        corrigir();
    }

    /** CORRIGE: limpa o número e a tela do candidato. */
    private void corrigir() {
        txtNumero.setText("");
        mostrarCandidato();
        txtNumero.requestFocusInWindow();
    }

    /** Atualiza foto, nome e partido conforme o número digitado. */
    private void mostrarCandidato() {
        String texto = txtNumero.getText();
        lblAviso.setText(" ");
        lblNome.setText(" ");
        lblPartido.setText(" ");
        lblCargo.setText(" ");
        lblFoto.setIcon(null);
        lblFoto.setText("");
        if (texto.isEmpty() || urna == null) {
            return;
        }
        Candidato c = urna.buscarCandidato(Integer.parseInt(texto));
        if (c == null) {
            lblAviso.setText("NÚMERO INEXISTENTE: o voto será NULO");
            return;
        }
        lblNome.setText(c.getNome());
        lblPartido.setText("Partido: " + c.getPartido());
        lblCargo.setText("Cargo: " + c.getCargo());
        carregarFoto(c);
    }

    /** Procura a foto na pasta "fotos"; se não achar, mostra "sem foto". */
    private void carregarFoto(Candidato c) {
        String nomeArquivo = c.getFoto();
        if (nomeArquivo != null && !nomeArquivo.isBlank()) {
            File arquivo = new File("fotos", nomeArquivo);
            if (arquivo.isFile()) {
                ImageIcon icone = new ImageIcon(arquivo.getPath());
                if (icone.getIconWidth() > 0) {
                    lblFoto.setIcon(new ImageIcon(
                            icone.getImage().getScaledInstance(146, 186, Image.SCALE_SMOOTH)));
                    return;
                }
            }
        }
        lblFoto.setText("sem foto");
    }

    private void confirmar() {
        String texto = txtNumero.getText();
        if (texto.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Digite o número do candidato ou use o botão BRANCO.",
                    "Atenção", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int numero = Integer.parseInt(texto);
        if (urna.buscarCandidato(numero) == null) {
            int r = JOptionPane.showConfirmDialog(this,
                    "O número " + numero + " não existe nesta urna.\n"
                            + "O voto será considerado NULO. Confirmar?",
                    "Voto nulo", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) {
                return;   // o eleitor pode corrigir e escolher outro número
            }
        }
        registrar(numero);
    }

    private void votarBranco() {
        int r = JOptionPane.showConfirmDialog(this, "Confirmar voto em BRANCO?",
                "Voto em branco", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r == JOptionPane.YES_OPTION) {
            registrar(null);
        }
    }

    /** numero == null: voto em branco. Grava no banco e mostra a tela FIM. */
    private void registrar(Integer numero) {
        try {
            TipoVoto tipo = servico.votar(urna.getId(), eleitor.getTituloEleitor(), numero);
            mostrarFim(tipo);
            janela.mostrarIdentificacao();
        } catch (EleitorJaVotouException | UrnaEncerradaException | EleitorNaoEncontradoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erro", JOptionPane.ERROR_MESSAGE);
            janela.mostrarIdentificacao();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, "Erro no banco de dados: " + e.getMessage(),
                    "Erro", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Janelinha "FIM": fecha sozinha em 2 segundos (ou ao clicar) e volta para a identificação. */
    private void mostrarFim(TipoVoto tipo) {
        JDialog fim = new JDialog(javax.swing.SwingUtilities.getWindowAncestor(this),
                "Urna Eletrônica", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        JLabel texto = new JLabel("FIM", SwingConstants.CENTER);
        texto.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 56));
        texto.setForeground(Estilo.VERDE);
        JLabel sub = new JLabel("Voto registrado", SwingConstants.CENTER);
        sub.setFont(Estilo.NORMAL);
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(24, 60, 24, 60));
        p.add(texto, BorderLayout.CENTER);
        p.add(sub, BorderLayout.SOUTH);
        fim.setContentPane(p);
        fim.pack();
        fim.setLocationRelativeTo(this);
        Timer t = new Timer(2000, e -> fim.dispose());
        t.setRepeats(false);
        t.start();
        p.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                fim.dispose();
            }
        });
        fim.setVisible(true);
    }
}
