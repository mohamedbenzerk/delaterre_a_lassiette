/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * La Grange, dernière case de la Ferme : le fermier y charge son camion.
 * Juste après, le pion devient un camion sur la Route.
 */
public class CaseGrange extends Case {

    private static final Color ROUGE = new Color(192, 57, 43);

    /**
     * @param zone zone (la Ferme)
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseGrange(Zone zone, int index, int x, int y) {
        super(zone, index, x, y);
    }

    @Override
    public String getNomIcone() {
        return "grange";
    }

    @Override
    public String getEtiquette() {
        return "Grange";
    }

    @Override
    public String getDescription() {
        return "Grange : tu charges tes ingrédients dans ton camion.";
    }

    @Override
    public Color getCouleurAnneau() {
        return ROUGE;
    }
}
