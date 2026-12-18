/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Carte qui protège celui qui la joue (pas de cible).
 */
public abstract class CarteDefense extends Carte {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    protected CarteDefense(int id, String nom) {
        super(id, nom, 0);
    }

    @Override
    public final String getFamille() {
        return "DEFENSE";
    }

    @Override
    public final String getNomFamille() {
        return "Défense";
    }

    @Override
    public final Color getCouleur() {
        return BLEU;
    }

    @Override
    public final boolean necessiteCible() {
        return false;
    }
}
