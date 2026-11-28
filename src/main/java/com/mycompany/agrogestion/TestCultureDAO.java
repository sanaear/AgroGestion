package com.mycompany.agrogestion;

import com.mycompany.agrogestion.dao.CultureDAO;
import com.mycompany.agrogestion.dao.ParcelleDAO;
import com.mycompany.agrogestion.exceptions.AgroException;
import com.mycompany.agrogestion.model.Culture;
import com.mycompany.agrogestion.model.Parcelle;
import java.time.LocalDate;

/** Test manuel de CultureDAO : à lancer avec Run File (Maj+F6). */
public class TestCultureDAO {

    public static void main(String[] args) throws AgroException {
        ParcelleDAO parcelles = new ParcelleDAO();
        CultureDAO cultures = new CultureDAO();

        // Une culture a besoin d'une parcelle déjà enregistrée
        Parcelle p = new Parcelle("Parcelle Test Culture", 3.0, "Chemin Est");
        parcelles.add(p);

        Culture c = new Culture(p, "Blé", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 7, 15), "SEMEE");
        cultures.add(c);
        System.out.println("Culture ajoutée, id = " + c.getId());

        Culture relue = cultures.findById(c.getId());
        System.out.println("Relue : " + relue.getTypeCulture() + " sur " + relue.getParcelle()
                + " | semis " + relue.getDateSemis() + " | récolte " + relue.getDateRecoltePrevue());

        relue.setDateRecoltePrevue(null);
        relue.setStatut("EN_CROISSANCE");
        cultures.update(relue);
        Culture modifiee = cultures.findById(c.getId());
        System.out.println("Après modification : " + modifiee.getStatut()
                + " | récolte " + modifiee.getDateRecoltePrevue());
        System.out.println("Nombre de cultures : " + cultures.findAll().size());

        try {
            parcelles.delete(p.getId());
        } catch (AgroException ex) {
            System.out.println("Suppression de la parcelle refusée : " + ex.getClass().getSimpleName());
        }

        cultures.delete(c.getId());
        parcelles.delete(p.getId());
        System.out.println("Nettoyage terminé.");
    }
}