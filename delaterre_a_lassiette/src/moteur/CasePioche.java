/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Case Pioche : le joueur qui s'y arrête gagne une carte (si sa main n'est pas pleine).
 */
public class CasePioche extends Case {

    private static final Color ANNEAU = new Color(142, 92, 217);
    private static final Color FOND = new Color(239, 228, 255);

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CasePioche(Zone zone, int index, int x, int y) {
        super(zone, index, x, y);
    }

    @Override
    public String getNomIcone() {
        return "pioche";
    }

    @Override
    public String getEtiquette() {
        return "Pioche";
    }

    @Override
    public String getDescription() {
        return "Pioche : arrête-toi ici pour gagner une carte.";
    }

    @Override
    public Color getCouleur() {
        return FOND;
    }

    @Override
    public Color getCouleurAnneau() {
        return ANNEAU;
    }

    @Override
    public void appliquer(Pion pion, Jeu jeu) {
        jeu.donnerCarte(pion, "pioche une carte");
    }
}
