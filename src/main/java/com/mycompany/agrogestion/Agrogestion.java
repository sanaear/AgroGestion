package com.mycompany.agrogestion;

import com.mycompany.agrogestion.vue.MainFrame;
import com.mycompany.agrogestion.vue.Theme;
import javax.swing.SwingUtilities;

/** Point d'entrée de l'application : ouvre la fenêtre principale. */
public class Agrogestion {

    public static void main(String[] args) {
        Theme.appliquer();
        SwingUtilities.invokeLater(() -> new MainFrame(new ContexteApplication()).setVisible(true));
    }
}