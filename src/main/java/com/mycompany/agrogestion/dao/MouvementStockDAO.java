package com.mycompany.agrogestion.dao;

import com.mycompany.agrogestion.exceptions.AccesDonneesException;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.exceptions.EntiteIntrouvableException;
import com.mycompany.agrogestion.model.MouvementStock;
import com.mycompany.agrogestion.model.TypeMouvement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** DAO des mouvements de stock (table « mouvements_stock »). Relit aussi le produit (JOIN). */
public class MouvementStockDAO implements GenericDAO<MouvementStock> {

    private static final String SELECT =
            "SELECT m.id, m.date_mouvement, m.type, m.quantite, m.motif, " + ProduitJoint.COLONNES
            + " FROM mouvements_stock m JOIN produits p ON p.id = m.produit_id";

    @Override
    public void add(MouvementStock mouvement) throws AgroException {
        String sql = "INSERT INTO mouvements_stock (produit_id, date_mouvement, type, quantite, motif) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            remplir(ps, mouvement);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    mouvement.setId(cles.getInt(1));
                }
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Ajout du mouvement impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void update(MouvementStock mouvement) throws AgroException {
        String sql = "UPDATE mouvements_stock SET produit_id = ?, date_mouvement = ?, type = ?, "
                + "quantite = ?, motif = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            remplir(ps, mouvement);
            ps.setInt(6, mouvement.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Mouvement", mouvement.getId());
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Modification impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void delete(int id) throws AgroException {
        String sql = "DELETE FROM mouvements_stock WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Mouvement", id);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Suppression impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public MouvementStock findById(int id) throws AgroException {
        String sql = SELECT + " WHERE m.id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return lire(rs);
                }
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        throw new EntiteIntrouvableException("Mouvement", id);
    }

    @Override
    public List<MouvementStock> findAll() throws AgroException {
        String sql = SELECT + " ORDER BY m.date_mouvement, m.id";
        List<MouvementStock> resultat = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                resultat.add(lire(rs));
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Lecture impossible : " + ex.getMessage(), ex);
        }
        return resultat;
    }

    /** Remplit les 5 premiers « ? » (communs à l'INSERT et à l'UPDATE). */
    private void remplir(PreparedStatement ps, MouvementStock mouvement) throws SQLException {
        ps.setInt(1, mouvement.getProduit().getId());
        ps.setDate(2, Date.valueOf(mouvement.getDate()));
        ps.setString(3, mouvement.getType().name());
        ps.setDouble(4, mouvement.getQuantite());
        ps.setString(5, mouvement.getMotif());
    }

    /** Transforme la ligne courante (mouvement + produit joint) en objet MouvementStock. */
    private MouvementStock lire(ResultSet rs) throws SQLException {
        MouvementStock mouvement = new MouvementStock(ProduitJoint.lire(rs),
                TypeMouvement.valueOf(rs.getString("type")),
                rs.getDouble("quantite"), rs.getString("motif"));
        mouvement.setDate(rs.getDate("date_mouvement").toLocalDate());
        mouvement.setId(rs.getInt("id"));
        return mouvement;
    }
}