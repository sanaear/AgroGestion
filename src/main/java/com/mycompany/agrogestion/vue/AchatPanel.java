package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Achat;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Fournisseur;
import com.mycompany.agrogestion.model.LigneAchat;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.service.AchatService;
import com.mycompany.agrogestion.service.FournisseurService;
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

/** Écran de saisie et de consultation des achats. */
public class AchatPanel extends JPanel implements Actualisable {

    private final AchatService achatService;
    private final FournisseurService fournisseurService;
    private final ProduitService produitService;
    private List<Achat> achats = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Date", "Fournisseur", "Magasin", "Paiement", "Total (€)", "Lignes"}, 0) {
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

    public AchatPanel(AchatService achatService, FournisseurService fournisseurService,
            ProduitService produitService) {
        this.achatService = achatService;
        this.fournisseurService = fournisseurService;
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

        JButton boutonNouveau = new JButton("Nouvel achat...");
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
        achats = new ArrayList<>();
        try {
            achats = achatService.listerAchats();
            for (Achat a : achats) {
                modele.addRow(new Object[]{a.getId(), a.getDate(), a.getFournisseur(), a.getMagasin(),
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
        if (ligne < 0 || ligne >= achats.size()) {
            return;
        }
        for (LigneAchat l : achats.get(ligne).getLignes()) {
            modeleLignes.addRow(new Object[]{l.getProduit(), l.getQuantite(), l.getPrixUnitaire(), l.getMontant()});
        }
    }

    /** Saisie en deux temps : l'en-tête, puis autant de lignes que l'on veut. */
    private void nouveau() {
        try {
            List<Fournisseur> fournisseurs = fournisseurService.listerFournisseurs();
            List<Produit> produits = produitService.listerProduits();
            if (fournisseurs.isEmpty() || produits.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Créez d'abord au moins un fournisseur et un produit.");
                return;
            }
            JComboBox<Fournisseur> fournisseur = new JComboBox<>(fournisseurs.toArray(new Fournisseur[0]));
            JTextField magasin = new JTextField();
            JComboBox<EtatPaiement> paiement = new JComboBox<>(EtatPaiement.values());
            Object[] entete = {"Fournisseur :", fournisseur, "Magasin :", magasin, "État du paiement :", paiement};
            int choix = JOptionPane.showConfirmDialog(this, entete, "Nouvel achat - en-tête",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }
            Achat achat = new Achat((Fournisseur) fournisseur.getSelectedItem(), magasin.getText().trim(),
                    (EtatPaiement) paiement.getSelectedItem());
            boolean encore = true;
            while (encore) {
                if (!saisirLigne(achat, produits)) {
                    break;
                }
                encore = JOptionPane.showConfirmDialog(this, "Ajouter une autre ligne ?", "Lignes",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
            }
            if (achat.getLignes().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Aucune ligne saisie : rien n'a été enregistré.");
                return;
            }
            achatService.enregistrerAchat(achat);
            actualiser();
            JOptionPane.showMessageDialog(this, "Achat enregistré : total "
                    + String.format("%.2f", achat.getTotal()) + " €.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Demande une ligne ; renvoie false si l'utilisateur annule. Redemande si un nombre est invalide. */
    private boolean saisirLigne(Achat achat, List<Produit> produits) {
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
                achat.ajouterLigne(new LigneAchat((Produit) produit.getSelectedItem(), q, p));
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