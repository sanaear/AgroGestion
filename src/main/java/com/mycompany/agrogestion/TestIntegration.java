package com.mycompany.agrogestion;

import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Achat;
import com.mycompany.agrogestion.model.Client;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Fournisseur;
import com.mycompany.agrogestion.model.LigneAchat;
import com.mycompany.agrogestion.model.LigneVente;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.model.Vente;

/** Test de bout en bout : services + DAO MySQL, via ContexteApplication. Run File (Maj+F6). */
public class TestIntegration {

    public static void main(String[] args) throws AgroException {
        ContexteApplication ctx = new ContexteApplication();
        String s = String.valueOf(System.currentTimeMillis() % 100000);   // noms et codes uniques

        Fournisseur f = new Fournisseur("Martin", "Paul", "0600000000", "Rue des Champs",
                "paul@semences.fr", "F" + s, "Semences");
        ctx.getFournisseurService().ajouterFournisseur(f);
        Client c = new Client("Durand", "Awa", "0611111111", "Place du Marché",
                "awa@mail.fr", "C" + s, "Particulier");
        ctx.getClientService().ajouterClient(c);
        Produit ble = new Produit("Blé " + s, "Céréale", 0, "kg", 20, 0.45);
        ctx.getProduitService().ajouterProduit(ble);

        Achat achat = new Achat(f, "Coop Agri", EtatPaiement.PAYE);
        achat.ajouterLigne(new LigneAchat(ble, 100, 0.40));
        ctx.getAchatService().enregistrerAchat(achat);
        System.out.println("Après achat de 100 kg : stock = " + ctx.getStockService().calculerStock(ble.getId()));

        Vente vente = new Vente(c, "Marché", EtatPaiement.PAYE);
        vente.ajouterLigne(new LigneVente(ble, 30, 0.60));
        ctx.getVenteService().enregistrerVente(vente);
        System.out.println("Après vente de 30 kg : stock = " + ctx.getStockService().calculerStock(ble.getId()));

        try {
            Vente trop = new Vente(c, "Marché", EtatPaiement.PAYE);
            trop.ajouterLigne(new LigneVente(ble, 100, 0.60));
            ctx.getVenteService().enregistrerVente(trop);
        } catch (AgroException e) {
            System.out.println("Vente de 100 kg refusée : " + e.getMessage());
        }

        Vente grosse = new Vente(c, "Marché", EtatPaiement.NON_PAYE);
        grosse.ajouterLigne(new LigneVente(ble, 55, 0.60));
        ctx.getVenteService().enregistrerVente(grosse);
        System.out.println("Après vente de 55 kg : stock = " + ctx.getStockService().calculerStock(ble.getId()));

        boolean enAlerte = false;
        for (Produit p : ctx.getStockService().verifierStockMinimum()) {
            if (p.getId() == ble.getId()) {
                enAlerte = true;
            }
        }
        System.out.println("Produit en alerte de stock : " + enAlerte);
        System.out.println("Mouvements du produit : "
                + ctx.getStockService().listerMouvementsParProduit(ble.getId()).size());
    }
}