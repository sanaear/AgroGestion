package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Parcelle;
import com.mycompany.agrogestion.service.ParcelleService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Écran de gestion des parcelles : liste, ajout, modification, suppression. */
public class ParcellePanel extends JPanel implements Actualisable {

    private final ParcelleService service;
    private List<Parcelle> parcelles = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Superficie (ha)", "Localisation"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);

    public ParcellePanel(ParcelleService service) {
        this.service = service;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton boutonAjouter = new JButton("Ajouter...");
        JButton boutonModifier = new JButton("Modifier...");
        JButton boutonSupprimer = new JButton("Supprimer");
        JButton boutonActualiser = new JButton("Actualiser");
        boutonAjouter.addActionListener(e -> ajouter());
        boutonModifier.addActionListener(e -> modifier());
        boutonSupprimer.addActionListener(e -> supprimer());
        boutonActualiser.addActionListener(e -> actualiser());

        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barre.add(boutonAjouter);
        barre.add(boutonModifier);
        barre.add(boutonSupprimer);
        barre.add(boutonActualiser);
        add(barre, BorderLayout.NORTH);

        actualiser();
        Theme.decorer(this);
    }

    /** Relit la liste auprès du service et remplit le tableau. */
    @Override
    public void actualiser() {
        modele.setRowCount(0);
        parcelles = new ArrayList<>();
        try {
            parcelles = service.listerParcelles();
            for (Parcelle p : parcelles) {
                modele.addRow(new Object[]{p.getId(), p.getNom(), p.getSuperficie(), p.getLocalisation()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void ajouter() {
        Parcelle nouvelle = new Parcelle();
        try {
            if (saisir(nouvelle, "Nouvelle parcelle")) {
                service.ajouterParcelle(nouvelle);
                actualiser();
            }
        } catch (NumberFormatException e) {
            erreur("La superficie doit être un nombre.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void modifier() {
        Parcelle choisie = parcelleSelectionnee();
        if (choisie == null) {
            return;
        }
        // On travaille sur une copie : si la saisie est refusée, la liste affichée reste intacte
        Parcelle copie = new Parcelle(choisie.getNom(), choisie.getSuperficie(), choisie.getLocalisation());
        copie.setId(choisie.getId());
        try {
            if (saisir(copie, "Modifier la parcelle")) {
                service.modifierParcelle(copie);
                actualiser();
            }
        } catch (NumberFormatException e) {
            erreur("La superficie doit être un nombre.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void supprimer() {
        Parcelle choisie = parcelleSelectionnee();
        if (choisie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer la parcelle « " + choisie.getNom() + " » ?",
                "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.supprimerParcelle(choisie.getId());
            actualiser();
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Affiche le formulaire (pré-rempli avec p) ; renvoie false si l'utilisateur annule. */
    private boolean saisir(Parcelle p, String titre) {
        JTextField nom = new JTextField(p.getNom() == null ? "" : p.getNom());
        JTextField superficie = new JTextField(p.getSuperficie() == 0 ? "" : String.valueOf(p.getSuperficie()));
        JTextField localisation = new JTextField(p.getLocalisation() == null ? "" : p.getLocalisation());
        Object[] formulaire = {"Nom :", nom, "Superficie (ha) :", superficie, "Localisation :", localisation};
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return false;
        }
        double ha = Double.parseDouble(superficie.getText().trim().replace(',', '.'));
        p.setNom(nom.getText().trim());
        p.setSuperficie(ha);
        p.setLocalisation(localisation.getText().trim());
        return true;
    }

    /** Renvoie la parcelle de la ligne sélectionnée, ou null (avec un message) s'il n'y en a pas. */
    private Parcelle parcelleSelectionnee() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une parcelle.");
            return null;
        }
        return parcelles.get(ligne);
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}