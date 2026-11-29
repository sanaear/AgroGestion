package com.mycompany.agrogestion;

import com.mycompany.agrogestion.dao.AchatDAO;
import com.mycompany.agrogestion.dao.ClientDAO;
import com.mycompany.agrogestion.dao.CultureDAO;
import com.mycompany.agrogestion.dao.EmployeDAO;
import com.mycompany.agrogestion.dao.FournisseurDAO;
import com.mycompany.agrogestion.dao.GenericDAO;
import com.mycompany.agrogestion.dao.MouvementStockDAO;
import com.mycompany.agrogestion.dao.ParcelleDAO;
import com.mycompany.agrogestion.dao.ProduitDAO;
import com.mycompany.agrogestion.dao.VenteDAO;
import com.mycompany.agrogestion.model.MouvementStock;
import com.mycompany.agrogestion.model.Produit;
import com.mycompany.agrogestion.service.AchatService;
import com.mycompany.agrogestion.service.ClientService;
import com.mycompany.agrogestion.service.CultureService;
import com.mycompany.agrogestion.service.EmployeService;
import com.mycompany.agrogestion.service.FournisseurService;
import com.mycompany.agrogestion.service.ParcelleService;
import com.mycompany.agrogestion.service.ProduitService;
import com.mycompany.agrogestion.service.StockService;
import com.mycompany.agrogestion.service.VenteService;

/** Assemble les DAO MySQL et les services. Seul endroit à modifier pour changer de source de données. */
public class ContexteApplication {

    private final EmployeService employeService;
    private final ClientService clientService;
    private final FournisseurService fournisseurService;
    private final ParcelleService parcelleService;
    private final CultureService cultureService;
    private final ProduitService produitService;
    private final StockService stockService;
    private final AchatService achatService;
    private final VenteService venteService;

    public ContexteApplication() {
        GenericDAO<Produit> produits = new ProduitDAO();
        GenericDAO<MouvementStock> mouvements = new MouvementStockDAO();

        employeService = new EmployeService(new EmployeDAO());
        clientService = new ClientService(new ClientDAO());
        fournisseurService = new FournisseurService(new FournisseurDAO());
        parcelleService = new ParcelleService(new ParcelleDAO());
        cultureService = new CultureService(new CultureDAO());
        produitService = new ProduitService(produits);
        stockService = new StockService(produits, mouvements);
        achatService = new AchatService(new AchatDAO(), stockService);
        venteService = new VenteService(new VenteDAO(), produits, stockService);
    }

    public EmployeService getEmployeService() {
        return employeService;
    }

    public ClientService getClientService() {
        return clientService;
    }

    public FournisseurService getFournisseurService() {
        return fournisseurService;
    }

    public ParcelleService getParcelleService() {
        return parcelleService;
    }

    public CultureService getCultureService() {
        return cultureService;
    }

    public ProduitService getProduitService() {
        return produitService;
    }

    public StockService getStockService() {
        return stockService;
    }

    public AchatService getAchatService() {
        return achatService;
    }

    public VenteService getVenteService() {
        return venteService;
    }
}