/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * L'Assiette, dernière case du parcours : le premier joueur qui l'atteint gagne.
 * Il n'est pas nécessaire de tomber pile dessus.
 */
public class CaseArrivee extends Case {

    private static final Color OR = new Color(242, 182, 50);
    private static final Color FOND = new Color(255, 246, 214);

    /**
     * @param zone zone (la Cuisine)
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     */
    public CaseArrivee(Zone zone, int index, int x, int y) {
        super(zone, index, x, y);
    }

    @Override
    public int getRayon() {
        return RAYON + 6;
    }

    @Override
    protected int tailleIcone() {
        return 44;
    }

    @Override
    public String getNomIcone() {
        return "arrivee";
    }

    @Override
    public String getEtiquette() {
        return "Assiette";
    }

    @Override
    public String getDescription() {
        return "Assiette : le premier qui arrive ici gagne la partie !";
    }

    @Override
    public Color getCouleur() {
        return FOND;
    }

    @Override
    public Color getCouleurAnneau() {
        return OR;
    }

    @Override
    public void traverser(Pion pion, Jeu jeu) {
        jeu.arriver(pion);
    }
}
