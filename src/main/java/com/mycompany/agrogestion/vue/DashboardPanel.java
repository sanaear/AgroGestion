package com.mycompany.agrogestion.vue;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.service.EmployeService;
import com.mycompany.agrogestion.service.ParcelleService;
import com.mycompany.agrogestion.service.StockService;
import com.mycompany.agrogestion.service.VenteService;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;

/** Tableau de bord : les indicateurs clés de l'exploitation et les alertes de stock. */
public class DashboardPanel extends JPanel implements Actualisable {

    private final EmployeService employeService;
    private final ParcelleService parcelleService;
    private final StockService stockService;
    private final VenteService venteService;

    private final JLabel employes = valeur();
    private final JLabel masseSalariale = valeur();
    private final JLabel superficie = valeur();
    private final JLabel valeurStock = valeur();
    private final JLabel chiffreAffaires = valeur();
    private final DefaultListModel<String> alertes = new DefaultListModel<>();

    public DashboardPanel(EmployeService employeService, ParcelleService parcelleService,
            StockService stockService, VenteService venteService) {
        this.employeService = employeService;
        this.parcelleService = parcelleService;
        this.stockService = stockService;
        this.venteService = venteService;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel cartes = new JPanel(new GridLayout(1, 5, 12, 12));
        cartes.add(carte("EMPLOYÉS ACTIFS", employes, Theme.VERT));
        cartes.add(carte("MASSE SALARIALE / MOIS", masseSalariale, Theme.TERRE));
        cartes.add(carte("SUPERFICIE TOTALE", superficie, Theme.VERT_FORET));
        cartes.add(carte("VALEUR DU STOCK", valeurStock, Theme.EPI));
        cartes.add(carte("CHIFFRE D'AFFAIRES ENCAISSÉ", chiffreAffaires, Theme.EAU));
        add(cartes, BorderLayout.NORTH);

        JPanel zoneAlertes = new JPanel(new BorderLayout());
        zoneAlertes.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        zoneAlertes.add(Theme.titreSection("Produits à réapprovisionner"), BorderLayout.NORTH);
        JList<String> listeAlertes = new JList<>(alertes);
        listeAlertes.setFixedCellHeight(30);
        listeAlertes.setForeground(Theme.ROUGE);
        zoneAlertes.add(new JScrollPane(listeAlertes), BorderLayout.CENTER);
        add(zoneAlertes, BorderLayout.CENTER);

        JButton boutonActualiser = new JButton("Actualiser");
        boutonActualiser.addActionListener(e -> actualiser());
        JPanel bas = new JPanel();
        bas.add(boutonActualiser);
        add(bas, BorderLayout.SOUTH);

        actualiser();
        Theme.decorer(this);
    }

    /** Recalcule tous les indicateurs auprès des services. */
    @Override
    public void actualiser() {
        try {
            employes.setText(String.valueOf(employeService.listerEmployesActifs().size()));
            masseSalariale.setText(euros(employeService.calculerMasseSalariale()));
            superficie.setText(String.format("%.2f ha", parcelleService.calculerSuperficieTotale()));
            valeurStock.setText(euros(stockService.calculerValeurStock()));
            chiffreAffaires.setText(euros(venteService.calculerChiffreAffairesEncaisse()));
            alertes.clear();
            for (Produit p : stockService.verifierStockMinimum()) {
                alertes.addElement(p.getNom() + " : " + p.getQuantite() + " " + p.getUnite()
                        + " en stock (seuil d'alerte : " + p.getSeuilAlerte() + ")");
            }
            if (alertes.isEmpty()) {
                alertes.addElement("Aucun produit sous le seuil d'alerte.");
            }
        } catch (AgroException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static JLabel valeur() {
        JLabel label = new JLabel("-", SwingConstants.CENTER);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 22f));
        return label;
    }

    /** Une carte blanche avec un liseré de couleur en haut, un petit titre et une grande valeur. */
    private static JPanel carte(String titre, JLabel valeur, Color accent) {
        JPanel carte = new JPanel(new BorderLayout(0, 8));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDURE),
                        BorderFactory.createMatteBorder(5, 0, 0, 0, accent)),
                BorderFactory.createEmptyBorder(12, 10, 16, 10)));
        JLabel etiquette = new JLabel(titre, SwingConstants.CENTER);
        etiquette.setFont(etiquette.getFont().deriveFont(Font.BOLD, 11f));
        etiquette.setForeground(Theme.TEXTE_DOUX);
        valeur.setForeground(accent);
        carte.add(etiquette, BorderLayout.NORTH);
        carte.add(valeur, BorderLayout.CENTER);
        return carte;
    }

    private static String euros(double montant) {
        return String.format("%.2f €", montant);
    }
}