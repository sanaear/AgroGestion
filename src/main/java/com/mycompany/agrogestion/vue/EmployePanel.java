package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Employe;
import com.mycompany.agrogestion.model.StatutEmploye;
import com.mycompany.agrogestion.model.TypeContrat;
import com.mycompany.agrogestion.service.EmployeService;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Écran de gestion des employés : liste, ajout, modification, suppression. */
public class EmployePanel extends JPanel implements Actualisable{

    private final EmployeService service;
    private List<Employe> employes = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Prénom", "Téléphone", "Contrat", "Salaire (€)", "Statut"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);

    public EmployePanel(EmployeService service) {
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
        employes = new ArrayList<>();
        try {
            employes = service.listerEmployes();
            for (Employe e : employes) {
                modele.addRow(new Object[]{e.getId(), e.getNom(), e.getPrenom(), e.getTelephone(),
                    e.getTypeContrat(), e.getSalaireMensuel(), e.getStatut()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void ajouter() {
        Employe nouveau = new Employe();
        try {
            if (saisir(nouveau, "Nouvel employé")) {
                service.ajouterEmploye(nouveau);
                actualiser();
            }
        } catch (NumberFormatException e) {
            erreur("Le salaire doit être un nombre.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void modifier() {
        Employe choisi = employeSelectionne();
        if (choisi == null) {
            return;
        }
        // On travaille sur une copie : si la saisie est refusée, la liste affichée reste intacte
        Employe copie = new Employe(choisi.getNom(), choisi.getPrenom(), choisi.getTelephone(),
                choisi.getAdresse(), choisi.getEmail(), choisi.getTypeContrat(),
                choisi.getSalaireMensuel(), choisi.getStatut());
        copie.setId(choisi.getId());
        try {
            if (saisir(copie, "Modifier l'employé")) {
                service.modifierEmploye(copie);
                actualiser();
            }
        } catch (NumberFormatException e) {
            erreur("Le salaire doit être un nombre.");
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void supprimer() {
        Employe choisi = employeSelectionne();
        if (choisi == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer l'employé « " + choisi + " » ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.supprimerEmploye(choisi.getId());
            actualiser();
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Affiche le formulaire (pré-rempli avec e) ; renvoie false si l'utilisateur annule. */
    private boolean saisir(Employe e, String titre) {
        JTextField nom = new JTextField(texte(e.getNom()));
        JTextField prenom = new JTextField(texte(e.getPrenom()));
        JTextField telephone = new JTextField(texte(e.getTelephone()));
        JTextField adresse = new JTextField(texte(e.getAdresse()));
        JTextField email = new JTextField(texte(e.getEmail()));
        JComboBox<TypeContrat> contrat = new JComboBox<>(TypeContrat.values());
        if (e.getTypeContrat() != null) {
            contrat.setSelectedItem(e.getTypeContrat());
        }
        JTextField salaire = new JTextField(e.getSalaireMensuel() == 0 ? "" : String.valueOf(e.getSalaireMensuel()));
        JComboBox<StatutEmploye> statut = new JComboBox<>(StatutEmploye.values());
        if (e.getStatut() != null) {
            statut.setSelectedItem(e.getStatut());
        }
        Object[] formulaire = {"Nom :", nom, "Prénom :", prenom, "Téléphone :", telephone,
            "Adresse :", adresse, "Email :", email, "Type de contrat :", contrat,
            "Salaire mensuel (€) :", salaire, "Statut :", statut};
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return false;
        }
        double montant = Double.parseDouble(salaire.getText().trim().replace(',', '.'));
        e.setNom(nom.getText().trim());
        e.setPrenom(prenom.getText().trim());
        e.setTelephone(telephone.getText().trim());
        e.setAdresse(adresse.getText().trim());
        e.setEmail(email.getText().trim());
        e.setTypeContrat((TypeContrat) contrat.getSelectedItem());
        e.setSalaireMensuel(montant);
        e.setStatut((StatutEmploye) statut.getSelectedItem());
        return true;
    }

    /** Renvoie l'employé de la ligne sélectionnée, ou null (avec un message) s'il n'y en a pas. */
    private Employe employeSelectionne() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord un employé.");
            return null;
        }
        return employes.get(ligne);
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}