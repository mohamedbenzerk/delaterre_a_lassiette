/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Station (plein d'essence, coup de feu en cuisine) : le joueur rejoue tout de suite.
 */
public class CaseStation extends CaseEvenement {

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseStation(Zone zone, int index, int x, int y) {
        super(zone, index, x, y, new Color(47, 155, 214), new Color(221, 240, 251));
    }

    @Override
    public String getNomIcone() {
        return getZone() == Zone.CUISINE ? "cloche" : "station";
    }

    @Override
    public String getEtiquette() {
        return getZone() == Zone.CUISINE ? "Coup de feu" : "Station";
    }

    @Override
    public String getDescription() {
        return getEtiquette() + " : si tu t'arrêtes ici, tu rejoues tout de suite.";
    }

    @Override
    public void appliquer(Pion pion, Jeu jeu) {
        jeu.rejouer(pion, getZone() == Zone.CUISINE ? "accélère en cuisine et rejoue !"
                : "fait le plein et rejoue !");
    }
}
