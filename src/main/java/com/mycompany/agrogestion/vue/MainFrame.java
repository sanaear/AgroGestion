package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.ContexteApplication;
import java.awt.Component;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;

/** Fenêtre principale : un onglet par module. */
public class MainFrame extends JFrame {

    public MainFrame(ContexteApplication contexte) {
        super("AgroGestion");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        JTabbedPane onglets = new JTabbedPane();
        onglets.setUI(new Theme.OngletsUI());
        onglets.setFont(onglets.getFont().deriveFont(java.awt.Font.BOLD, 13f));
        onglets.addTab("Tableau de bord", new DashboardPanel(contexte.getEmployeService(),
                contexte.getParcelleService(), contexte.getStockService(), contexte.getVenteService()));
        onglets.addTab("Employés", new EmployePanel(contexte.getEmployeService()));
        onglets.addTab("Parcelles", new ParcellePanel(contexte.getParcelleService()));
        onglets.addTab("Cultures", new CulturePanel(contexte.getCultureService(), contexte.getParcelleService()));
        onglets.addTab("Stocks", new StockPanel(contexte.getStockService(), contexte.getProduitService()));
        onglets.addTab("Achats", new AchatPanel(contexte.getAchatService(),
                contexte.getFournisseurService(), contexte.getProduitService()));
        onglets.addTab("Ventes", new VentePanel(contexte.getVenteService(),
                contexte.getClientService(), contexte.getProduitService()));
        onglets.addTab("Fournisseurs", new FournisseurPanel(contexte.getFournisseurService()));
        onglets.addTab("Clients", new ClientPanel(contexte.getClientService()));

        // À chaque changement d'onglet, l'écran affiché relit ses données
        onglets.addChangeListener(e -> {
            Component courant = onglets.getSelectedComponent();
            if (courant instanceof Actualisable) {
                ((Actualisable) courant).actualiser();
            }
        });
        add(new Theme.Entete(), java.awt.BorderLayout.NORTH);
        add(onglets, java.awt.BorderLayout.CENTER);
    }
}