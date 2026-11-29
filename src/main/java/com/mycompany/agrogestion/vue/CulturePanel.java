package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Culture;
import com.mycompany.agrogestion.model.Parcelle;
import com.mycompany.agrogestion.service.CultureService;
import com.mycompany.agrogestion.service.ParcelleService;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Écran de gestion des cultures : liste, ajout, modification, suppression. */
public class CulturePanel extends JPanel implements Actualisable{

    private static final String[] STATUTS = {"PLANIFIEE", "SEMEE", "EN_CROISSANCE", "RECOLTEE"};
    private static final String MESSAGE_DATE = "Date invalide : utilisez le format AAAA-MM-JJ (ex. 2026-03-01).";

    private final CultureService cultureService;
    private final ParcelleService parcelleService;
    private List<Culture> cultures = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Parcelle", "Type de culture", "Semis", "Récolte prévue", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);

    public CulturePanel(CultureService cultureService, ParcelleService parcelleService) {
        this.cultureService = cultureService;
        this.parcelleService = parcelleService;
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
        cultures = new ArrayList<>();
        try {
            cultures = cultureService.listerCultures();
            for (Culture c : cultures) {
                modele.addRow(new Object[]{c.getId(), c.getParcelle(), c.getTypeCulture(),
                    c.getDateSemis(), c.getDateRecoltePrevue(), c.getStatut()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void ajouter() {
        Culture nouvelle = new Culture();
        try {
            if (saisir(nouvelle, "Nouvelle culture")) {
                cultureService.ajouterCulture(nouvelle);
                actualiser();
            }
        } catch (DateTimeParseException e) {
            erreur(MESSAGE_DATE);
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void modifier() {
        Culture choisie = cultureSelectionnee();
        if (choisie == null) {
            return;
        }
        // On travaille sur une copie : si la saisie est refusée, la liste affichée reste intacte
        Culture copie = new Culture(choisie.getParcelle(), choisie.getTypeCulture(),
                choisie.getDateSemis(), choisie.getDateRecoltePrevue(), choisie.getStatut());
        copie.setId(choisie.getId());
        try {
            if (saisir(copie, "Modifier la culture")) {
                cultureService.modifierCulture(copie);
                actualiser();
            }
        } catch (DateTimeParseException e) {
            erreur(MESSAGE_DATE);
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void supprimer() {
        Culture choisie = cultureSelectionnee();
        if (choisie == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer la culture « " + choisie.getTypeCulture() + " » sur la parcelle « "
                + choisie.getParcelle() + " » ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            cultureService.supprimerCulture(choisie.getId());
            actualiser();
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Affiche le formulaire (pré-rempli avec c) ; renvoie false si l'utilisateur annule. */
    private boolean saisir(Culture c, String titre) throws AgroException {
        List<Parcelle> parcelles = parcelleService.listerParcelles();
        if (parcelles.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Créez d'abord une parcelle (onglet Parcelles).");
            return false;
        }
        JComboBox<Parcelle> parcelle = new JComboBox<>(parcelles.toArray(new Parcelle[0]));
        if (c.getParcelle() != null) {
            for (Parcelle p : parcelles) {
                if (p.getId() == c.getParcelle().getId()) {
                    parcelle.setSelectedItem(p);
                }
            }
        }
        JTextField type = new JTextField(c.getTypeCulture() == null ? "" : c.getTypeCulture());
        JTextField semis = new JTextField(c.getDateSemis() == null ? "" : c.getDateSemis().toString());
        JTextField recolte = new JTextField(c.getDateRecoltePrevue() == null ? "" : c.getDateRecoltePrevue().toString());
        JComboBox<String> statut = new JComboBox<>(STATUTS);
        if (c.getStatut() != null) {
            statut.setSelectedItem(c.getStatut());
        }
        Object[] formulaire = {"Parcelle :", parcelle, "Type de culture :", type,
            "Date de semis (AAAA-MM-JJ) :", semis,
            "Récolte prévue (AAAA-MM-JJ, facultative) :", recolte, "Statut :", statut};
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return false;
        }
        LocalDate dateSemis = LocalDate.parse(semis.getText().trim());
        String texteRecolte = recolte.getText().trim();
        LocalDate dateRecolte = texteRecolte.isEmpty() ? null : LocalDate.parse(texteRecolte);
        c.setParcelle((Parcelle) parcelle.getSelectedItem());
        c.setTypeCulture(type.getText().trim());
        c.setDateSemis(dateSemis);
        c.setDateRecoltePrevue(dateRecolte);
        c.setStatut((String) statut.getSelectedItem());
        return true;
    }

    /** Renvoie la culture de la ligne sélectionnée, ou null (avec un message) s'il n'y en a pas. */
    private Culture cultureSelectionnee() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une culture.");
            return null;
        }
        return cultures.get(ligne);
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}