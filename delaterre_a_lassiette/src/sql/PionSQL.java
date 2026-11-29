/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import moteur.Carte;
import moteur.Ingredient;
import moteur.Pion;
import moteur.Recette;
import moteur.Zone;

/**
 * Accès aux tables PION, INVENTAIRE et MAIN (lecture des pions complets).
 * <p>
 * listerPions est appelée toutes les 0,5 s par chaque PC : elle fait seulement
 * 3 requêtes (pions, inventaires, mains) quel que soit le nombre de joueurs,
 * et les recettes ne sont chargées qu'une seule fois.
 */
public class PionSQL {

    /** Les 4 recettes, chargées au premier besoin puis gardées en mémoire. */
    private List<Recette> recettes = new ArrayList<>();

    /**
     * Charge les pions complets d'une partie : position, recette, inventaire, main, états.
     *
     * @param idPartie partie
     * @return les pions triés par ordre ; liste vide en cas d'erreur (jamais un pion à moitié chargé)
     */
    public List<Pion> listerPions(int idPartie) {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return new ArrayList<>();
        }
        try {
            Map<Integer, Pion> pions = lirePions(connexion, idPartie);
            lireInventaires(connexion, idPartie, pions);
            lireMains(connexion, idPartie, pions);
            return new ArrayList<>(pions.values());
        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("Erreur SQL (PionSQL.listerPions) : " + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * @param idPion pion
     * @param pret vrai si le joueur est prêt
     */
    public void setPret(int idPion, boolean pret) {
        OutilsSQL.executer("PionSQL.setPret", "UPDATE PION SET pret = ? WHERE id_pion = ?", pret, idPion);
    }

    /**
     * @param idPion pion
     * @param idRecette recette choisie
     */
    public void setRecette(int idPion, int idRecette) {
        OutilsSQL.executer("PionSQL.setRecette",
                "UPDATE PION SET id_recette = ? WHERE id_pion = ?", idRecette, idPion);
    }

    /**
     * Enregistre zone, index_case, tours_bloques, protections, appât, rang et score.
     *
     * @param pion pion à sauvegarder
     */
    public void sauvegarder(Pion pion) {
        if (pion == null || pion.getZone() == null) {
            System.err.println("PionSQL.sauvegarder : pion absent ou sans zone, rien n'est enregistré.");
            return;
        }
        OutilsSQL.executer("PionSQL.sauvegarder",
                "UPDATE PION SET zone = ?, index_case = ?, tours_bloques = ?, protege_carte = ?,"
                + " tours_epouvantail = ?, cible_appat = ?, rang = ?, score = ? WHERE id_pion = ?",
                pion.getZone().name(), pion.getIndexCase(), pion.getToursBloques(), pion.isProtegeCarte(),
                pion.getToursEpouvantail(), pion.isCibleAppat(), pion.getRang(), pion.getScore(),
                pion.getId());
    }

    /**
     * @param idPion pion
     * @param idIngredient ingrédient récolté
     */
    public void ajouterIngredient(int idPion, int idIngredient) {
        OutilsSQL.executer("PionSQL.ajouterIngredient",
                "INSERT INTO INVENTAIRE (id_pion, id_ingredient) VALUES (?, ?)", idPion, idIngredient);
    }

    /**
     * @param idPion pion
     * @param idIngredient ingrédient perdu
     */
    public void retirerIngredient(int idPion, int idIngredient) {
        OutilsSQL.executer("PionSQL.retirerIngredient",
                "DELETE FROM INVENTAIRE WHERE id_pion = ? AND id_ingredient = ?", idPion, idIngredient);
    }

    /**
     * Lit les lignes PION de la partie (avec le pseudo du joueur) et crée les objets Pion.
     *
     * @return les pions rangés par id_pion, dans l'ordre de jeu
     * @throws SQLException si la requête échoue
     */
    private Map<Integer, Pion> lirePions(Connection connexion, int idPartie) throws SQLException {
        Map<Integer, Pion> pions = new LinkedHashMap<>();
        String requete = "SELECT p.*, j.pseudo FROM PION p JOIN JOUEUR j ON j.id_joueur = p.id_joueur"
                + " WHERE p.id_partie = ? ORDER BY p.ordre";
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            ps.setInt(1, idPartie);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pion pion = creerPion(rs);
                    pions.put(pion.getId(), pion);
                }
            }
        }
        return pions;
    }

    /**
     * Crée un pion à partir de la ligne courante du résultat (sans inventaire ni main).
     *
     * @param rs résultat placé sur une ligne de PION
     * @return le pion
     * @throws SQLException si une colonne manque
     */
    private Pion creerPion(ResultSet rs) throws SQLException {
        Pion pion = new Pion(rs.getInt("id_pion"), rs.getString("pseudo"), rs.getString("couleur"),
                rs.getInt("ordre"));
        pion.setPosition(Zone.valueOf(rs.getString("zone")), rs.getInt("index_case"));
        pion.setToursBloques(rs.getInt("tours_bloques"));
        pion.setProtegeCarte(rs.getBoolean("protege_carte"));
        pion.setToursEpouvantail(rs.getInt("tours_epouvantail"));
        pion.setCibleAppat(rs.getBoolean("cible_appat"));
        pion.setPret(rs.getBoolean("pret"));
        pion.setRang(rs.getInt("rang"));
        pion.setScore(rs.getInt("score"));
        int idRecette = rs.getInt("id_recette");
        pion.setRecette(rs.wasNull() ? null : trouverRecette(idRecette));
        return pion;
    }

    /**
     * Ajoute à chaque pion les ingrédients de la table INVENTAIRE.
     *
     * @throws SQLException si la requête échoue
     */
    private void lireInventaires(Connection connexion, int idPartie, Map<Integer, Pion> pions)
            throws SQLException {
        String requete = "SELECT inv.id_pion, inv.id_ingredient FROM INVENTAIRE inv"
                + " JOIN PION p ON p.id_pion = inv.id_pion"
                + " WHERE p.id_partie = ? ORDER BY inv.id_pion, inv.id_ingredient";
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            ps.setInt(1, idPartie);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pion pion = pions.get(rs.getInt("id_pion"));
                    Ingredient ingredient = trouverIngredient(pion, rs.getInt("id_ingredient"));
                    if (pion != null && ingredient != null) {
                        pion.ajouterIngredient(ingredient);
                    }
                }
            }
        }
    }

    /**
     * Ajoute à chaque pion ses cartes de la table MAIN, dans l'ordre des emplacements 1 à 3.
     *
     * @throws SQLException si la requête échoue
     */
    private void lireMains(Connection connexion, int idPartie, Map<Integer, Pion> pions) throws SQLException {
        String requete = "SELECT m.id_pion, c.id_carte, c.nom, c.famille, c.valeur FROM MAIN m"
                + " JOIN CARTE c ON c.id_carte = m.id_carte"
                + " JOIN PION p ON p.id_pion = m.id_pion"
                + " WHERE p.id_partie = ? ORDER BY m.id_pion, m.emplacement";
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            ps.setInt(1, idPartie);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pion pion = pions.get(rs.getInt("id_pion"));
                    Carte carte = OutilsSQL.lireCarte(rs);
                    if (pion != null && carte != null) {
                        pion.getMain().add(carte);
                    }
                }
            }
        }
    }

    /**
     * @param idRecette identifiant cherché
     * @return la recette (objet gardé en mémoire), ou null si elle est inconnue
     */
    private Recette trouverRecette(int idRecette) {
        for (Recette recette : getRecettes()) {
            if (recette.getId() == idRecette) {
                return recette;
            }
        }
        System.err.println("PionSQL : recette " + idRecette + " inconnue.");
        return null;
    }

    /**
     * Cherche l'objet Ingredient à mettre dans l'inventaire : celui de la recette du pion
     * (le moteur s'en sert pour savoir si le plat est complet), sinon celui d'une autre recette.
     *
     * @param pion pion qui possède l'ingrédient (peut être null)
     * @param idIngredient identifiant cherché
     * @return l'ingrédient, ou null s'il n'est dans aucune recette
     */
    private Ingredient trouverIngredient(Pion pion, int idIngredient) {
        if (pion != null && pion.getRecette() != null) {
            Ingredient ingredient = chercherDans(pion.getRecette(), idIngredient);
            if (ingredient != null) {
                return ingredient;
            }
        }
        for (Recette recette : getRecettes()) {
            Ingredient ingredient = chercherDans(recette, idIngredient);
            if (ingredient != null) {
                return ingredient;
            }
        }
        System.err.println("PionSQL : ingrédient " + idIngredient + " présent dans aucune recette, ignoré.");
        return null;
    }

    /**
     * @return l'ingrédient de cette recette qui a cet identifiant, ou null
     */
    private static Ingredient chercherDans(Recette recette, int idIngredient) {
        for (Ingredient ingredient : recette.getIngredients()) {
            if (ingredient.getId() == idIngredient) {
                return ingredient;
            }
        }
        return null;
    }

    /**
     * @return les recettes, chargées depuis la base au premier appel (et rechargées si la liste est vide)
     */
    private List<Recette> getRecettes() {
        if (recettes.isEmpty()) {
            recettes = new RecetteSQL().listerRecettes();
        }
        return recettes;
    }
}
