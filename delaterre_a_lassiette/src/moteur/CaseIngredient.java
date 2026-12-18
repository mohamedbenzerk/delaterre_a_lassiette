/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Champ ou enclos de la Ferme : le pion ramasse l'ingrédient s'il est dans sa recette,
 * qu'il passe sur la case ou qu'il s'y arrête.
 */
public class CaseIngredient extends Case {

    private static final Color FOND = new Color(236, 246, 214);

    private final Ingredient ingredient;

    /**
     * @param zone zone (la Ferme)
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     * @param ingredient ingrédient récolté ici
     */
    public CaseIngredient(Zone zone, int index, int x, int y, Ingredient ingredient) {
        super(zone, index, x, y);
        this.ingredient = ingredient;
    }

    /** @return l'ingrédient de la case */
    public Ingredient getIngredient() {
        return ingredient;
    }

    @Override
    public String getNomIcone() {
        return ingredient.getNomIcone();
    }

    @Override
    public String getEtiquette() {
        return ingredient.getNom();
    }

    @Override
    public String getDescription() {
        return ingredient.getNom() + " : ramassé en passant si ta recette en a besoin.";
    }

    @Override
    public Color getCouleur() {
        return FOND;
    }

    @Override
    public void traverser(Pion pion, Jeu jeu) {
        jeu.ramasser(pion, ingredient, this);
    }
}
