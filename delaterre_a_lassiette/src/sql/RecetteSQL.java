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
import moteur.Ingredient;
import moteur.Recette;
import moteur.TypeIngredient;

/**
 * Accès aux tables RECETTE, INGREDIENT et COMPOSITION.
 */
public class RecetteSQL {

    /**
     * Charge les 4 recettes avec leurs 4 ingrédients, en une seule requête.
     *
     * @return les recettes, triées par id_recette ; liste vide en cas d'erreur
     */
    public List<Recette> listerRecettes() {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return new ArrayList<>();
        }
        String requete = "SELECT r.id_recette, r.nom AS nom_recette,"
                + " i.id_ingredient, i.nom AS nom_ingredient, i.type"
                + " FROM RECETTE r"
                + " JOIN COMPOSITION c ON c.id_recette = r.id_recette"
                + " JOIN INGREDIENT i ON i.id_ingredient = c.id_ingredient"
                + " ORDER BY r.id_recette, i.id_ingredient";
        Map<Integer, String> noms = new LinkedHashMap<>();
        Map<Integer, List<Ingredient>> ingredients = new LinkedHashMap<>();
        try (PreparedStatement ps = connexion.prepareStatement(requete);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idRecette = rs.getInt("id_recette");
                noms.put(idRecette, rs.getString("nom_recette"));
                ingredients.computeIfAbsent(idRecette, cle -> new ArrayList<>()).add(new Ingredient(
                        rs.getInt("id_ingredient"),
                        rs.getString("nom_ingredient"),
                        TypeIngredient.valueOf(rs.getString("type"))));
            }
        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("Erreur SQL (RecetteSQL.listerRecettes) : " + e.getMessage());
            return new ArrayList<>();
        }
        List<Recette> recettes = new ArrayList<>();
        for (Map.Entry<Integer, String> recette : noms.entrySet()) {
            recettes.add(new Recette(recette.getKey(), recette.getValue(), ingredients.get(recette.getKey())));
        }
        return recettes;
    }
}
