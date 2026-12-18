/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Bouchon (travaux, embouteillage) : le joueur passe son prochain tour.
 */
public class CaseBouchon extends CaseEvenement {

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseBouchon(Zone zone, int index, int x, int y) {
        super(zone, index, x, y, new Color(240, 138, 36), new Color(255, 233, 210));
    }

    @Override
    public String getNomIcone() {
        return "bouchon";
    }

    @Override
    public String getEtiquette() {
        return "Bouchon";
    }

    @Override
    public String getDescription() {
        return "Bouchon : si tu t'arrêtes ici, tu passes ton prochain tour.";
    }

    @Override
    public void appliquer(Pion pion, Jeu jeu) {
        jeu.bloquer(pion, 1, "tombe dans un bouchon et passera son prochain tour.");
    }
}
