package com.mycompany.agrogestion.dao;

import com.mycompany.agrogestion.exceptions.AccesDonneesException;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.exceptions.EntiteIntrouvableException;
import com.mycompany.agrogestion.model.Vente;
import com.mycompany.agrogestion.model.EtatPaiement;
import com.mycompany.agrogestion.model.Client;
import com.mycompany.agrogestion.model.LigneVente;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO des ventes (tables « ventes » et « lignes_vente »). L'ajout et la modification écrivent
 * l'en-tête ET les lignes dans une seule transaction : tout est enregistré, ou rien.
 */
public class VenteDAO implements GenericDAO<Vente> {

    private static final String SELECT =
            "SELECT a.id, a.date_vente, a.magasin, a.etat_paiement, a.total, "
            + "t.id AS client_id, t.nom AS client_nom, t.prenom AS client_prenom, "
            + "t.telephone AS client_telephone, t.adresse AS client_adresse, "
            + "t.email AS client_email, t.code_client, t.type_client "
            + "FROM ventes a JOIN clients t ON t.id = a.client_id";

    private static final String SELECT_LIGNES =
            "SELECT l.id, l.quantite, l.prix_unitaire, " + ProduitJoint.COLONNES
            + " FROM lignes_vente l JOIN produits p ON p.id = l.produit_id"
            + " WHERE l.vente_id = ? ORDER BY l.id";

    @Override
    public void add(Vente vente) throws AgroException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                insererEntete(c, vente);
                for (LigneVente ligne : vente.getLignes()) {
                    insererLigne(c, vente.getId(), ligne);
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                vente.setId(0);
                throw ex;
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Ajout impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void update(Vente vente) throws AgroException {
        String sql = "UPDATE ventes SET client_id = ?, date_vente = ?, magasin = ?, "
                + "etat_paiement = ?, total = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    remplirEntete(ps, vente);
                    ps.setInt(6, vente.getId());
                    if (ps.executeUpdate() == 0) {
                        throw new EntiteIntrouvableException("Vente", vente.getId());
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM lignes_vente WHERE vente_id = ?")) {
                    ps.setInt(1, vente.getId());
                    ps.executeUpdate();
                }
                for (LigneVente ligne : vente.getLignes()) {
                    insererLigne(c, vente.getId(), ligne);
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
        String sql = "DELETE FROM ventes WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Vente", id);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Suppression impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public Vente findById(int id) throws AgroException {
        String sql = SELECT + " WHERE a.id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            Vente vente = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    vente = lireEntete(rs);
                }
            }
            if (vente != null) {
                chargerLignes(c, vente);
                return vente;
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        throw new EntiteIntrouvableException("Vente", id);
    }

    @Override
    public List<Vente> findAll() throws AgroException {
        List<Vente> resultat = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY a.date_vente DESC, a.id DESC");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultat.add(lireEntete(rs));
                }
            }
            for (Vente vente : resultat) {
                chargerLignes(c, vente);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        return resultat;
    }

    private void insererEntete(Connection c, Vente vente) throws SQLException {
        String sql = "INSERT INTO ventes (client_id, date_vente, magasin, etat_paiement, total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            remplirEntete(ps, vente);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    vente.setId(cles.getInt(1));
                }
            }
        }
    }

    private void insererLigne(Connection c, int venteId, LigneVente ligne) throws SQLException {
        String sql = "INSERT INTO lignes_vente (vente_id, produit_id, quantite, prix_unitaire, sous_total) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, venteId);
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
    private void remplirEntete(PreparedStatement ps, Vente vente) throws SQLException {
        ps.setInt(1, vente.getClient().getId());
        ps.setDate(2, Date.valueOf(vente.getDate()));
        ps.setString(3, vente.getMagasin());
        ps.setString(4, vente.getEtatPaiement().name());
        ps.setDouble(5, vente.getTotal());
    }

    /** Transforme la ligne courante (en-tête + client joint) en Vente, sans ses lignes. */
    private Vente lireEntete(ResultSet rs) throws SQLException {
        Client client = new Client(rs.getString("client_nom"),
                rs.getString("client_prenom"), rs.getString("client_telephone"),
                rs.getString("client_adresse"), rs.getString("client_email"),
                rs.getString("code_client"), rs.getString("type_client"));
        client.setId(rs.getInt("client_id"));
        Vente vente = new Vente(client, rs.getString("magasin"),
                EtatPaiement.valueOf(rs.getString("etat_paiement")));
        vente.setDate(rs.getDate("date_vente").toLocalDate());
        vente.setId(rs.getInt("id"));
        return vente;
    }

    /** Lit les lignes de l'vente (avec leur produit) et les ajoute à l'objet. */
    private void chargerLignes(Connection c, Vente vente) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(SELECT_LIGNES)) {
            ps.setInt(1, vente.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneVente ligne = new LigneVente(ProduitJoint.lire(rs),
                            rs.getDouble("quantite"), rs.getDouble("prix_unitaire"));
                    ligne.setId(rs.getInt("id"));
                    vente.ajouterLigne(ligne);
                }
            }
        }
    }
}