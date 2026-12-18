/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Raccourci : le joueur avance encore de 3 cases.
 */
public class CaseRaccourci extends CaseEvenement {

    /** Nombre de cases gagnées. */
    public static final int BONUS = 3;

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseRaccourci(Zone zone, int index, int x, int y) {
        super(zone, index, x, y, new Color(59, 170, 92), new Color(223, 245, 227));
    }

    @Override
    public String getNomIcone() {
        return "raccourci";
    }

    @Override
    public String getEtiquette() {
        return "Raccourci";
    }

    @Override
    public String getDescription() {
        return "Raccourci : si tu t'arrêtes ici, tu avances encore de " + BONUS + " cases.";
    }

    @Override
    public void appliquer(Pion pion, Jeu jeu) {
        jeu.avancerBonus(pion, BONUS, "prend un raccourci : +" + BONUS + " cases !");
    }
}
