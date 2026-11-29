package com.mycompany.agrogestion;

import com.mycompany.agrogestion.dao.AchatDAO;
import com.mycompany.agrogestion.dao.ClientDAO;
import com.mycompany.agrogestion.dao.FournisseurDAO;
import com.mycompany.agrogestion.dao.MouvementStockDAO;
import com.mycompany.agrogestion.dao.ProduitDAO;
import com.mycompany.agrogestion.dao.VenteDAO;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Achat;
import com.mycompany.agrogestion.model.Client;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Fournisseur;
import com.mycompany.agrogestion.model.LigneAchat;
import com.mycompany.agrogestion.model.LigneVente;
import com.mycompany.agrogestion.model.MouvementStock;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.model.TypeMouvement;
import com.mycompany.agrogestion.model.Vente;

/** Test manuel de MouvementStockDAO, AchatDAO et VenteDAO : à lancer avec Run File (Maj+F6). */
public class TestTransactionsDAO {

    public static void main(String[] args) throws AgroException {
        String s = String.valueOf(System.currentTimeMillis() % 100000);   // noms et codes uniques

        FournisseurDAO fournisseurs = new FournisseurDAO();
        ClientDAO clients = new ClientDAO();
        ProduitDAO produits = new ProduitDAO();
        MouvementStockDAO mouvements = new MouvementStockDAO();
        AchatDAO achats = new AchatDAO();
        VenteDAO ventes = new VenteDAO();

        // Données de départ
        Fournisseur f = new Fournisseur("Martin", "Paul", "0600000000", "Rue A",
                "paul@semences.fr", "F" + s, "Semences");
        fournisseurs.add(f);
        Client c = new Client("Durand", "Awa", "0611111111", "Place du Marché",
                "awa@mail.fr", "C" + s, "Particulier");
        clients.add(c);
        Produit ble = new Produit("Blé " + s, "Céréale", 0, "kg", 20, 0.45);
        Produit orge = new Produit("Orge " + s, "Céréale", 0, "kg", 20, 0.40);
        produits.add(ble);
        produits.add(orge);

        // 1. Mouvement de stock (le produit est relu par JOIN)
        MouvementStock m = new MouvementStock(ble, TypeMouvement.ENTREE, 50, "Test");
        mouvements.add(m);
        MouvementStock mRelu = mouvements.findById(m.getId());
        System.out.println("Mouvement relu : " + mRelu.getType() + " " + mRelu.getQuantite()
                + " de " + mRelu.getProduit() + " le " + mRelu.getDate());

        // 2. Achat de 2 lignes (en-tête + lignes enregistrés ensemble)
        Achat achat = new Achat(f, "Coop Agri", EtatPaiement.PAYE);
        achat.ajouterLigne(new LigneAchat(ble, 100, 0.40));
        achat.ajouterLigne(new LigneAchat(orge, 50, 0.30));
        achats.add(achat);
        Achat aRelu = achats.findById(achat.getId());
        System.out.println("Achat relu : " + aRelu.getFournisseur() + " | " + aRelu.getLignes().size()
                + " lignes | total " + aRelu.getTotal() + " | " + aRelu.getEtatPaiement());

        // 3. Vente
        Vente vente = new Vente(c, "Marché", EtatPaiement.NON_PAYE);
        vente.ajouterLigne(new LigneVente(ble, 30, 0.60));
        ventes.add(vente);
        Vente vRelue = ventes.findById(vente.getId());
        System.out.println("Vente relue : " + vRelue.getClient() + " | " + vRelue.getLignes().size()
                + " ligne(s) | total " + vRelue.getTotal() + " | " + vRelue.getEtatPaiement());
        System.out.println("Ligne : " + vRelue.getLignes().get(0).getProduit()
                + " x " + vRelue.getLignes().get(0).getQuantite());

        // 4. Transaction : un achat dont la 2e ligne vise un produit inexistant doit être refusé EN ENTIER
        int avant = achats.findAll().size();
        Achat mauvais = new Achat(f, "Coop Agri", EtatPaiement.PAYE);
        mauvais.ajouterLigne(new LigneAchat(ble, 10, 0.40));
        mauvais.ajouterLigne(new LigneAchat(new Produit("Fantôme", "?", 0, "kg", 0, 0), 5, 1.0));
        try {
            achats.add(mauvais);
        } catch (AgroException ex) {
            System.out.println("Achat refusé : " + ex.getClass().getSimpleName());
        }
        System.out.println("Aucun achat créé par l'achat refusé : " + (avant == achats.findAll().size()));

        // 5. Nettoyage, dans l'ordre inverse des dépendances
        ventes.delete(vente.getId());
        achats.delete(achat.getId());
        mouvements.delete(m.getId());
        produits.delete(ble.getId());
        produits.delete(orge.getId());
        clients.delete(c.getId());
        fournisseurs.delete(f.getId());
        System.out.println("Nettoyage terminé.");
    }
}