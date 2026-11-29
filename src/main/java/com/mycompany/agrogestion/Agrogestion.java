package com.mycompany.agrogestion;

import com.mycompany.agrogestion.vue.MainFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Point d'entrée de l'application : ouvre la fenêtre principale. */
public class Agrogestion {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Apparence par défaut de Java : pas grave
        }
        SwingUtilities.invokeLater(() -> new MainFrame(new ContexteApplication()).setVisible(true));
    }
}