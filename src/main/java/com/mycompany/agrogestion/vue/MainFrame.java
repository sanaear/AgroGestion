package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.ContexteApplication;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;

/** Fenêtre principale : un onglet par module. */
public class MainFrame extends JFrame {

    public MainFrame(ContexteApplication contexte) {
        super("AgroGestion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 650);
        setLocationRelativeTo(null);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Parcelles", new ParcellePanel(contexte.getParcelleService()));
        onglets.addTab("Employés", new EmployePanel(contexte.getEmployeService()));
        onglets.addTab("Fournisseurs", new FournisseurPanel(contexte.getFournisseurService()));
        onglets.addTab("Clients", new ClientPanel(contexte.getClientService()));
        add(onglets);
    }
}