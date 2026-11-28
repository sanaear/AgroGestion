package com.mycompany.agrogestion.dao;

import com.mycompany.agrogestion.exceptions.AccesDonneesException;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.exceptions.EntiteIntrouvableException;
import com.mycompany.agrogestion.model.Culture;
import com.mycompany.agrogestion.model.Parcelle;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** DAO des cultures (table « cultures »). Relit aussi la parcelle de chaque culture (JOIN). */
public class CultureDAO implements GenericDAO<Culture> {

    private static final String SELECT =
            "SELECT c.id, c.type_culture, c.date_semis, c.date_recolte_prevue, c.statut, "
            + "p.id AS parcelle_id, p.nom AS parcelle_nom, p.superficie, p.localisation "
            + "FROM cultures c JOIN parcelles p ON p.id = c.parcelle_id";

    @Override
    public void add(Culture culture) throws AgroException {
        String sql = "INSERT INTO cultures (parcelle_id, type_culture, date_semis, "
                + "date_recolte_prevue, statut) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            remplir(ps, culture);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    culture.setId(cles.getInt(1));
                }
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Ajout de la culture impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void update(Culture culture) throws AgroException {
        String sql = "UPDATE cultures SET parcelle_id = ?, type_culture = ?, date_semis = ?, "
                + "date_recolte_prevue = ?, statut = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            remplir(ps, culture);
            ps.setInt(6, culture.getId());
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Culture", culture.getId());
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Modification impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public void delete(int id) throws AgroException {
        String sql = "DELETE FROM cultures WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntiteIntrouvableException("Culture", id);
            }
        } catch (SQLException ex) {
            throw new AccesDonneesException("Suppression impossible : " + ex.getMessage(), ex);
        }
    }

    @Override
    public Culture findById(int id) throws AgroException {
        String sql = SELECT + " WHERE c.id = ?";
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
        throw new EntiteIntrouvableException("Culture", id);
    }

    @Override
    public List<Culture> findAll() throws AgroException {
        String sql = SELECT + " ORDER BY c.date_semis";
        List<Culture> resultat = new ArrayList<>();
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
    private void remplir(PreparedStatement ps, Culture culture) throws SQLException {
        ps.setInt(1, culture.getParcelle().getId());
        ps.setString(2, culture.getTypeCulture());
        ps.setDate(3, Date.valueOf(culture.getDateSemis()));
        if (culture.getDateRecoltePrevue() == null) {
            ps.setNull(4, Types.DATE);
        } else {
            ps.setDate(4, Date.valueOf(culture.getDateRecoltePrevue()));
        }
        ps.setString(5, culture.getStatut());
    }

    /** Transforme la ligne courante (culture + parcelle jointe) en objet Culture. */
    private Culture lire(ResultSet rs) throws SQLException {
        Parcelle parcelle = new Parcelle(rs.getString("parcelle_nom"),
                rs.getDouble("superficie"), rs.getString("localisation"));
        parcelle.setId(rs.getInt("parcelle_id"));
        Date recolte = rs.getDate("date_recolte_prevue");
        Culture culture = new Culture(parcelle, rs.getString("type_culture"),
                rs.getDate("date_semis").toLocalDate(),
                recolte == null ? null : recolte.toLocalDate(),
                rs.getString("statut"));
        culture.setId(rs.getInt("id"));
        return culture;
    }
}