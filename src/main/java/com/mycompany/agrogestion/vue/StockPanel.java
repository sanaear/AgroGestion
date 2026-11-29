package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.MouvementStock;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.model.TypeMouvement;
import com.mycompany.agrogestion.service.ProduitService;
import com.mycompany.agrogestion.service.StockService;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Écran du stock : produits, entrées et sorties, historique des mouvements, alertes. */
public class StockPanel extends JPanel implements Actualisable {

    private final StockService stockService;
    private final ProduitService produitService;
    private List<Produit> produits = new ArrayList<>();
    private final DefaultTableModel modeleProduits = new DefaultTableModel(
            new Object[]{"ID", "Produit", "Catégorie", "Stock", "Unité", "Seuil d'alerte",
                "Prix unitaire (€)", "Alerte"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable tableProduits = new JTable(modeleProduits);
    private final DefaultTableModel modeleMouvements = new DefaultTableModel(
            new Object[]{"Date", "Type", "Quantité", "Motif"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable tableMouvements = new JTable(modeleMouvements);

    public StockPanel(StockService stockService, ProduitService produitService) {
        this.stockService = stockService;
        this.produitService = produitService;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        tableProduits.setDefaultRenderer(Object.class, new RenduAlerte());
        tableProduits.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                afficherMouvements();
            }
        });
        JSplitPane centre = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tableProduits), new JScrollPane(tableMouvements));
        centre.setResizeWeight(0.6);
        add(centre, BorderLayout.CENTER);

        JButton boutonNouveau = new JButton("Nouveau produit...");
        JButton boutonModifier = new JButton("Modifier...");
        JButton boutonSupprimer = new JButton("Supprimer");
        JButton boutonEntree = new JButton("Entrée de stock...");
        JButton boutonSortie = new JButton("Sortie de stock...");
        JButton boutonActualiser = new JButton("Actualiser");
        boutonNouveau.addActionListener(e -> ajouterProduit());
        boutonModifier.addActionListener(e -> modifierProduit());
        boutonSupprimer.addActionListener(e -> supprimerProduit());
        boutonEntree.addActionListener(e -> mouvement(TypeMouvement.ENTREE));
        boutonSortie.addActionListener(e -> mouvement(TypeMouvement.SORTIE));
        boutonActualiser.addActionListener(e -> actualiser());

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barre.add(boutonNouveau);
        barre.add(boutonModifier);
        barre.add(boutonSupprimer);
        barre.add(boutonEntree);
        barre.add(boutonSortie);
        barre.add(boutonActualiser);
        add(barre, BorderLayout.NORTH);

