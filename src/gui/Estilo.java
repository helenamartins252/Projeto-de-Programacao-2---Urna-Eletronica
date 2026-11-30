package gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/** Cores, fontes e componentes padrão das três telas. */
final class Estilo {
    static final Color FUNDO = new Color(0xF4F6F8);
    static final Color AZUL = new Color(0x1F4E8C);
    static final Color VERDE = new Color(0x2E7D32);
    static final Color LARANJA = new Color(0xE08A00);
    static final Color CINZA = new Color(0x757575);
    static final Color VERMELHO = new Color(0xC62828);

    static final Font TITULO = new Font("SansSerif", Font.BOLD, 22);
    static final Font NORMAL = new Font("SansSerif", Font.PLAIN, 15);
    static final Font NEGRITO = new Font("SansSerif", Font.BOLD, 15);
    static final Font NUMERO = new Font("Monospaced", Font.BOLD, 34);

    private Estilo() {
    }

    static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto, SwingConstants.CENTER);
        l.setFont(TITULO);
        l.setForeground(AZUL);
        return l;
    }

    static JButton botao(String texto, Color cor) {
        JButton b = new JButton(texto);
        b.setFont(NEGRITO);
        b.setBackground(cor);
        b.setForeground(Color.WHITE);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        b.setFocusPainted(false);
        b.setPreferredSize(new Dimension(b.getPreferredSize().width, 44));
        return b;
    }
}
