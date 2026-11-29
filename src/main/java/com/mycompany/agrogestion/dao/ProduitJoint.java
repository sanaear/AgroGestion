package com.mycompany.agrogestion.dao;

import com.mycompany.agrogestion.model.Produit;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Aide commune aux DAO qui relisent un produit par JOIN (mouvements, lignes d'achat et de vente).
 * La table des produits doit être jointe avec l'alias « p ».
 */
final class ProduitJoint {

    static final String COLONNES =
            "p.id AS produit_id, p.nom AS produit_nom, p.categorie AS produit_categorie, "
            + "p.quantite AS produit_quantite, p.unite AS produit_unite, "
            + "p.seuil_alerte AS produit_seuil_alerte, p.prix_unitaire AS produit_prix_unitaire";

    private ProduitJoint() {
    }

    /** Transforme les colonnes « produit_... » de la ligne courante en objet Produit. */
    static Produit lire(ResultSet rs) throws SQLException {
        Produit produit = new Produit(rs.getString("produit_nom"), rs.getString("produit_categorie"),
                rs.getDouble("produit_quantite"), rs.getString("produit_unite"),
                rs.getDouble("produit_seuil_alerte"), rs.getDouble("produit_prix_unitaire"));
        produit.setId(rs.getInt("produit_id"));
        return produit;
    }
}