/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Case de départ de tous les pions (première case de la Ferme).
 */
public class CaseDepart extends Case {

    private static final Color OR = new Color(242, 182, 50);

    /**
     * @param zone zone (la Ferme)
     * @param index numéro dans la zone (0)
     * @param x centre x
     * @param y centre y
     */
    public CaseDepart(Zone zone, int index, int x, int y) {
        super(zone, index, x, y);
    }

    @Override
    public String getNomIcone() {
        return "depart";
    }

    @Override
    public String getEtiquette() {
        return "Départ";
    }

    @Override
    public String getDescription() {
        return "Départ : tous les fermiers partent d'ici.";
    }

    @Override
    public Color getCouleurAnneau() {
        return OR;
    }
}
