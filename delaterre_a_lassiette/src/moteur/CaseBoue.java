/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Boue (Ferme), flaque (Route) ou sol mouillé (Cuisine) : le joueur glisse et recule de 2 cases.
 */
public class CaseBoue extends CaseEvenement {

    /** Nombre de cases perdues. */
    public static final int RECUL = 2;

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseBoue(Zone zone, int index, int x, int y) {
        super(zone, index, x, y, new Color(141, 110, 99), new Color(239, 227, 218));
    }

    @Override
    public String getNomIcone() {
        return "eau";
    }

    @Override
    public String getEtiquette() {
        switch (getZone()) {
            case FERME:
                return "Boue";
            case ROUTE:
                return "Flaque";
            default:
                return "Sol mouillé";
        }
    }

    @Override
    public String getDescription() {
        return getEtiquette() + " : si tu t'arrêtes ici, tu glisses et tu recules de " + RECUL + " cases.";
    }

    @Override
    public void appliquer(Pion pion, Jeu jeu) {
        jeu.reculerPion(pion, RECUL, "glisse (" + getEtiquette().toLowerCase() + ") : -" + RECUL + " cases.");
    }
}
