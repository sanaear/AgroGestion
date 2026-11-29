package com.mycompany.agrogestion.dao;

import com.mycompany.agrogestion.exceptions.AccesDonneesException;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.exceptions.EntiteIntrouvableException;
import com.mycompany.agrogestion.model.Achat;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Fournisseur;
import com.mycompany.agrogestion.model.LigneAchat;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO des achats (tables « achats » et « lignes_achat »). L'ajout et la modification écrivent
 * l'en-tête ET les lignes dans une seule transaction : tout est enregistré, ou rien.
 */
public class VenteDAO implements GenericDAO<Achat> {

    private static final String SELECT =
            "SELECT a.id, a.date_achat, a.magasin, a.etat_paiement, a.total, "
            + "t.id AS fournisseur_id, t.nom AS fournisseur_nom, t.prenom AS fournisseur_prenom, "
            + "t.telephone AS fournisseur_telephone, t.adresse AS fournisseur_adresse, "
            + "t.email AS fournisseur_email, t.code_fournisseur, t.specialite "
            + "FROM achats a JOIN fournisseurs t ON t.id = a.fournisseur_id";

    private static final String SELECT_LIGNES =
            "SELECT l.id, l.quantite, l.prix_unitaire, " + ProduitJoint.COLONNES
            + " FROM lignes_achat l JOIN produits p ON p.id = l.produit_id"
            + " WHERE l.achat_id = ? ORDER BY l.id";

    @Override
    public void add(Achat achat) throws AgroException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                insererEntete(c, achat);
                for (LigneAchat ligne : achat.getLignes()) {
                    insererLigne(c, achat.getId(), ligne);
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                achat.setId(0);
                throw ex;
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Ajout impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void update(Achat achat) throws AgroException {
        String sql = "UPDATE achats SET fournisseur_id = ?, date_achat = ?, magasin = ?, "
                + "etat_paiement = ?, total = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    remplirEntete(ps, achat);
                    ps.setInt(6, achat.getId());
                    if (ps.executeUpdate() == 0) {
                        throw new EntiteIntrouvableException("Achat", achat.getId());
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM lignes_achat WHERE achat_id = ?")) {
                    ps.setInt(1, achat.getId());
                    ps.executeUpdate();
                }
                for (LigneAchat ligne : achat.getLignes()) {
                    insererLigne(c, achat.getId(), ligne);
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Modification impossible : " + ex.getMessage(), ex);
        }
    }

    /** Les lignes sont supprimées avec l'en-tête (ON DELETE CASCADE). Le stock n'est PAS corrigé. */
    @Override
    public void delete(int id) throws AgroException {
        String sql = "DELETE FROM achats WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Achat", id);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Suppression impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public Achat findById(int id) throws AgroException {
        String sql = SELECT + " WHERE a.id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            Achat achat = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    achat = lireEntete(rs);
                }
            }
            if (achat != null) {
                chargerLignes(c, achat);
                return achat;
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        throw new EntiteIntrouvableException("Achat", id);
    }

    @Override
    public List<Achat> findAll() throws AgroException {
        List<Achat> resultat = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY a.date_achat DESC, a.id DESC");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(lireEntete(rs));
                }
            }
            for (Achat achat : resultat) {
                chargerLignes(c, achat);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        return resultat;
    }

    private void insererEntete(Connection c, Achat achat) throws SQLException {
        String sql = "INSERT INTO achats (fournisseur_id, date_achat, magasin, etat_paiement, total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            remplirEntete(ps, achat);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    achat.setId(cles.getInt(1));
                }
            }
        }
    }

    private void insererLigne(Connection c, int achatId, LigneAchat ligne) throws SQLException {
        String sql = "INSERT INTO lignes_achat (achat_id, produit_id, quantite, prix_unitaire, sous_total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, achatId);
            ps.setInt(2, ligne.getProduit().getId());
            ps.setDouble(3, ligne.getQuantite());
            ps.setDouble(4, ligne.getPrixUnitaire());
            ps.setDouble(5, ligne.getMontant());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    ligne.setId(cles.getInt(1));
                }
            }
        }
    }

    /** Remplit les 5 premiers « ? » de l'en-tête (communs à l'INSERT et à l'UPDATE). */
    private void remplirEntete(PreparedStatement ps, Achat achat) throws SQLException {
        ps.setInt(1, achat.getFournisseur().getId());
        ps.setDate(2, Date.valueOf(achat.getDate()));
        ps.setString(3, achat.getMagasin());
        ps.setString(4, achat.getEtatPaiement().name());
        ps.setDouble(5, achat.getTotal());
    }

    /** Transforme la ligne courante (en-tête + fournisseur joint) en Achat, sans ses lignes. */
    private Achat lireEntete(ResultSet rs) throws SQLException {
        Fournisseur fournisseur = new Fournisseur(rs.getString("fournisseur_nom"),
                rs.getString("fournisseur_prenom"), rs.getString("fournisseur_telephone"),
                rs.getString("fournisseur_adresse"), rs.getString("fournisseur_email"),
                rs.getString("code_fournisseur"), rs.getString("specialite"));
        fournisseur.setId(rs.getInt("fournisseur_id"));
        Achat achat = new Achat(fournisseur, rs.getString("magasin"),
                EtatPaiement.valueOf(rs.getString("etat_paiement")));
        achat.setDate(rs.getDate("date_achat").toLocalDate());
        achat.setId(rs.getInt("id"));
        return achat;
    }

    /** Lit les lignes de l'achat (avec leur produit) et les ajoute à l'objet. */
    private void chargerLignes(Connection c, Achat achat) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_LIGNES)) {
            ps.setInt(1, achat.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneAchat ligne = new LigneAchat(ProduitJoint.lire(rs),
                            rs.getDouble("quantite"), rs.getDouble("prix_unitaire"));
                    ligne.setId(rs.getInt("id"));
                    achat.ajouterLigne(ligne);
                }
            }
        }
    }
}