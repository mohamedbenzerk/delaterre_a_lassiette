/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Un plat à préparer : 4 ingrédients (table RECETTE + COMPOSITION).
 */
public class Recette {

    private final int id;
    private final String nom;
    private final List<Ingredient> ingredients;

    /**
     * Crée une recette.
     *
     * @param id identifiant en base (id_recette)
     * @param nom nom du plat, par exemple "Tajine"
     * @param ingredients les 4 ingrédients du plat
     */
    public Recette(int id, String nom, List<Ingredient> ingredients) {
        this.id = id;
        this.nom = nom;
        this.ingredients = new ArrayList<>(ingredients);
    }

    /** @return identifiant en base */
    public int getId() {
        return id;
    }

    /** @return nom du plat */
    public String getNom() {
        return nom;
    }

    /** @return nom de l'icône du plat, par exemple "tajine" (resources/icones/tajine.png) */
    public String getNomIcone() {
        return Ingredient.versCode(nom).toLowerCase(Locale.ROOT);
    }

    /** @return les ingrédients du plat (liste non modifiable) */
    public List<Ingredient> getIngredients() {
        return Collections.unmodifiableList(ingredients);
    }

    /**
     * Cherche un ingrédient dans la recette (comparaison par code).
     *
     * @param ingredient ingrédient cherché, par exemple celui d'une case de la Ferme
     * @return l'ingrédient de la recette, ou null si la recette n'en a pas besoin
     */
    public Ingredient trouver(Ingredient ingredient) {
        int position = ingredients.indexOf(ingredient);
        return position < 0 ? null : ingredients.get(position);
    }

    @Override
    public String toString() {
        return nom;
    }
}
