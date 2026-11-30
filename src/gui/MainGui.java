package gui;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import app.ServicoVotacao;
import dao.DaoException;

/** Ponto de entrada da interface gráfica (Swing). */
public class MainGui {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // segue com o visual padrão
        }

        ServicoVotacao servico = new ServicoVotacao();
        try {
            servico.iniciar();   // cria o urna.db na primeira execução e carrega os dados de exemplo
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Erro ao iniciar",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> {
            JanelaPrincipal janela = new JanelaPrincipal(servico);
            janela.mostrarIdentificacao();
            janela.setVisible(true);
        });
    }
}
