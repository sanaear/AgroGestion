package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Client;
import com.mycompany.agrogestion.service.ClientService;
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

/** Écran de gestion des clients : liste, ajout, modification, suppression. */
public class ClientPanel extends JPanel implements Actualisable {

    private final ClientService service;
    private List<Client> clients = new ArrayList<>();
    private final DefaultTableModel modele = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Prénom", "Téléphone", "Code client", "Type de client"}, 0) {
        @Override
        public boolean isCellEditable(int ligne, int colonne) {
            return false;
        }
    };
    private final JTable table = new JTable(modele);

    public ClientPanel(ClientService service) {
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
        clients = new ArrayList<>();
        try {
            clients = service.listerClients();
            for (Client c : clients) {
                modele.addRow(new Object[]{c.getId(), c.getNom(), c.getPrenom(), c.getTelephone(),
                    c.getCodeClient(), c.getTypeClient()});
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void ajouter() {
        Client nouveau = new Client();
        try {
            if (saisir(nouveau, "Nouveau client")) {
                service.ajouterClient(nouveau);
                actualiser();
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void modifier() {
        Client choisi = clientSelectionne();
        if (choisi == null) {
            return;
        }
        // On travaille sur une copie : si la saisie est refusée, la liste affichée reste intacte
        Client copie = new Client(choisi.getNom(), choisi.getPrenom(), choisi.getTelephone(),
                choisi.getAdresse(), choisi.getEmail(), choisi.getCodeClient(), choisi.getTypeClient());
        copie.setId(choisi.getId());
        try {
            if (saisir(copie, "Modifier le client")) {
                service.modifierClient(copie);
                actualiser();
            }
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    private void supprimer() {
        Client choisi = clientSelectionne();
        if (choisi == null) {
            return;
        }
        int choix = JOptionPane.showConfirmDialog(this,
                "Supprimer le client « " + choisi + " » ?", "Confirmation", JOptionPane.YES_NO_OPTION);
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.supprimerClient(choisi.getId());
            actualiser();
        } catch (AgroException e) {
            erreur(e.getMessage());
        }
    }

    /** Affiche le formulaire (pré-rempli avec c) ; renvoie false si l'utilisateur annule. */
    private boolean saisir(Client c, String titre) {
        JTextField nom = new JTextField(texte(c.getNom()));
        JTextField prenom = new JTextField(texte(c.getPrenom()));
        JTextField telephone = new JTextField(texte(c.getTelephone()));
        JTextField adresse = new JTextField(texte(c.getAdresse()));
        JTextField email = new JTextField(texte(c.getEmail()));
        JTextField code = new JTextField(texte(c.getCodeClient()));
        JTextField type = new JTextField(texte(c.getTypeClient()));
        Object[] formulaire = {"Nom :", nom, "Prénom :", prenom, "Téléphone :", telephone,
            "Adresse :", adresse, "Email :", email, "Code client :", code, "Type de client :", type};
        int choix = JOptionPane.showConfirmDialog(this, formulaire, titre,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choix != JOptionPane.OK_OPTION) {
            return false;
        }
        c.setNom(nom.getText().trim());
        c.setPrenom(prenom.getText().trim());
        c.setTelephone(telephone.getText().trim());
        c.setAdresse(adresse.getText().trim());
        c.setEmail(email.getText().trim());
        c.setCodeClient(code.getText().trim());
        c.setTypeClient(type.getText().trim());
        return true;
    }

    /** Renvoie le client de la ligne sélectionnée, ou null (avec un message) s'il n'y en a pas. */
    private Client clientSelectionne() {
        int ligne = table.getSelectedRow();
        if (ligne < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord un client.");
            return null;
        }
        return clients.get(ligne);
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    private void erreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}