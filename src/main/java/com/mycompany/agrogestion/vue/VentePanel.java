package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Vente;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Client;
import com.mycompany.agrogestion.model.LigneVente;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.service.VenteService;
import com.mycompany.agrogestion.service.ClientService;
import com.mycompany.agrogestion.service.ProduitService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Écran de saisie et de consultation des ventes. */
public class VentePanel extends JPanel implements Actualisable {

    private final VenteService venteService;
    private final ClientService clientService;
    private final ProduitService produitService;
    private List<Vente> ventes = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Date", "Client", "Magasin", "Paiement", "Total (€)", "Lignes"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);
    private final DefaultTableModel modeleLignes = new DefaultTableModel(
            new Object[]{"Produit", "Quantité", "Prix unitaire (€)", "Sous-total (€)"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable tableLignes = new JTable(modeleLignes);

    public VentePanel(VenteService venteService, ClientService clientService,
            ProduitService produitService) {
        this.venteService = venteService;
        this.clientService = clientService;
        this.produitService = produitService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherLignes();
            }
        });
        JSplitPane centre = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(table), new JScrollPane(tableLignes));
        centre.setResizeWeight(0.6);
        add(centre, BorderLayout.CENTER);

        JButton boutonNouveau = new JButton("Nouvelle vente...");
        JButton boutonActualiser = new JButton("Actualiser");
        boutonNouveau.addActionListener(e -> nouveau());
        boutonActualiser.addActionListener(e -> actualiser());
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barre.add(boutonNouveau);
        barre.add(boutonActualiser);
        add(barre, BorderLayout.NORTH);

        actualiser();
        Theme.decorer(this);
    }

    /** Relit la liste auprès du service et remplit le tableau du haut. */
    @Override
    public void actualiser() {
        modele.setRowCount(0);
        ventes = new ArrayList<>();
        try {
            ventes = venteService.listerVentes();
            for (Vente a : ventes) {
                modele.addRow(new Object[]{a.getId(), a.getDate(), a.getClient(), a.getMagasin(),
                    a.getEtatPaiement(), a.getTotal(), a.getLignes().size()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
        afficherLignes();
    }

    /** Remplit le tableau du bas avec les lignes de la sélection. */
    private void afficherLignes() {
        modeleLignes.setRowCount(0);
        int ligne = table.getSelectedRow();
        if (ligne < 0 || ligne >= ventes.size()) {
            return;
        }
        for (LigneVente l : ventes.get(ligne).getLignes()) {
            modeleLignes.addRow(new Object[]{l.getProduit(), l.getQuantite(), l.getPrixUnitaire(), l.getMontant()});
        }
    }

    /** Saisie en deux temps : l'en-tête, puis autant de lignes que l'on veut. */
    private void nouveau() {
        try {
            List<Client> clients = clientService.listerClients();
            List<Produit> produits = produitService.listerProduits();
            if (clients.isEmpty() || produits.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Créez d'abord au moins un client et un produit.");
                return;
            }
            JComboBox<Client> client = new JComboBox<>(clients.toArray(new Client[0]));
            JTextField magasin = new JTextField();
            JComboBox<EtatPaiement> paiement = new JComboBox<>(EtatPaiement.values());
            Object[] entete = {"Client :", client, "Magasin :", magasin, "État du paiement :", paiement};
            int choix = JOptionPane.showConfirmDialog(this, entete, "Nouvelle vente - en-tête",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }
            Vente vente = new Vente((Client) client.getSelectedItem(), magasin.getText().trim(),
                    (EtatPaiement) paiement.getSelectedItem());
            boolean encore = true;
            while (encore) {
                if (!saisirLigne(vente, produits)) {
                    break;
                }
                encore = JOptionPane.showConfirmDialog(this, "Ajouter une autre ligne ?", "Lignes",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
            }
            if (vente.getLignes().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Aucune ligne saisie : rien n'a été enregistré.");
                return;
            }
            venteService.enregistrerVente(vente);
            actualiser();
            JOptionPane.showMessageDialog(this, "Vente enregistrée : total "
                    + String.format("%.2f", vente.getTotal()) + " €.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Demande une ligne ; renvoie false si l'utilisateur annule. Redemande si un nombre est invalide. */
    private boolean saisirLigne(Vente vente, List<Produit> produits) {
        JComboBox<Produit> produit = new JComboBox<>(produits.toArray(new Produit[0]));
        JTextField quantite = new JTextField();
        JTextField prix = new JTextField(String.valueOf(produits.get(0).getPrixUnitaire()));
        produit.addActionListener(e -> prix.setText(
                String.valueOf(((Produit) produit.getSelectedItem()).getPrixUnitaire())));
        Object[] formulaire = {"Produit :", produit, "Quantité :", quantite, "Prix unitaire (€) :", prix};
        while (true) {
            int choix = JOptionPane.showConfirmDialog(this, formulaire, "Ligne à ajouter",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choix != JOptionPane.OK_OPTION) {
                return false;
            }
            try {
                double q = Double.parseDouble(quantite.getText().trim().replace(',', '.'));
                double p = Double.parseDouble(prix.getText().trim().replace(',', '.'));
                vente.ajouterLigne(new LigneVente((Produit) produit.getSelectedItem(), q, p));
                return true;
            } catch (NumberFormatException e) {
                erreur("La quantité et le prix doivent être des nombres.");
            }
        }
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}