        actualiser();
        Theme.decorer(this);
    }

    /** Relit les produits auprès du service et remplit le tableau du haut. */
    @Override
    public void actualiser() {
        modeleProduits.setRowCount(0);
        produits = new ArrayList<>();
        try {
            produits = produitService.listerProduits();
            for (Produit p : produits) {
                modeleProduits.addRow(new Object[]{p.getId(), p.getNom(), p.getCategorie(),
                    p.getQuantite(), p.getUnite(), p.getSeuilAlerte(), p.getPrixUnitaire(),
                    p.estSousSeuil() ? "ALERTE" : ""});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
        afficherMouvements();
    }

    /** Remplit le tableau du bas avec l'historique du produit sélectionné. */
    private void afficherMouvements() {
        modeleMouvements.setRowCount(0);
        int ligne = tableProduits.getSelectedRow();
        if (ligne < 0 || ligne >= produits.size()) {
            return;
        }
        try {
            for (MouvementStock m : stockService.listerMouvementsParProduit(produits.get(ligne).getId())) {
                modeleMouvements.addRow(new Object[]{m.getDate(), m.getType(), m.getQuantite(), m.getMotif()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void ajouterProduit() {
        Produit nouveau = new Produit();   // stock initial = 0 : il évolue ensuite par mouvements
        try {
            if (saisirProduit(nouveau, "Nouveau produit")) {
                produitService.ajouterProduit(nouveau);
                actualiser();
            }
        } catch (NumberFormatException e) {
            erreur("Le seuil d'alerte et le prix doivent être des nombres.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void modifierProduit() {
        Produit choisi = produitSelectionne();
        if (choisi == null) {
            return;
        }
        // Copie : la quantité en stock est conservée telle quelle (elle ne change que par mouvements)
        Produit copie = new Produit(choisi.getNom(), choisi.getCategorie(), choisi.getQuantite(),
                choisi.getUnite(), choisi.getSeuilAlerte(), choisi.getPrixUnitaire());
        copie.setId(choisi.getId());
        try {
            if (saisirProduit(copie, "Modifier le produit")) {
                produitService.modifierProduit(copie);
                actualiser();
                reselectionner(copie.getId());
            }
        } catch (NumberFormatException e) {
            erreur("Le seuil d'alerte et le prix doivent être des nombres.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void supprimerProduit() {
        Produit choisi = produitSelectionne();
        if (choisi == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer le produit « " + choisi.getNom() + " » ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            produitService.supprimerProduit(choisi.getId());
            actualiser();
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Entrée ou sortie de stock sur le produit sélectionné. */
    private void mouvement(TypeMouvement type) {
        Produit choisi = produitSelectionne();
        if (choisi == null) {
            return;
        }
        JTextField quantite = new JTextField();
        JTextField motif = new JTextField(type == TypeMouvement.ENTREE ? "Réapprovisionnement" : "Utilisation");
        Object[] formulaire = {"Produit : " + choisi.getNom() + " (stock actuel : "
            + choisi.getQuantite() + " " + choisi.getUnite() + ")", "Quantité :", quantite, "Motif :", motif};
        String titre = type == TypeMouvement.ENTREE ? "Entrée de stock" : "Sortie de stock";
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            double q = Double.parseDouble(quantite.getText().trim().replace(',', '.'));
            stockService.ajouterMouvement(new MouvementStock(choisi, type, q, motif.getText().trim()));
            actualiser();
            reselectionner(choisi.getId());
        } catch (NumberFormatException e) {
            erreur("La quantité doit être un nombre.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Affiche le formulaire (pré-rempli avec p) ; renvoie false si l'utilisateur annule. */
    private boolean saisirProduit(Produit p, String titre) {
        JTextField nom = new JTextField(texte(p.getNom()));
        JTextField categorie = new JTextField(texte(p.getCategorie()));
        JTextField unite = new JTextField(texte(p.getUnite()));
        JTextField seuil = new JTextField(String.valueOf(p.getSeuilAlerte()));
        JTextField prix = new JTextField(String.valueOf(p.getPrixUnitaire()));
        Object[] formulaire = {"Nom :", nom, "Catégorie :", categorie, "Unité (kg, L, sac...) :", unite,
            "Seuil d'alerte :", seuil, "Prix unitaire (€) :", prix};
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return false;
        }
        double valeurSeuil = Double.parseDouble(seuil.getText().trim().replace(',', '.'));
        double valeurPrix = Double.parseDouble(prix.getText().trim().replace(',', '.'));
        p.setNom(nom.getText().trim());
        p.setCategorie(categorie.getText().trim());
        p.setUnite(unite.getText().trim());
        p.setSeuilAlerte(valeurSeuil);
        p.setPrixUnitaire(valeurPrix);
        return true;
    }

    /** Renvoie le produit de la ligne sélectionnée, ou null (avec un message) s'il n'y en a pas. */
    private Produit produitSelectionne() {
        int ligne = tableProduits.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord un produit.");
            return null;
        }
        return produits.get(ligne);
    }

    /** Remet la sélection sur le produit d'identifiant id (après une actualisation). */
    private void reselectionner(int id) {
        for (int i = 0; i < produits.size(); i++) {
            if (produits.get(i).getId() == id) {
                tableProduits.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    /** Affiche en rouge les lignes dont le stock est au niveau d'alerte ou en dessous. */
    private class RenduAlerte extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valeur, boolean selectionnee,
                boolean focus, int ligne, int colonne) {
            Component c = super.getTableCellRendererComponent(t, valeur, selectionnee, focus, ligne, colonne);
            boolean alerte = ligne < produits.size() && produits.get(ligne).estSousSeuil();
                        if (!selectionnee) {
                c.setBackground(Theme.fondLigne(ligne));
                c.setForeground(alerte ? Theme.ROUGE : Theme.TEXTE);
            }
            setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 10, 0, 10));
            return c;
        }
    }
}